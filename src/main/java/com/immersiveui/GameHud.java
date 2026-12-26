package com.immersiveui;

import java.awt.Rectangle;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.MenuEntry;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InterfaceID.Chatbox;
import net.runelite.api.gameval.InterfaceID.Orbs;
import net.runelite.api.gameval.InterfaceID.ToplevelOsrsStretch;
import net.runelite.api.gameval.InterfaceID.ToplevelPreEoc;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.util.Text;

final class GameHud
{
    // The game's own handler for its chat tabs, and the view it uses while none is open.
    private static final int CHAT_TAB_SCRIPT = 175;
    private static final int CHAT_CLOSED = 1337;

    private final Client client;
    private final ImmersiveUIConfig config;
    final WidgetChanges changes = new WidgetChanges();
    final MenuTabs menuTabs;
    final OrbLayout orbs;
    final CombatTimer combat = new CombatTimer();
    final BarGlow glow = new BarGlow();
    private boolean enterToChat;
    private final Set<String> actions = new HashSet<>();
    private final Set<Widget> panelPath = Collections.newSetFromMap(new IdentityHashMap<>());
    private String lastActions;
    private boolean disabledMouseText;
    private boolean closed;
    private boolean fighting;
    // Null follows the profile. A manual choice stays stable across panel and combat changes.
    private Boolean chatChoice;
    private Boolean minimapHidden;
    private int chatTab;
    private int mode;
    boolean chatHidden;
    boolean hidden;
    boolean modern;

    GameHud(Client client, ImmersiveUIConfig config)
    {
        this.client = client;
        this.config = config;
        menuTabs = new MenuTabs(client, config, changes);
        orbs = new OrbLayout(client, config, changes, menuTabs);
    }

    void toggleChat()
    {
        boolean normal = config.chatMode().hide(panelClosed(), fighting);
        if (client.getVarcIntValue(VarClientID.CHAT_VIEW) != CHAT_CLOSED)
        {
            chatChoice = toggle(chatChoice, normal);
            return;
        }
        // The game has collapsed the chat box, so there is nothing for us to reveal until a tab opens.
        chatChoice = normal ? Boolean.FALSE : null;
        client.runScript(CHAT_TAB_SCRIPT, 1, chatTab);
    }

    void resetChat()
    {
        chatChoice = null;
    }

    void toggleMinimap()
    {
        minimapHidden = toggle(minimapHidden, config.minimap().hide(panelClosed(), fighting));
    }

    private static Boolean toggle(Boolean choice, boolean normal)
    {
        boolean current = choice == null ? normal : choice;
        return current == normal ? !current : null;
    }

    private boolean panelClosed()
    {
        return client.getTopLevelInterfaceId() == InterfaceID.TOPLEVEL_PRE_EOC
            && client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL) == -1;
    }

    /** Whether the side panel shows no contents. */
    boolean sidePanelClosed()
    {
        return panelClosed() || changes.hidden(client.getWidget(modern
            ? ToplevelPreEoc.SIDE_CONTAINER : ToplevelOsrsStretch.SIDE_CONTAINER));
    }

    /** Whether the player fights, or stopped within the delay under General. */
    boolean fighting()
    {
        // A tick lasts 0.6 seconds. Round up, so that the controls never hide early.
        // The range only limits new input, so a profile can still hold a shorter time.
        return combat.visible(1 + (Math.max(ImmersiveUIConfig.MIN_COMBAT_SECONDS, config.combatSeconds()) * 5 + 2) / 3);
    }

    /** Orbs and tabs that can sit next to the side panel. */
    List<Rectangle> besidePanel()
    {
        List<Rectangle> bounds = menuTabs.visible(modern);
        Rectangle reserved = orbs.reservedOrbs();
        if (reserved != null) bounds.add(reserved);
        return bounds;
    }

    void resetMinimap()
    {
        minimapHidden = null;
    }

    boolean supported()
    {
        return MapWidgets.current(client) != null;
    }

    void toggleHud()
    {
        if (supported()) hidden = !hidden;
    }

    void reset()
    {
        suspend();
        mode = 0;
        modern = closed = fighting = false;
        resetChat();
        resetMinimap();
        enterToChat = false;
        combat.reset();
        glow.reset();
    }

    void suspend()
    {
        changes.clearMasks();
        menuTabs.vertical.clear();
        orbs.clear();
        changes.restore();
        setMouseHidden(false);
        hidden = chatHidden = false;
    }

    void update()
    {
        MapWidgets mapWidgets = MapWidgets.current(client);
        if (mapWidgets == null)
        {
            reset();
            return;
        }
        changes.clearMasks();
        menuTabs.vertical.clear();
        orbs.clear();
        int top = client.getTopLevelInterfaceId();
        if (mode != top)
        {
            changes.restore();
            if (mode != 0) hidden = false;
            mode = top;
        }
        modern = mapWidgets == MapWidgets.MODERN;
        closed = panelClosed();
        fighting = fighting();
        setMouseHidden(hidden || filterMouse());
        changes.begin();
        try
        {
            if (hidden)
            {
                hideHudControls();
                tabs();
                return;
            }

            boolean prompt = promptOpen(client);
            String input = client.getVarcStrValue(VarClientID.CHATINPUT);
            Widget line = client.getWidget(Chatbox.INPUT);
            if (locked(line)) enterToChat = true;
            int view = client.getVarcIntValue(VarClientID.CHAT_VIEW);
            if (view >= 0 && view <= 6) chatTab = view;
            boolean hideChat = (chatChoice == null ? config.chatMode().hide(closed, fighting) : chatChoice)
                && !prompt && (config.fadeChat() && config.showTypingInput() || input == null || input.isEmpty());
            // Leave the universe and its key listener alive for typing and dialogs.
            if (hideChat) hide(Chatbox.CONTROLS, Chatbox.CHATAREA);
            chatHidden = hideChat || view == CHAT_CLOSED;

            if (config.multi().hide(closed, fighting)) hide(modern ? ToplevelPreEoc.MULTIWAY_ICON : ToplevelOsrsStretch.MULTIWAY_ICON);
            if (config.grave().hide(closed, fighting)) hide(modern ? ToplevelPreEoc.GRAVESTONE : ToplevelOsrsStretch.GRAVESTONE);
            if (config.xpTracker().hide(closed, fighting)) hide(InterfaceID.XpDrops.CONTAINER);
            tabs();
            boolean hideMap = minimapHidden == null ? config.minimap().hide(closed, fighting) : minimapHidden;
            boolean shortcutHidesMap = Boolean.TRUE.equals(minimapHidden);
            buttons(shortcutHidesMap);
            if (config.compass().hide(closed, fighting) || shortcutHidesMap && config.includeCompass())
                hide(mapWidgets.compass, mapWidgets.compassClick);
            if (hideMap) hide(mapWidgets.minimap);
            if (hideMap || config.frame() != ImmersiveUIConfig.FrameStyle.NATIVE)
                hide(mapWidgets.frame);
            orbs.prepare(client.getWidget(modern ? ToplevelPreEoc.MAP_CONTAINER : ToplevelOsrsStretch.MAP_CONTAINER));
            map(hideMap);
        }
        finally
        {
            changes.finish();
            menuTabs.vertical.position();
            changes.applyMasks();
        }
    }

    private static boolean locked(Widget input)
    {
        return input != null && input.getText() != null && input.getText().contains("Press Enter to Chat");
    }

    // A null line hides the prompt. An empty line shows the blinking caret
    // when the client's own Enter-to-chat mode has just unlocked the input.
    String typingLine()
    {
        if (!chatHidden || !config.fadeChat() || !config.showTypingInput()
            || client.getFocusedInputFieldWidget() != null || promptOpen(client)
            || client.getVarcIntValue(VarClientID.WORLDMAP_SEARCHING) == 1
            || client.getVarcIntValue(VarClientID.DISPLAYNAME_INPUT_LISTENING) == 1) return null;
        Widget line = client.getWidget(Chatbox.INPUT);
        if (locked(line)) return null;
        String draft = client.getVarcStrValue(VarClientID.CHATINPUT);
        if (draft != null && !draft.isEmpty()) return draft;
        return enterToChat && line != null ? "" : null;
    }

    static boolean promptOpen(Client client)
    {
        if (client.getVarcIntValue(VarClientID.MESLAYERMODE) != 0) return true;
        Widget modal = client.getWidget(Chatbox.CHATMODAL);
        if (modal != null && modal.getNestedChildren().length > 0) return true;
        Widget display = client.getWidget(Chatbox.CHATDISPLAY);
        Widget messages = client.getWidget(Chatbox.MES_LAYER_HIDE);
        return (display != null && display.isSelfHidden() || messages != null && messages.isSelfHidden())
            && client.getVarcIntValue(VarClientID.CHAT_VIEW) != CHAT_CLOSED;
    }

    boolean idle()
    {
        return Math.min(client.getMouseIdleTicks(), client.getKeyboardIdleTicks()) >= 50 * config.idleDelay();
    }

    private void tabs()
    {
        boolean show = config.showTabsCombat() && fighting;
        boolean idleHide = !show && config.hideTabsIdle() && idle();
        menuTabs.update(modern, closed, fighting, idleHide, show);
    }

    private void buttons(boolean shortcutHidesMap)
    {
        boolean hideOrbs = shortcutHidesMap && config.includeOrbs() || config.orbVisibility().hide(closed, fighting);
        boolean hideButtons = shortcutHidesMap && config.includeMinimapButtons();
        if (hideOrbs) hide(Orbs.ORB_HEALTH, Orbs.ORB_PRAYER, Orbs.ORB_RUNENERGY, Orbs.ORB_SPECENERGY);
        if (hideButtons || config.xp().hide(closed, fighting)) hide(Orbs.XP_DROPS);
        if (hideButtons || config.world().hide(closed, fighting)) hide(Orbs.ORB_WORLDMAP, Orbs.TOOLTIP, Orbs.WORLDMAP_TOOLTIP);
        if (hideButtons || config.store().hide(closed, fighting)) hide(Orbs.ORB_STORE);
        if (hideButtons || config.activity().hide(closed, fighting)) hide(Orbs.ORB_CONTENTRECOM);
        if (hideButtons || config.wiki().hide(closed, fighting)) hide(Orbs.WIKI, Orbs.WIKI_ICON);
        // Classic has a regular logout tab, never a minimap X.
        if (modern && (hideButtons || config.logoutX().hide(closed, fighting)))
            hide(ToplevelPreEoc.STONE10, ToplevelPreEoc.ICON10);
    }

    private void map(boolean noMap)
    {
        if (noMap)
        {
            int first = modern ? ToplevelPreEoc.MAP_NOCLICK_0 : ToplevelOsrsStretch.MAP_NOCLICK_0;
            int last = modern ? ToplevelPreEoc.MAP_NOCLICK_5 : ToplevelOsrsStretch.MAP_NOCLICK_5;
            for (int id = first; id <= last; id++) hide(id);
        }
        int container = modern ? ToplevelPreEoc.MAP_CONTAINER : ToplevelOsrsStretch.MAP_CONTAINER;
        if (orbs.side() != ImmersiveUIConfig.OrbSide.NATIVE || orbs.freeMovement() || orbs.followsPanel())
        {
            orbs.position(client.getWidget(container));
        }
    }

    private void hide(int... ids)
    {
        for (int id : ids) changes.hide(client.getWidget(id));
    }

    // Only mask known HUD branches. Unknown roots can contain the viewport,
    // inventory, interfaces attached to the panel, or an active game dialogue.
    private void hideHudControls()
    {
        // A client layout may put several controls under a shared parent.
        // Keep that parent in place even if it also contains HUD artwork.
        if (modern)
        {
            keepPanelPath(ToplevelPreEoc.SIDE_CONTAINER);
            keepPanelPath(ToplevelPreEoc.SIDE_MOVABLE_LAYER);
            keepPanelPath(ToplevelPreEoc.SIDE_STATIC_LAYER);
            maskHud(ToplevelPreEoc.MAP_CONTAINER, ToplevelPreEoc.PM_CONTAINER, ToplevelPreEoc.XP_DROPS,
                ToplevelPreEoc.STONE10, ToplevelPreEoc.ICON10,
                ToplevelPreEoc.MULTIWAY_ICON, ToplevelPreEoc.GRAVESTONE, ToplevelPreEoc.HPBAR_HUD,
                ToplevelPreEoc.STAT_BOOSTS_HUD, ToplevelPreEoc.BUFF_BAR, ToplevelPreEoc.PVP_ICONS,
                ToplevelPreEoc.NOTIFICATIONS, ToplevelPreEoc.OVERLAY_HUD);
        }
        else
        {
            keepPanelPath(ToplevelOsrsStretch.SIDE_MENU);
            keepPanelPath(ToplevelOsrsStretch.SIDE_CONTAINER);
            maskHud(ToplevelOsrsStretch.MAP_CONTAINER, ToplevelOsrsStretch.PM_CONTAINER, ToplevelOsrsStretch.XP_DROPS,
                ToplevelOsrsStretch.MULTIWAY_ICON, ToplevelOsrsStretch.GRAVESTONE, ToplevelOsrsStretch.HPBAR_HUD,
                ToplevelOsrsStretch.STAT_BOOSTS_HUD, ToplevelOsrsStretch.BUFF_BAR, ToplevelOsrsStretch.PVP_ICONS,
                ToplevelOsrsStretch.NOTIFICATIONS, ToplevelOsrsStretch.OVERLAY_HUD);
        }
        if (!promptOpen(client))
            maskHud(modern ? ToplevelPreEoc.CHAT_CONTAINER : ToplevelOsrsStretch.CHAT_CONTAINER);
        panelPath.clear();
    }

    private void keepPanelPath(int id)
    {
        Widget w = client.getWidget(id);
        while (w != null && panelPath.add(w))
        {
            w = w.getParent();
        }
    }

    private void maskHud(int... ids)
    {
        for (int id : ids)
        {
            Widget widget = client.getWidget(id);
            if (widget != null && !panelPath.contains(widget)) changes.hide(widget);
        }
    }

    private boolean filterMouse()
    {
        if (config.mouseText() == ImmersiveUIConfig.MouseText.HIDE_ALL) return true;
        if (config.mouseText() == ImmersiveUIConfig.MouseText.NATIVE || client.isMenuOpen() || client.isWidgetSelected()) return false;
        String filter = config.actions();
        if (!filter.equals(lastActions))
        {
            lastActions = filter;
            actions.clear();
            Arrays.stream(filter.split(",")).map(GameHud::normalize).filter(s -> !s.isEmpty()).forEach(actions::add);
        }
        MenuEntry[] entries = client.getMenu().getMenuEntries();
        if (entries.length == 0) return false;
        MenuEntry top = entries[entries.length - 1];
        String option = normalize(top.getOption());
        return actions.contains(option) || actions.contains(option + " " + normalize(top.getTarget()));
    }

    private static String normalize(String value)
    {
        return value == null ? "" : Text.removeTags(value).replace('\u00a0', ' ').trim().toLowerCase(Locale.ROOT);
    }

    private void setMouseHidden(boolean hide)
    {
        if (hide && client.isMouseoverTextEnabled())
        {
            disabledMouseText = true;
            client.setMouseoverTextEnabled(false);
        }
        else if (!hide && disabledMouseText)
        {
            disabledMouseText = false;
            client.setMouseoverTextEnabled(true);
        }
    }
}
