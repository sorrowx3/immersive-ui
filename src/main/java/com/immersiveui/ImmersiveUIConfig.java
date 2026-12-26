package com.immersiveui;

import java.awt.Color;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Locale;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(ImmersiveUIConfig.GROUP)
public interface ImmersiveUIConfig extends Config
{
    String GROUP = "minimalos"; // Existing profiles store their preferences under this key.

    /** Menu text for choices whose names are their labels, in the same sentence case as the rest. */
    static String label(Enum<?> choice)
    {
        String name = choice.name().replace('_', ' ');
        return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
    }

    enum Visibility
    {
        NATIVE, HIDDEN, WITH_PANEL, IN_COMBAT;

        @Override public String toString() { return label(this); }

        boolean hide(boolean closed, boolean fighting)
        {
            return this == HIDDEN || this == WITH_PANEL && closed || this == IN_COMBAT && !fighting;
        }
    }

    enum OrbStyle
    {
        NATIVE("Native"), STRIP("Stone strip"), BLACK_CELLS("Black cells");

        private final String label;

        OrbStyle(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    enum FrameStyle { NATIVE, MINIMAL, HIDDEN }
    enum TabLayout
    {
        NATIVE("Native"), VERTICAL_LEFT("Left"), VERTICAL_RIGHT("Right"), FREE_MOVEMENT("Free movement");

        private final String label;

        TabLayout(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    enum TabPreset
    {
        NATIVE("None"),
        HIDE_ALL("All tabs"),
        HIDE_COMBAT("Combat to spellbook"),
        HIDE_SOCIAL("Clan to music");

        private final String label;

        TabPreset(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    enum MouseText
    {
        NATIVE, HIDE_LISTED, HIDE_ALL;

        @Override public String toString() { return label(this); }
    }
    enum Anchor
    {
        NATIVE("Minimap"), SIDE_PANEL("Side panel"), FREE_MOVEMENT("Free movement");

        private final String label;

        Anchor(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }
    enum Meter { HITPOINTS, PRAYER, RUN, SPECIAL, OFF }
    enum Edge { OFF, LEFT, RIGHT, TOP, BOTTOM }
    enum GlowMode
    {
        BELOW_PERCENT("Below percentage"), BELOW_POINTS("Below points"),
        ABOVE_PERCENT("Above percentage"), ABOVE_POINTS("Above points"), OFF("Off");

        private final String label;

        GlowMode(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    enum BarEffect
    {
        OFF("Off"), GLOW("Glow"), BREATHING("Breathing");

        private final String label;

        BarEffect(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }
    enum PrayerFlick
    {
        OFF("Off"), PRAYING("While praying"), ALWAYS("Always");

        private final String label;

        PrayerFlick(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    enum PanelAnchor
    {
        SIDE_PANEL("Side panel"), CHARACTER("Character");

        private final String label;

        PanelAnchor(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    enum PanelSide
    {
        LEFT, RIGHT, ABOVE, BELOW;

        PanelSide opposite()
        {
            switch (this)
            {
                case LEFT: return RIGHT;
                case RIGHT: return LEFT;
                case ABOVE: return BELOW;
                default: return ABOVE;
            }
        }
    }

    enum BarVisibility
    {
        ALWAYS, IN_COMBAT;

        @Override public String toString() { return label(this); }
    }

    enum PanelVisibility
    {
        ALWAYS, WITH_PANEL, IN_COMBAT;

        @Override public String toString() { return label(this); }

        boolean hide(boolean closed, boolean fighting)
        {
            return this == WITH_PANEL && closed || this == IN_COMBAT && !fighting;
        }
    }

    enum HitpointsText
    {
        OFF("Off"), PERCENT("Percent"), HITPOINTS("Hitpoints");

        private final String label;

        HitpointsText(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    enum EffectTimer { OFF, SECONDS, TICKS }

    /** The sides of a panel, and two shapes that only the orbs have. */
    enum OrbSide
    {
        NATIVE("Native"), LEFT("Left"), RIGHT("Right"), ABOVE("Above"), BELOW("Below"), TWO_ROWS("Two rows");

        private final String label;

        OrbSide(String label) { this.label = label; }

        boolean column() { return this == LEFT || this == RIGHT; }

        /** The side to use, or the given one for the shapes without a side. */
        PanelSide or(PanelSide usual)
        {
            return this == NATIVE || this == TWO_ROWS ? usual : PanelSide.valueOf(name());
        }

        @Override public String toString() { return label; }
    }

    @ConfigSection(name = "General", description = "Set your shortcuts, how long combat controls stay and what the mouseover text shows. Shortcut toggles reset on logout.",
        position = 0, closedByDefault = false)
    String general = "general";

    int MIN_COMBAT_SECONDS = 10;

    @ConfigItem(keyName = "combatSeconds", name = "Combat ends after", section = general, position = 0,
        description = "Seconds to keep In combat controls, bars and panels, and Show in combat tabs, visible after you last attacked or took damage. Below 18, they hide and return between poison hits.")
    @Range(min = MIN_COMBAT_SECONDS, max = 60)
    @Units(Units.SECONDS)
    default int combatSeconds() { return 20; }

    @ConfigItem(keyName = "orbInset", name = "Side panel spacing", section = general, position = 1,
        description = "Space between the side panel and the status orbs, buffs and debuffs attached to it. Each buff and debuff panel also has its own distance, added to this.")
    @Range(min = 0, max = 60)
    @Units(Units.PIXELS)
    default int orbInset() { return 10; }

    @ConfigItem(keyName = "mouseText", name = "Mouseover text", section = general, position = 2,
        description = "Filter the native top-left action label. Hide listed hides the actions below. Right-click options stay available.")
    default MouseText mouseText() { return MouseText.NATIVE; }

    @ConfigItem(keyName = "actions", name = "Actions to hide", section = general, position = 3,
        description = "Comma-separated action names or full actions with targets. Case insensitive.")
    default String actions() { return "Walk here"; }

    @ConfigItem(keyName = "toggleHud", name = "Hide HUD shortcut", section = general, position = 4,
        description = "Hide HUD controls while keeping the side panel, its tabs and bars, the overhead bars, fading messages and your typing line available. Press again to restore.")
    default Keybind toggleHud() { return new Keybind(KeyEvent.VK_H, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK); }

    @ConfigItem(keyName = "includeBuffs", name = "HUD shortcut hides buffs", section = general, position = 5,
        description = "Also hide the buff and debuff panels with the Hide HUD shortcut. Showing the HUD restores their own visibility.")
    default boolean includeBuffs() { return true; }

    @ConfigItem(keyName = "pauseKey", name = "Native layout shortcut", section = general, position = 6,
        description = "Suspend every Immersive UI feature except this shortcut. Press again to resume.")
    default Keybind pauseKey() { return new Keybind(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK); }

    @ConfigItem(keyName = "toggleChat", name = "Chat shortcut", section = general, position = 7,
        description = "Show or hide the chat box and its tabs. If you closed it with a chat tab, click a tab to open it. Input prompts take priority.")
    default Keybind toggleChat() { return new Keybind(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK); }

    @ConfigItem(keyName = "toggleMinimap", name = "Minimap shortcut", section = general, position = 8,
        description = "Hide or show the minimap without changing saved visibility. Clear the binding to disable it.")
    default Keybind toggleMinimap() { return new Keybind(KeyEvent.VK_M, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK); }

    @ConfigItem(keyName = "includeCompass", name = "Minimap shortcut hides compass", section = general, position = 9,
        description = "Hide the compass when the shortcut hides the map. Showing the map restores the normal compass setting.")
    default boolean includeCompass() { return true; }

    @ConfigItem(keyName = "includeMinimapButtons", name = "Minimap shortcut hides buttons", section = general, position = 10,
        description = "Also hide the XP button, world map, store, activity adviser, Wiki banner and Modern logout X with the minimap shortcut. Showing the map restores their individual settings.")
    default boolean includeMinimapButtons() { return false; }

    @ConfigItem(keyName = "includeOrbs", name = "Minimap shortcut hides orbs", section = general, position = 11,
        description = "Also hide the status orbs with the minimap shortcut. Showing the map restores their own visibility.")
    default boolean includeOrbs() { return false; }

    @ConfigSection(name = "Minimap & indicators", description = "Choose when the minimap, the buttons around it and other indicators show.",
        position = 1, closedByDefault = true)
    String map = "map";

    @ConfigItem(keyName = "minimap", name = "Minimap", section = map, position = 0,
        description = "Normal visibility. With panel hides the map when the Modern side panel closes. In combat shows it only while you fight. The shortcut can temporarily override this.")
    default Visibility minimap() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "frame", name = "Map & compass frame", section = map, position = 1,
        description = "Resizable layouts only. Native keeps the game artwork. Minimal draws thin black rims. Hidden removes the frame.")
    default FrameStyle frame() { return FrameStyle.NATIVE; }

    @ConfigItem(keyName = "compass", name = "Compass", section = map, position = 2,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility compass() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "xp", name = "XP button", section = map, position = 3,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility xp() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "world", name = "World map", section = map, position = 4,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility world() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "store", name = "Store", section = map, position = 5,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility store() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "activity", name = "Activity adviser", section = map, position = 6,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility activity() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "wiki", name = "Wiki banner", section = map, position = 7,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility wiki() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "logoutX", name = "Logout X (Modern)", section = map, position = 8,
        description = "Only affects the logout X beside the minimap in Resizable Modern. With panel hides it when the side panel closes. In combat shows it only while you fight.")
    default Visibility logoutX() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "xpTracker", name = "XP drops", section = map, position = 9,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility xpTracker() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "multi", name = "Multicombat icon", section = map, position = 10,
        description = "Hiding this removes the area warning. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility multi() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "grave", name = "Grave indicator", section = map, position = 11,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility grave() { return Visibility.NATIVE; }

    @ConfigSection(name = "Status orbs", description = "Choose a style and visibility, then arrange the orbs in resizable layouts.",
        position = 2, closedByDefault = true)
    String orbs = "orbs";

    @ConfigItem(keyName = "orbStyle", name = "Style", section = orbs, position = 0,
        description = "Stone strip frames the four values like the inventory, with a meter in each cell. Black cells fill with colour. Both keep the game's buttons. Resizable layouts only.")
    default OrbStyle orbStyle() { return OrbStyle.NATIVE; }

    @ConfigItem(keyName = "orbVisibility", name = "Visibility", section = orbs, position = 1,
        description = "Choose when all four orbs show. With panel hides them when the Modern side panel closes. In combat shows them only while you fight.")
    default Visibility orbVisibility() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "order", name = "Order", section = orbs, position = 2,
        description = "List hp, prayer, run, spec in your chosen order. Missing entries are appended.")
    default String order() { return "hp, prayer, run, spec"; }

    @ConfigItem(keyName = "anchor", name = "Attach to", section = orbs, position = 3,
        description = "Attach the orbs to the minimap or the side panel, or move them freely. Both offer the same sides. Free movement lets you Alt-drag or snap the group. Alt-right-click resets placement.")
    default Anchor anchor() { return Anchor.NATIVE; }

    @ConfigItem(keyName = "orbSide", name = "Side", section = orbs, position = 4,
        description = "Left and right are columns. Above and below are rows. The orbs use the opposite side if they do not fit. Native keeps the game's curve, or a row for Stone strip and Black cells. Native at the side panel and Two rows sit above the side panel or below the minimap. With Free movement, this only sets the shape.")
    default OrbSide orbSide() { return OrbSide.NATIVE; }

    @ConfigItem(keyName = "gap", name = "Native orb gap", section = orbs, position = 5,
        description = "Space between neighbouring Native orbs, except in the game's curve. Stone strip and Black cells always sit together.")
    @Range(min = 0, max = 60)
    @Units(Units.PIXELS)
    default int gap() { return 3; }

    @ConfigItem(keyName = "orbBrightness", name = "Fill brightness", section = orbs, position = 6,
        description = "Dims the Stone strip meters and Black cells. 100% matches the bars. Pick the colours themselves under Orb & bar colours. Icons, numbers and status bars are unaffected.")
    @Range(min = 20, max = 100)
    @Units(Units.PERCENT)
    default int orbBrightness() { return 100; }

    @ConfigItem(keyName = "orbTransparency", name = "Background transparency", section = orbs, position = 7,
        description = "How much of the game shows through the black background of Black cells. 0% is solid black and 100% has no background. Fills, icons and numbers are unaffected. Has no effect on Native or Stone strip.")
    @Range(min = 0, max = 100)
    @Units(Units.PERCENT)
    default int orbTransparency() { return 20; }

    @ConfigSection(name = "Side panel tabs", description = "Hide tabs as a group, when idle or one by one, and choose where they sit.",
        position = 3, closedByDefault = true)
    String tabs = "tabs";

    @ConfigItem(keyName = "tabPreset", name = "Hide a group", section = tabs, position = 0,
        description = "Hide every tab, or one of the two groups. None uses only the individual settings below. Clan to music includes the logout tab in Resizable Classic.")
    default TabPreset tabPreset() { return TabPreset.NATIVE; }

    @ConfigItem(keyName = "hideTabsIdle", name = "Hide when idle", section = tabs, position = 1,
        description = "Hide the tabs after the delay below. Mouse or keyboard activity brings them back.")
    default boolean hideTabsIdle() { return false; }

    @ConfigItem(keyName = "idleDelay", name = "Idle after", section = tabs, position = 2,
        description = "Seconds without mouse or keyboard activity before Hide when idle takes effect.")
    @Range(min = 5, max = 900)
    @Units(Units.SECONDS)
    default int idleDelay() { return 300; }

    @ConfigItem(keyName = "showTabsCombat", name = "Show in combat", section = tabs, position = 3,
        description = "Temporarily ignore idle hiding and Hide a group during combat. Individual button settings still apply.")
    default boolean showTabsCombat() { return false; }

    @ConfigItem(keyName = "tabLayout", name = "Side", section = tabs, position = 4,
        description = "Native keeps the game rows. Left and right stack the tabs in a column on that side of the game view. Free movement lets you Alt-drag the two vertical groups separately. Alt-right-click resets one group. Classic keeps native rows unless the inventory already blocks clicks independently.")
    default TabLayout tabLayout() { return TabLayout.NATIVE; }

    @ConfigItem(keyName = "closeTabGaps", name = "Close gaps", section = tabs, position = 5,
        description = "Slide remaining buttons together in rows or columns. Turn off to keep the original slots.")
    default boolean closeTabGaps() { return true; }

    @ConfigItem(keyName = "combatTab", name = "Combat options", section = tabs, position = 6,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility combatTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "skillsTab", name = "Skills", section = tabs, position = 7,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility skillsTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "questsTab", name = "Quests", section = tabs, position = 8,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility questsTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "inventoryTab", name = "Inventory", section = tabs, position = 9,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility inventoryTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "equipmentTab", name = "Equipment", section = tabs, position = 10,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility equipmentTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "prayerTab", name = "Prayer", section = tabs, position = 11,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility prayerTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "spellbookTab", name = "Spellbook", section = tabs, position = 12,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility spellbookTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "clanTab", name = "Clan", section = tabs, position = 13,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility clanTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "accountTab", name = "Account management", section = tabs, position = 14,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility accountTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "friendsTab", name = "Friends", section = tabs, position = 15,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility friendsTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "settingsTab", name = "Settings", section = tabs, position = 16,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility settingsTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "emotesTab", name = "Emotes", section = tabs, position = 17,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility emotesTab() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "musicTab", name = "Music", section = tabs, position = 18,
        description = "With panel hides this button when the Modern side panel closes. In combat shows it only while you fight. Game shortcuts still work.")
    default Visibility musicTab() { return Visibility.NATIVE; }

    @ConfigSection(name = "Side panel bars", description = "Show your status as bars along the edges of the side panel. Resizable layouts only.",
        position = 4, closedByDefault = true)
    String bars = "bars";

    @ConfigItem(keyName = "barsEnabled", name = "Show bars", section = bars, position = 0,
        description = "Show bars on the visible side panel in Resizable Classic and Resizable Modern.")
    default boolean barsEnabled() { return false; }

    @ConfigItem(keyName = "barsVisibility", name = "Visibility", section = bars, position = 1,
        description = "In combat shows the bars only while you fight, and for the Combat ends after delay under General. They always hide with the side panel.")
    default BarVisibility barsVisibility() { return BarVisibility.ALWAYS; }

    @ConfigItem(keyName = "hpEdge", name = "Hitpoints", section = bars, position = 2,
        description = "Choose an edge or Off. Meters on the same edge stack towards the centre.")
    default Edge hpEdge() { return Edge.LEFT; }

    @ConfigItem(keyName = "prayerEdge", name = "Prayer", section = bars, position = 3,
        description = "Choose an edge or Off. Meters on the same edge stack towards the centre.")
    default Edge prayerEdge() { return Edge.RIGHT; }

    @ConfigItem(keyName = "runEdge", name = "Run energy", section = bars, position = 4,
        description = "Choose an edge or Off. Meters on the same edge stack towards the centre.")
    default Edge runEdge() { return Edge.OFF; }

    @ConfigItem(keyName = "specialEdge", name = "Special attack", section = bars, position = 5,
        description = "Choose an edge or Off. Meters on the same edge stack towards the centre.")
    default Edge specialEdge() { return Edge.OFF; }

    @ConfigItem(keyName = "hideFull", name = "Hide full bars", section = bars, position = 6,
        description = "Hide meters at or above maximum.")
    default boolean hideFull() { return false; }

    @ConfigItem(keyName = "values", name = "Numbers", section = bars, position = 7,
        description = "Show points at the top of vertical bars and in the centre of horizontal bars.")
    default boolean values() { return false; }

    @ConfigItem(keyName = "barWidth", name = "Thickness", section = bars, position = 8,
        description = "Sets bar thickness in Modern and for horizontal bars in Classic. Vertical Classic bars share the width of each side pillar when available.")
    @Range(min = 3, max = 30)
    @Units(Units.PIXELS)
    default int barWidth() { return 8; }

    @ConfigItem(keyName = "inset", name = "Move inward", section = bars, position = 9,
        description = "Zero follows the panel border. Positive moves the bars inward and negative moves them outward.")
    @Range(min = -40, max = 40)
    @Units(Units.PIXELS)
    default int inset() { return 0; }

    @ConfigSection(name = "Overhead bars", description = "Show your status bars above your own character, and match the hitpoints bars over everyone else. Resizable layouts only.",
        position = 5, closedByDefault = true)
    String overhead = "overhead";

    @ConfigItem(keyName = "characterBars", name = "Show bars", section = overhead, position = 0,
        description = "Stack cells above your own character. Everyone else's hitpoints bars get the same style, unless you turn that off below. The cells fill with colour and turn their number orange at 25% or lower.")
    default boolean characterBars() { return false; }

    @ConfigItem(keyName = "characterVisibility", name = "Visibility", section = overhead, position = 1,
        description = "Choose visibility for your own bars. With panel hides them while the side panel is closed. In combat shows them only while you fight, and for the Combat ends after delay under General.")
    default PanelVisibility characterVisibility() { return PanelVisibility.ALWAYS; }

    @ConfigItem(keyName = "characterHp", name = "Hitpoints", section = overhead, position = 2,
        description = "Include hitpoints. If you turn it off, yours appears on its own when the game shows it.")
    default boolean characterHp() { return true; }

    @ConfigItem(keyName = "characterPrayer", name = "Prayer", section = overhead, position = 3,
        description = "Include prayer.")
    default boolean characterPrayer() { return true; }

    @ConfigItem(keyName = "characterRun", name = "Run energy", section = overhead, position = 4,
        description = "Include run energy.")
    default boolean characterRun() { return false; }

    @ConfigItem(keyName = "characterSpecial", name = "Special attack", section = overhead, position = 5,
        description = "Include special attack.")
    default boolean characterSpecial() { return false; }

    @ConfigItem(keyName = "characterText", name = "Numbers", section = overhead, position = 6,
        description = "Show the current value on each bar.")
    default boolean characterText() { return true; }

    @ConfigItem(keyName = "characterFlick", name = "Prayer bar tick", section = overhead, position = 7,
        description = "Sweep a line across your prayer bar once per game tick, to time prayer flicks. It never shows which prayer to use.")
    default PrayerFlick characterFlick() { return PrayerFlick.OFF; }

    @ConfigItem(keyName = "characterWidth", name = "Width", section = overhead, position = 8,
        description = "Width of your bars.")
    @Range(min = 32, max = 200)
    @Units(Units.PIXELS)
    default int characterWidth() { return 54; }

    @ConfigItem(keyName = "characterBarHeight", name = "Height", section = overhead, position = 9,
        description = "Height of each of your bars. Numbers need at least 10, and get larger from 18.")
    @Range(min = 8, max = 40)
    @Units(Units.PIXELS)
    default int characterBarHeight() { return 14; }

    @ConfigItem(keyName = "characterGap", name = "Gap", section = overhead, position = 10,
        description = "Space between the stacked bars. At zero they share a border.")
    @Range(min = 0, max = 20)
    @Units(Units.PIXELS)
    default int characterGap() { return 0; }

    @ConfigItem(keyName = "characterTransparency", name = "Background transparency", section = overhead, position = 11,
        description = "How much of the game shows through the black background of the overhead bars. 0% is solid black and 100% has no background. Fills and numbers are unaffected.")
    @Range(min = 0, max = 100)
    @Units(Units.PERCENT)
    default int characterTransparency() { return 20; }

    @ConfigItem(keyName = "characterHeight", name = "Raise", section = overhead, position = 12,
        description = "Positive moves the bars up and negative moves them down.")
    @Range(min = -200, max = 200)
    @Units(Units.PIXELS)
    default int characterHeight() { return 0; }

    @ConfigItem(keyName = "characterFixed", name = "Fixed position", section = overhead, position = 13,
        description = "Keep the bars at one height above your tile. When off, they follow the height of your character's model, including weapons and animations.")
    default boolean characterFixed() { return false; }

    @ConfigItem(keyName = "replaceBars", name = "Replace everyone's bars", section = overhead, position = 14,
        description = "Replace the game's hitpoints bars over you, other players and monsters with this style while Show bars is on. Turn off to keep the native bars over everyone else.")
    default boolean replaceBars() { return true; }

    @ConfigItem(keyName = "replaceText", name = "Monster numbers", section = overhead, position = 15,
        description = "Hitpoints are estimates for most larger monsters, because the game only sends how full a bar is. They are exact for small monsters and for a boss with the game's own boss bar. Monsters without a known maximum show a percentage, and so does the player you target if Opponent numbers is on.")
    default HitpointsText replaceText() { return HitpointsText.HITPOINTS; }

    @ConfigItem(keyName = "playerText", name = "Opponent numbers", section = overhead, position = 16,
        description = "Show how full the bar is as a percentage over the player you target, and for five seconds after. Works with any choice under Monster numbers. Bars over all other players have no number.")
    default boolean playerText() { return false; }

    @ConfigSection(name = "Orb & bar colours", description = "Colours for the Stone strip and Black cells orbs, the side panel bars and the overhead bars.",
        position = 6, closedByDefault = true)
    String colours = "colours";

    @ConfigItem(keyName = "hpColor", name = "Hitpoints", section = colours, position = 0,
        description = "Colour and opacity of the hitpoints orb and bars, including the bars over everyone else. Native orbs keep the game's colours. The default follows your resource pack's orb. Right-click the name to reset it.")
    @Alpha
    default Color hpColor() { return MeterColours.HITPOINTS; }

    @ConfigItem(keyName = "prayerColor", name = "Prayer", section = colours, position = 1,
        description = "Colour and opacity of the prayer orb and bars. Native orbs keep the game's colours. The default follows your resource pack's orb. Right-click the name to reset it.")
    @Alpha
    default Color prayerColor() { return MeterColours.PRAYER; }

    @ConfigItem(keyName = "runColor", name = "Run energy", section = colours, position = 2,
        description = "Colour and opacity of the run energy orb and bars. Native orbs keep the game's colours. The default follows your resource pack's orb. Right-click the name to reset it.")
    @Alpha
    default Color runColor() { return MeterColours.RUN; }

    @ConfigItem(keyName = "specialColor", name = "Special attack", section = colours, position = 3,
        description = "Colour and opacity of the special attack orb and bars. Native orbs keep the game's colours. The default follows your resource pack's orb. Right-click the name to reset it.")
    @Alpha
    default Color specialColor() { return MeterColours.SPECIAL; }

    @ConfigItem(keyName = "characterStates", name = "State colours", section = colours, position = 4,
        description = "Change the hitpoints colour for poison, venom and disease, and run energy for stamina. Your colours get lighter while a prayer, run or special attack is on, and special attack gets darker while your weapon has none. Turn off to keep one colour for each orb and bar.")
    default boolean characterStates() { return true; }

    @ConfigItem(keyName = "characterFlickColor", name = "Prayer tick colour", section = colours, position = 5,
        description = "Colour and opacity of the line that Prayer bar tick, under Overhead bars, sweeps across the prayer bar.")
    @Alpha
    default Color characterFlickColor() { return Color.WHITE; }

    @ConfigSection(name = "Bar effects", description = "Make your bars glow or breathe when a value passes its threshold.",
        position = 7, closedByDefault = true)
    String glow = "glow";

    @ConfigItem(keyName = "panelEffect", name = "Side panel bars", section = glow, position = 0,
        description = "What a side panel bar does when its value passes the threshold below. Glow pulses the fill and a halo around the bar. Breathing slowly tints the whole bar and lets it fade again, with no halo.")
    default BarEffect panelEffect() { return BarEffect.GLOW; }

    @ConfigItem(keyName = "overheadEffect", name = "Overhead bars", section = glow, position = 1,
        description = "The same choice for the hitpoints and prayer bars above your character.")
    default BarEffect overheadEffect() { return BarEffect.OFF; }

    @ConfigItem(keyName = "hpGlowMode", name = "Hitpoints trigger", section = glow, position = 2,
        description = "Trigger above or below a percentage or a fixed value. Exactly equal does not trigger.")
    default GlowMode hpGlowMode() { return GlowMode.BELOW_PERCENT; }

    @ConfigItem(keyName = "hpGlowValue", name = "Hitpoints threshold", section = glow, position = 3,
        description = "Percentage of maximum or points, according to the trigger above.")
    @Range(min = 0, max = 255)
    default int hpGlowValue() { return 10; }

    @ConfigItem(keyName = "prayerGlowMode", name = "Prayer trigger", section = glow, position = 4,
        description = "Trigger above or below a percentage or a fixed value. Exactly equal does not trigger.")
    default GlowMode prayerGlowMode() { return GlowMode.BELOW_PERCENT; }

    @ConfigItem(keyName = "prayerGlowValue", name = "Prayer threshold", section = glow, position = 5,
        description = "Percentage of maximum or points, according to the trigger above.")
    @Range(min = 0, max = 255)
    default int prayerGlowValue() { return 10; }

    @ConfigItem(keyName = "runGlowMode", name = "Run energy trigger", section = glow, position = 6,
        description = "Side panel bars only. Trigger above or below a percentage or a fixed value. Exactly equal does not trigger.")
    default GlowMode runGlowMode() { return GlowMode.BELOW_PERCENT; }

    @ConfigItem(keyName = "runGlowValue", name = "Run energy threshold", section = glow, position = 7,
        description = "Percentage of maximum or points, according to the trigger above. This meter has a maximum of 100.")
    @Range(min = 0, max = 100)
    default int runGlowValue() { return 10; }

    @ConfigItem(keyName = "specialGlowMode", name = "Special attack trigger", section = glow, position = 8,
        description = "Side panel bars only. Trigger above or below a percentage or a fixed value. Exactly equal does not trigger.")
    default GlowMode specialGlowMode() { return GlowMode.BELOW_PERCENT; }

    @ConfigItem(keyName = "specialGlowValue", name = "Special attack threshold", section = glow, position = 9,
        description = "Percentage of maximum or points, according to the trigger above. This meter has a maximum of 100.")
    @Range(min = 0, max = 100)
    default int specialGlowValue() { return 10; }

    @ConfigItem(keyName = "glowCycleTicks", name = "Glow length", section = glow, position = 10,
        description = "Game ticks per full glow. Set to 1 to peak on every game tick, or increase for a slower glow.")
    @Range(min = 1, max = 10)
    @Units(Units.TICKS)
    default int glowCycleTicks() { return 1; }

    @ConfigItem(keyName = "breathTicks", name = "Breath length", section = glow, position = 11,
        description = "Game ticks per full breath.")
    @Range(min = 2, max = 10)
    @Units(Units.TICKS)
    default int breathTicks() { return 4; }

    @ConfigItem(keyName = "glowStrength", name = "Strength", section = glow, position = 12,
        description = "How strong either effect is. Zero turns both off.")
    @Range(min = 0, max = 100)
    @Units(Units.PERCENT)
    default int glowStrength() { return 35; }

    @ConfigItem(keyName = "glowRadius", name = "Halo width", section = glow, position = 13,
        description = "Glow only. Set to zero to pulse the fill without a halo.")
    @Range(min = 0, max = 12)
    @Units(Units.PIXELS)
    default int glowRadius() { return 4; }

    @ConfigSection(name = "Buffs & debuffs", description = "Show your buffs and debuffs in two panels beside your character or the side panel. Resizable layouts only.",
        position = 8, closedByDefault = true)
    String panels = "panels";

    @ConfigItem(keyName = "buffPanel", name = "Show buffs", section = panels, position = 0,
        description = "Track your own spells and heart, with their time left and cooldown.")
    default boolean buffPanel() { return false; }

    @ConfigItem(keyName = "debuffPanel", name = "Show debuffs", section = panels, position = 1,
        description = "Show what is harming or restricting you.")
    default boolean debuffPanel() { return false; }

    @ConfigItem(keyName = "panelVisibility", name = "Visibility", section = panels, position = 2,
        description = "Choose visibility for both panels. With panel hides them while the side panel is closed. In combat shows them only while you fight, and for the Combat ends after delay under General.")
    default PanelVisibility panelVisibility() { return PanelVisibility.ALWAYS; }

    @ConfigItem(keyName = "buffAnchor", name = "Buffs attach to", section = panels, position = 3,
        description = "Attach the buffs to the side panel or to your character. Both offer the same sides, distance and visibility.")
    default PanelAnchor buffAnchor() { return PanelAnchor.SIDE_PANEL; }

    @ConfigItem(keyName = "buffSide", name = "Buffs side", section = panels, position = 4,
        description = "Left and right are columns. Above and below are rows. A panel at the side panel moves past the orbs and tabs, and to the opposite side if it does not fit. In the default layout the side panel touches the right edge of the screen, so Right shows on its left.")
    default PanelSide buffSide() { return PanelSide.RIGHT; }

    @ConfigItem(keyName = "buffDistance", name = "Buffs distance", section = panels, position = 5,
        description = "Positive moves the buffs away from your character or the side panel. Negative moves them closer, and at the side panel they stop at its edge.")
    @Range(min = -400, max = 400)
    @Units(Units.PIXELS)
    default int buffDistance() { return 0; }

    @ConfigItem(keyName = "debuffAnchor", name = "Debuffs attach to", section = panels, position = 6,
        description = "Attach the debuffs to the side panel or to your character. Both offer the same sides, distance and visibility.")
    default PanelAnchor debuffAnchor() { return PanelAnchor.SIDE_PANEL; }

    @ConfigItem(keyName = "debuffSide", name = "Debuffs side", section = panels, position = 7,
        description = "Uses the same sides as the buffs. If both share a place, the debuffs sit outside the buffs.")
    default PanelSide debuffSide() { return PanelSide.RIGHT; }

    @ConfigItem(keyName = "debuffDistance", name = "Debuffs distance", section = panels, position = 8,
        description = "Positive moves the debuffs away from your character or the side panel. Negative moves them closer, and at the side panel they stop at its edge.")
    @Range(min = -400, max = 400)
    @Units(Units.PIXELS)
    default int debuffDistance() { return 0; }

    @ConfigItem(keyName = "panelSize", name = "Icon size", section = panels, position = 9,
        description = "The default is about the size of the game's own icons, which are 20 to 25 pixels. At 14, each row is about as tall as the bars above your character.")
    @Range(min = 10, max = 60)
    @Units(Units.PIXELS)
    default int panelSize() { return 20; }

    @ConfigItem(keyName = "panelIcons", name = "Icons", section = panels, position = 10,
        description = "Show the game's icon for each entry. A dark icon is on cooldown or has faded.")
    default boolean panelIcons() { return true; }

    @ConfigItem(keyName = "panelTimer", name = "Timers", section = panels, position = 11,
        description = "Count in seconds or game ticks. Green is time left, yellow is about to end, grey is a cooldown and red is a debuff. White on a debuff's icon is the damage or prayer drain to come. A question mark means the time is not known, such as after logging in.")
    default EffectTimer panelTimer() { return EffectTimer.SECONDS; }

    @ConfigItem(keyName = "panelBackground", name = "Background", section = panels, position = 12,
        description = "Draw the see-through black background and border behind both panels. Without it, only the icons and numbers show.")
    default boolean panelBackground() { return false; }

    @ConfigItem(keyName = "panelTransparency", name = "Background transparency", section = panels, position = 13,
        description = "How much of the game shows through the background while Background is on. 0% is solid black and 100% has no background.")
    @Range(min = 0, max = 100)
    @Units(Units.PERCENT)
    default int panelTransparency() { return 90; }

    @ConfigItem(keyName = "panelWarning", name = "Turn yellow at", section = panels, position = 14,
        description = "Turn a timer yellow this many seconds before its effect ends. Poison turns yellow before its last hit. Venom never does, because it does not wear off.")
    @Range(min = 0, max = 60)
    @Units(Units.SECONDS)
    default int panelWarning() { return 5; }

    @ConfigItem(keyName = "panelReady", name = "Keep when ready", section = panels, position = 15,
        description = "Keep a buff on screen this long after it ends or its cooldown finishes.")
    @Range(min = 0, max = 300)
    @Units(Units.SECONDS)
    default int panelReady() { return 10; }

    @ConfigItem(keyName = "panelPreview", name = "Preview", section = panels, position = 16,
        description = "Play a loop of example buffs and debuffs, marked Preview, that appear, count down and change with each hit. It ignores Show buffs, Show debuffs and In combat, and replaces your real effects until you turn this off. It also turns off when you restart RuneLite.")
    default boolean panelPreview() { return false; }

    @ConfigSection(name = "Tracked effects", description = "Choose what the buffs panel includes, then the debuffs panel.",
        position = 9, closedByDefault = true)
    String tracked = "tracked";

    @ConfigItem(keyName = "buffThrall", name = "Thrall", section = tracked, position = 0,
        description = "Show the time left, worked out from your Magic level, then the cooldown.")
    default boolean buffThrall() { return true; }

    @ConfigItem(keyName = "buffVengeance", name = "Vengeance", section = tracked, position = 1,
        description = "Show a red skull while active, and a white skull once it is spent, until you can cast it again.")
    default boolean buffVengeance() { return true; }

    @ConfigItem(keyName = "buffDeathCharge", name = "Death Charge", section = tracked, position = 2,
        description = "Show the time left, then the cooldown once it is used or runs out.")
    default boolean buffDeathCharge() { return true; }

    @ConfigItem(keyName = "buffMark", name = "Mark of Darkness", section = tracked, position = 3,
        description = "Show the time left, worked out from your Magic level. The icon darkens when it fades.")
    default boolean buffMark() { return true; }

    @ConfigItem(keyName = "buffCorruption", name = "Corruption cooldown", section = tracked, position = 4,
        description = "Show the cooldown of your own Corruption spell.")
    default boolean buffCorruption() { return true; }

    @ConfigItem(keyName = "buffWard", name = "Ward of Arceuus", section = tracked, position = 5,
        description = "Show the time left, worked out from your Magic level, then the cooldown.")
    default boolean buffWard() { return true; }

    @ConfigItem(keyName = "buffHeart", name = "Heart cooldown", section = tracked, position = 6,
        description = "Show the cooldown that the Imbued and Saturated hearts share.")
    default boolean buffHeart() { return true; }

    @ConfigItem(keyName = "effectImmunity", name = "Freeze and teleblock immunity", section = tracked, position = 7,
        description = "Show the short time after a freeze or teleblock runs out when another cannot land.")
    default boolean effectImmunity() { return true; }

    @ConfigItem(keyName = "effectFreeze", name = "Freezes and binds", section = tracked, position = 8,
        description = "Show when you are frozen or bound and the time until you can move.")
    default boolean effectFreeze() { return true; }

    @ConfigItem(keyName = "effectTeleblock", name = "Teleblock", section = tracked, position = 9,
        description = "Show how long you cannot teleport.")
    default boolean effectTeleblock() { return true; }

    @ConfigItem(keyName = "effectCorruption", name = "Corruption on you", section = tracked, position = 10,
        description = "Show how long an opponent's Corruption keeps draining your prayer.")
    default boolean effectCorruption() { return true; }

    @ConfigItem(keyName = "effectPoison", name = "Poison, venom and disease", section = tracked, position = 11,
        description = "Poison and venom count down to the next hit. Disease has no timer.")
    default boolean effectPoison() { return true; }

    @ConfigItem(keyName = "effectBurn", name = "Burn", section = tracked, position = 12,
        description = "Show the burn damage left, instead of a time.")
    default boolean effectBurn() { return true; }

    @ConfigSection(name = "Chat", description = "Choose when the chat box shows, then what fades in while it is hidden.",
        position = 10, closedByDefault = true)
    String chat = "chat";

    @ConfigItem(keyName = "chatMode", name = "Chat box", section = chat, position = 0,
        description = "With panel follows the in-game side panel in Resizable Modern. In combat shows it only while you fight.")
    default Visibility chatMode() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "showTypingInput", name = "Show typing input", section = chat, position = 1,
        description = "Show your unsent chat and a blinking prompt while chat is hidden. Works with or without fading messages. The text takes the colour of the channel it will be sent to.")
    default boolean showTypingInput() { return true; }

    @ConfigItem(keyName = "fadeChat", name = "Show fading messages", section = chat, position = 2,
        description = "Display incoming messages with a timed fade.")
    default boolean fadeChat() { return true; }

    @ConfigItem(keyName = "onlyHidden", name = "Only with chat hidden", section = chat, position = 3,
        description = "Avoid a duplicate feed while the normal chat is visible.")
    default boolean onlyHidden() { return true; }

    @ConfigItem(keyName = "game", name = "Game messages", section = chat, position = 4,
        description = "Include game notifications, examine text and messages from other plugins.")
    default boolean game() { return true; }

    @ConfigItem(keyName = "publicChat", name = "Public chat", section = chat, position = 5,
        description = "Include nearby players. Incoming events can include messages filtered by other plugins.")
    default boolean publicChat() { return true; }

    @ConfigItem(keyName = "privateChat", name = "Private chat", section = chat, position = 6,
        description = "Include private messages and friend login notices. Be careful when streaming.")
    default boolean privateChat() { return true; }

    @ConfigItem(keyName = "friends", name = "Friends & clan chat", section = chat, position = 7,
        description = "Include friends chat, clan and group channels.")
    default boolean friends() { return true; }

    @ConfigItem(keyName = "requests", name = "Trades & requests", section = chat, position = 8,
        description = "Include trade and duel requests, clan challenges and group invitations.")
    default boolean requests() { return true; }

    @ConfigItem(keyName = "duration", name = "Visible for", section = chat, position = 9,
        description = "Full opacity before fading.")
    @Range(min = 1, max = 120)
    @Units(Units.SECONDS)
    default int duration() { return 20; }

    @ConfigItem(keyName = "fadeTime", name = "Fade for", section = chat, position = 10,
        description = "Time from full opacity to transparent.")
    @Range(min = 1, max = 30)
    @Units(Units.SECONDS)
    default int fadeTime() { return 5; }

    @ConfigItem(keyName = "lines", name = "Maximum lines", section = chat, position = 11,
        description = "Includes wrapped lines.")
    @Range(min = 1, max = 20)
    default int lines() { return 10; }

    @ConfigItem(keyName = "feedWidth", name = "Width", section = chat, position = 12,
        description = "Long messages wrap to fit.")
    @Range(min = 140, max = 950)
    @Units(Units.PIXELS)
    default int feedWidth() { return 450; }

    @ConfigItem(keyName = "feedX", name = "Left inset", section = chat, position = 13,
        description = "Offset from the left edge.")
    @Range(min = 0, max = 2400)
    @Units(Units.PIXELS)
    default int feedX() { return 14; }

    @ConfigItem(keyName = "feedY", name = "Bottom inset", section = chat, position = 14,
        description = "Offset from the bottom edge.")
    @Range(min = 0, max = 1600)
    @Units(Units.PIXELS)
    default int feedY() { return 35; }

    @ConfigSection(name = "Chat colours", description = "Colour each kind of message and the backdrop of the fading messages.",
        position = 11, closedByDefault = true)
    String chatColours = "chatColours";

    @ConfigItem(keyName = "gameColours", name = "Keep in-game colours", section = chatColours, position = 0,
        description = "Keep colours the game puts inside a message, such as highlighted drops. The colours below apply to the rest.")
    default boolean gameColours() { return true; }

    @ConfigItem(keyName = "feedColor", name = "Public chat", section = chatColours, position = 1,
        description = "Colour and opacity for public chat.")
    @Alpha
    default Color feedColor() { return Color.WHITE; }

    @ConfigItem(keyName = "nameColor", name = "Player names", section = chatColours, position = 2,
        description = "Colour and opacity for the player name in front of a message.")
    @Alpha
    default Color nameColor() { return Color.WHITE; }

    @ConfigItem(keyName = "privateColor", name = "Private chat", section = chatColours, position = 3,
        description = "Colour and opacity for private messages.")
    @Alpha
    default Color privateColor() { return new Color(100, 255, 200); }

    @ConfigItem(keyName = "notificationColor", name = "Friend notices", section = chatColours, position = 4,
        description = "Colour and opacity for friend login notices and changes to your friend and ignore lists.")
    @Alpha
    default Color notificationColor() { return new Color(255, 255, 100); }

    @ConfigItem(keyName = "friendsColor", name = "Friends chat", section = chatColours, position = 5,
        description = "Colour and opacity for friends chat channels.")
    @Alpha
    default Color friendsColor() { return new Color(255, 160, 100); }

    @ConfigItem(keyName = "clanColor", name = "Clan chat", section = chatColours, position = 6,
        description = "Colour and opacity for your clan channel.")
    @Alpha
    default Color clanColor() { return new Color(255, 130, 130); }

    @ConfigItem(keyName = "guestColor", name = "Guest clan chat", section = chatColours, position = 7,
        description = "Colour and opacity for guest clan channels.")
    @Alpha
    default Color guestColor() { return new Color(0, 211, 0); }

    @ConfigItem(keyName = "groupColor", name = "Group Ironman chat", section = chatColours, position = 8,
        description = "Colour and opacity for your Group Ironman channel.")
    @Alpha
    default Color groupColor() { return new Color(127, 0, 0); }

    @ConfigItem(keyName = "gameColor", name = "Game messages", section = chatColours, position = 9,
        description = "Colour and opacity for game messages without a colour of their own.")
    @Alpha
    default Color gameColor() { return new Color(100, 200, 255); }

    @ConfigItem(keyName = "broadcastColor", name = "Broadcasts", section = chatColours, position = 10,
        description = "Colour and opacity for game broadcasts.")
    @Alpha
    default Color broadcastColor() { return new Color(255, 215, 0); }

    @ConfigItem(keyName = "examineColor", name = "Examine text", section = chatColours, position = 11,
        description = "Colour and opacity for examine text.")
    @Alpha
    default Color examineColor() { return new Color(150, 255, 150); }

    @ConfigItem(keyName = "requestColor", name = "Trades & requests", section = chatColours, position = 12,
        description = "Colour and opacity for trade, duel and group requests.")
    @Alpha
    default Color requestColor() { return new Color(220, 150, 255); }

    @ConfigItem(keyName = "backColor", name = "Backdrop", section = chatColours, position = 13,
        description = "Background colour and opacity per line.")
    @Alpha
    default Color backColor() { return new Color(0, 0, 0, 135); }
}
