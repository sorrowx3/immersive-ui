package com.immersiveui;

import com.google.inject.Provides;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GraphicChanged;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.PostClientTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.NPCManager;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.HotkeyListener;

@PluginDescriptor(
    name = "Immersive UI",
    configName = "MinimalOsPlugin", // Preserve the enabled state in existing RuneLite profiles.
    description = "A minimalist, hotkey-driven interface that shows what you need, when you need it.",
    tags = {"oled", "minimal", "chat", "orbs", "resizable", "widgets", "interface"}
)
public class ImmersiveUIPlugin extends Plugin
{
    @Inject private Client client;
    @Inject private ClientThread thread;
    @Inject private KeyManager keys;
    @Inject private OverlayManager overlays;
    @Inject private ConfigManager settings;
    @Inject private ItemManager items;
    @Inject private NPCManager npcs;
    @Inject private RenderCallbackManager visibility;
    @Inject private ImmersiveUIConfig config;

    GameHud hud;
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
    private volatile boolean upgrading;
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
        // The preview replaces your real effects, so it never outlasts a restart.
        if ("true".equals(settings.getConfiguration(ImmersiveUIConfig.GROUP, "panelPreview")))
            settings.setConfiguration(ImmersiveUIConfig.GROUP, "panelPreview", false);
        hud = new GameHud(client, config);
        feed = new ChatFeed(config, client::macroExpand);
        effects = new StatusEffects();
        buffs = new BuffTracker();
        nativeBar = new NativeHealthBar(client);
        GameSprites sprites = new GameSprites(client);
        MeterColours colours = new MeterColours(client, config, effects, sprites);
        overlay = new HudOverlay(this, client, config, hud, feed, colours);
        characterBars = new CharacterBars(this, client, config, hud, colours);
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
        GameHud previous = hud;
        NativeHealthBar oldBar = nativeBar;
        OrbGroupOverlay previousGroup = orbGroup;
        ChatFeed oldFeed = feed;
        thread.invoke(() ->
        {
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
    public void onHitsplatApplied(HitsplatApplied event)
    {
        if (!running || !resizable || paused || event.getActor() != client.getLocalPlayer()) return;
        hud.combat.hit(event.getHitsplat());
        effects.hit(event.getHitsplat());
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
        hud.reset();
        nativeBar.show();
        feed.clear();
        effects.reset();
        buffs.reset();
        paused = false;
    }

    @Subscribe
    public void onProfileChanged(ProfileChanged event)
    {
        if (running) upgradeSettings();
    }

    private void upgradeSettings()
    {
        // Carrying a setting over must not reset where the orbs were dragged to.
        upgrading = true;
        try
        {
            upgradeAll();
        }
        finally
        {
            upgrading = false;
        }
    }

    private void upgradeAll()
    {
        // The old panel-dependent option has no equivalent in the style list.
        if ("WITH_PANEL".equals(settings.getConfiguration(ImmersiveUIConfig.GROUP, "frame")))
            settings.setConfiguration(ImmersiveUIConfig.GROUP, "frame", ImmersiveUIConfig.FrameStyle.NATIVE);
        String anchor = settings.getConfiguration(ImmersiveUIConfig.GROUP, "anchor");
        if (anchor != null && anchor.matches("(TOP|BOTTOM)_(LEFT|CENTER|RIGHT)"))
            settings.setConfiguration(ImmersiveUIConfig.GROUP, "anchor", ImmersiveUIConfig.Anchor.NATIVE);
        upgradeOrbStyle(settings);
        upgradeOrbVisibility(settings);
        BarSettings.upgrade(settings);
        LayoutSettings.upgrade(settings);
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

    // One setting replaced a choice for each orb. Keep a choice all four shared.
    // Mixed choices show the whole group, so no orb disappears unexpectedly.
    static void upgradeOrbVisibility(ConfigManager settings)
    {
        Set<String> choices = new HashSet<>();
        for (String key : new String[]{"hp", "prayer", "runOrb", "spec"})
        {
            String choice = settings.getConfiguration(ImmersiveUIConfig.GROUP, key);
            choices.add(choice == null ? ImmersiveUIConfig.Visibility.NATIVE.name() : choice);
            if (choice != null) settings.unsetConfiguration(ImmersiveUIConfig.GROUP, key);
        }
        String shared = choices.size() == 1 ? choices.iterator().next() : null;
        if (shared != null && !shared.equals(ImmersiveUIConfig.Visibility.NATIVE.name()))
            settings.setConfiguration(ImmersiveUIConfig.GROUP, "orbVisibility", shared);
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if (running && ImmersiveUIConfig.GROUP.equals(event.getGroup()) && !OrbGroupOverlay.OFFSET_KEY.equals(event.getKey()))
        {
            String key = event.getKey();
            // RuneLite reports a default that it fills in without an old value.
            boolean picked = !upgrading && event.getOldValue() != null;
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
                // Free movement keeps its place when the shape changes.
                if ("anchor".equals(key) || "orbSide".equals(key) && picked && hud.orbs.followsPanel())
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
