package com.immersiveui;

import com.google.inject.Provides;
import java.util.function.Supplier;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GraphicChanged;
import net.runelite.api.events.PostClientTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.NPCManager;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.HotkeyListener;

@PluginDescriptor(
    name = "Immersive UI",
    configName = "MinimalOsPlugin", // Preserve the enabled state in existing RuneLite profiles.
    description = "Focus on the game with a minimal, customisable interface featuring dynamic HUD visibility, "
        + "dark minimaps and fading chat.",
    tags = {"oled", "minimal", "chat", "orbs", "resizable", "widgets", "interface"}
)
public class ImmersiveUIPlugin extends Plugin
{
    @Inject private Client client;
    @Inject private ClientThread thread;
    @Inject private KeyManager keys;
    @Inject private PluginManager plugins;
    @Inject private OverlayManager overlays;
    @Inject private ConfigManager settings;
    @Inject private ItemManager items;
    @Inject private NPCManager npcs;
    @Inject private RenderCallbackManager visibility;
    @Inject private ImmersiveUIConfig config;

    private static final String HD_MINIMAP = "HD Minimap";
    private MinimapTerrain terrain;
    private GameHud hud;
    private ChatFeed feed;
    private HudOverlay overlay;
    private StatusEffects effects;
    private BuffTracker buffs;
    private NativeHealthBar nativeBar;
    private CharacterBars characterBars;
    private HitpointsBars hitpointsBars;
    private EffectPanels effectPanels;
    private OrbGroupOverlay orbGroup;
    private FreeGroupOverlay[] freeGroups;
    private MapBoundsPass beforeMap, afterMap;
    private HotkeyListener minimapKey, chatKey, hudKey, pauseKey;
    private volatile boolean running;
    // Read by the keyboard listener, updated on the client thread.
    private volatile boolean resizable;
    volatile boolean paused;

    @Provides
    ImmersiveUIConfig provideConfig(ConfigManager manager)
    {
        return manager.getConfig(ImmersiveUIConfig.class);
    }

    @Override
    protected void startUp()
    {
        upgradeSettings();
        terrain = new MinimapTerrain(client, config);
        terrain.setHdMinimap(plugins.getPlugins().stream()
            .anyMatch(p -> HD_MINIMAP.equals(p.getName()) && plugins.isPluginActive(p)));
        hud = new GameHud(client, config);
        feed = new ChatFeed(config, client::macroExpand);
        overlay = new HudOverlay(this, client, config, hud, feed);
        effects = new StatusEffects();
        buffs = new BuffTracker();
        nativeBar = new NativeHealthBar(client);
        GameSprites sprites = new GameSprites(client);
        characterBars = new CharacterBars(this, client, config, hud, effects, sprites);
        hitpointsBars = new HitpointsBars(this, client, config, characterBars, npcs, visibility);
        effectPanels = new EffectPanels(this, client, config, hud, characterBars, effects, buffs, items, sprites);
        orbGroup = new OrbGroupOverlay(this, hud.orbs, settings);
        // Keep the original overlay IDs so existing profiles retain their saved positions.
        freeGroups = new FreeGroupOverlay[]{
            new FreeGroupOverlay(this, "OledBuddyFreeOrbs", hud.orbs.freeGroup),
            new FreeGroupOverlay(this, "OledBuddyCombatTabs", hud.menuTabs.vertical.combatTabs),
            new FreeGroupOverlay(this, "OledBuddySocialTabs", hud.menuTabs.vertical.socialTabs)
        };
        beforeMap = new MapBoundsPass(this, hud, true);
        afterMap = new MapBoundsPass(this, hud, false);
        paused = false;
        resizable = false;
        running = true;
        pauseKey = shortcut(config::pauseKey, () ->
        {
            paused = !paused;
            if (paused)
            {
                terrain.stop();
                nativeBar.show();
            }
            hud.suspend();
            feed.clear();
        }, true);
        minimapKey = shortcut(config::toggleMinimap, hud::toggleMinimap, false);
        chatKey = shortcut(config::toggleChat, hud::toggleChat, false);
        hudKey = shortcut(config::toggleHud, hud::toggleHud, false);
        overlays.add(beforeMap);
        overlays.add(afterMap);
        overlays.add(orbGroup);
        for (FreeGroupOverlay group : freeGroups) overlays.add(group);
        overlays.add(overlay);
        overlays.add(hitpointsBars);
        overlays.add(characterBars);
        overlays.add(effectPanels);
    }

    private HotkeyListener shortcut(Supplier<Keybind> binding, Runnable action, boolean always)
    {
        HotkeyListener listener = new HotkeyListener(() -> resizable && (always || !paused) ? binding.get() : Keybind.NOT_SET)
        {
            @Override
            public void hotkeyPressed()
            {
                thread.invokeLater(() ->
                {
                    if (running && resizable && (always || !paused) && client.getGameState() == GameState.LOGGED_IN
                        && MapWidgets.current(client) != null)
                    {
                        action.run();
                    }
                });
            }
        };
        keys.registerKeyListener(listener);
        return listener;
    }

    @Override
    protected void shutDown()
    {
        running = false;
        resizable = false;
        for (FreeGroupOverlay group : freeGroups) overlays.remove(group);
        overlays.remove(orbGroup);
        overlays.remove(afterMap);
        overlays.remove(beforeMap);
        keys.unregisterKeyListener(pauseKey);
        keys.unregisterKeyListener(minimapKey);
        keys.unregisterKeyListener(chatKey);
        keys.unregisterKeyListener(hudKey);
        overlays.remove(effectPanels);
        overlays.remove(characterBars);
        overlays.remove(hitpointsBars);
        overlays.remove(overlay);
        MinimapTerrain oldTerrain = terrain;
        GameHud previous = hud;
        NativeHealthBar oldBar = nativeBar;
        OrbGroupOverlay previousGroup = orbGroup;
        ChatFeed oldFeed = feed;
        thread.invoke(() ->
        {
            oldTerrain.stop();
            previousGroup.saveOffset();
            previous.reset();
            oldBar.show();
            oldFeed.clear();
        });
    }

    @Subscribe
    public void onPostClientTick(PostClientTick event)
    {
        if (!running || client.getGameState() != GameState.LOGGED_IN) return;
        if (MapWidgets.current(client) == null)
        {
            if (resizable) leaveLayout();
            return;
        }
        resizable = true;
        if (paused) return;
        hud.update();
        terrain.update(System.nanoTime());
        nativeBar.update(config.characterBars() && config.replaceBars());
    }

    @Subscribe
    public void onGameTick(GameTick event)
    {
        if (running && resizable && !paused && client.getGameState() == GameState.LOGGED_IN && MapWidgets.current(client) != null)
        {
            hud.glow.sample(client);
            orbGroup.saveOffset();
            hud.combat.sample(client);
            effects.sample(client);
            buffs.sample(client);
        }
    }

    @Subscribe
    public void onGraphicChanged(GraphicChanged event)
    {
        if (running && resizable && !paused && event.getActor() == client.getLocalPlayer())
            effects.graphic(client, client.getLocalPlayer());
    }

    @Subscribe
    public void onActorDeath(ActorDeath event)
    {
        if (!running || event.getActor() != client.getLocalPlayer()) return;
        effects.death();
        buffs.death();
    }

    @Subscribe
    public void onChatMessage(ChatMessage event)
    {
        if (running && resizable && !paused)
        {
            effects.message(client, event);
            buffs.message(client, event);
        }
        if (running && resizable && !paused && !hud.hidden && client.getGameState() == GameState.LOGGED_IN
            && MapWidgets.current(client) != null)
        {
            feed.add(event, System.nanoTime());
        }
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (!running || event.getGameState() == GameState.LOADING) return;
        if (event.getGameState() == GameState.LOGGED_IN)
        {
            nativeBar.sceneLoaded();
            return;
        }
        if (event.getGameState() == GameState.HOPPING || event.getGameState() == GameState.LOGIN_SCREEN) buffs.hold();
        leaveLayout();
    }

    private void leaveLayout()
    {
        resizable = false;
        terrain.stop();
        hud.reset();
        nativeBar.show();
        feed.clear();
        effects.reset();
        buffs.reset();
        paused = false;
    }

    @Subscribe
    public void onPluginChanged(PluginChanged event)
    {
        if (running && HD_MINIMAP.equals(event.getPlugin().getName()))
            terrain.setHdMinimap(event.isLoaded());
    }

    @Subscribe
    public void onProfileChanged(ProfileChanged event)
    {
        if (running) upgradeSettings();
    }

    private void upgradeSettings()
    {
        // The old panel-dependent option has no equivalent in the style list.
        if ("WITH_PANEL".equals(settings.getConfiguration(ImmersiveUIConfig.GROUP, "frame")))
            settings.setConfiguration(ImmersiveUIConfig.GROUP, "frame", ImmersiveUIConfig.FrameStyle.NATIVE);
        String anchor = settings.getConfiguration(ImmersiveUIConfig.GROUP, "anchor");
        if (anchor != null && anchor.matches("(TOP|BOTTOM)_(LEFT|CENTER|RIGHT)"))
            settings.setConfiguration(ImmersiveUIConfig.GROUP, "anchor", ImmersiveUIConfig.Anchor.NATIVE);
        upgradeOrbStyle(settings);
        BarSettings.upgrade(settings);
        TabSettings.upgrade(settings);
        ChatSettings.upgrade(settings);
    }

    // Black cells replace the round Minimal orbs and share their colours.
    static void upgradeOrbStyle(ConfigManager settings)
    {
        String style = settings.getConfiguration(ImmersiveUIConfig.GROUP, "orbStyle");
        if (style != null && style.startsWith("MINIMAL"))
            settings.setConfiguration(ImmersiveUIConfig.GROUP, "orbStyle", ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
        if (settings.getConfiguration(ImmersiveUIConfig.GROUP, "orbValues") != null)
            settings.unsetConfiguration(ImmersiveUIConfig.GROUP, "orbValues");
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if (running && ImmersiveUIConfig.GROUP.equals(event.getGroup()) && !OrbGroupOverlay.OFFSET_KEY.equals(event.getKey()))
        {
            String key = event.getKey();
            thread.invokeLater(() ->
            {
                if (!running) return;
                // A new choice can move the orbs or hide them for good.
                hud.orbs.forgetOrbs();
                if ("toggleMinimap".equals(key) || "minimap".equals(key))
                {
                    hud.resetMinimap();
                }
                if ("toggleChat".equals(key) || "chatMode".equals(key))
                {
                    hud.resetChat();
                }
                if ("anchor".equals(key))
                {
                    hud.orbs.setManualLocation(null);
                    if (orbGroup.getPreferredLocation() != null || orbGroup.getPreferredPosition() != null)
                    {
                        overlays.resetOverlay(orbGroup);
                    }
                }
                feed.clear();
            });
        }
    }
}
