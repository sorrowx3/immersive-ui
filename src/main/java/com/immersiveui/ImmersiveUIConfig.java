package com.immersiveui;

import java.awt.Color;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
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

    enum Visibility
    {
        NATIVE, HIDDEN, WITH_PANEL, IN_COMBAT;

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
    enum TabLayout { NATIVE, VERTICAL_LEFT, VERTICAL_RIGHT, FREE_MOVEMENT }

    enum TabPreset
    {
        NATIVE("Native"),
        HIDE_ALL("Hide all tabs"),
        HIDE_COMBAT("Hide combat to spellbook"),
        HIDE_SOCIAL("Hide clan to music");

        private final String label;

        TabPreset(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    enum MouseText { NATIVE, HIDE_LISTED, HIDE_ALL }
    enum Anchor { NATIVE, FREE_MOVEMENT, SIDE_PANEL }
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

    enum PanelVisibility
    {
        ALWAYS, WITH_PANEL, IN_COMBAT;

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

    enum Layout { NATIVE, ROW, COLUMN, TWO_ROWS }

    @ConfigSection(name = "Shortcuts", description = "Change a binding or clear it to disable the shortcut. Visibility toggles reset on logout.",
        position = 0, closedByDefault = false)
    String controls = "controls";

    @ConfigItem(keyName = "toggleMinimap", name = "Toggle minimap", section = controls, position = 0,
        description = "Hide or show the minimap without changing saved visibility. Clear the binding to disable it.")
    default Keybind toggleMinimap() { return new Keybind(KeyEvent.VK_M, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK); }

    @ConfigItem(keyName = "includeCompass", name = "Include compass", section = controls, position = 1,
        description = "Hide the compass when the shortcut hides the map. Showing the map restores the normal compass setting.")
    default boolean includeCompass() { return true; }

    @ConfigItem(keyName = "includeMinimapButtons", name = "Include minimap buttons", section = controls, position = 2,
        description = "Also hide the XP button, world map, store, activity adviser, Wiki banner and Modern logout X with the minimap shortcut. Showing the map restores their individual settings.")
    default boolean includeMinimapButtons() { return false; }

    @ConfigItem(keyName = "includeOrbs", name = "Include orbs", section = controls, position = 3,
        description = "Also hide the status orbs with the minimap shortcut. Showing the map restores their own visibility.")
    default boolean includeOrbs() { return false; }

    @ConfigItem(keyName = "toggleChat", name = "Toggle chat", section = controls, position = 4,
        description = "Show or hide the chat box. Input prompts take priority.")
    default Keybind toggleChat() { return new Keybind(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK); }

    @ConfigItem(keyName = "toggleHud", name = "Toggle HUD", section = controls, position = 5,
        description = "Hide HUD controls while keeping the side panel, its tabs and status bars available. Press again to restore.")
    default Keybind toggleHud() { return new Keybind(KeyEvent.VK_H, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK); }

    @ConfigItem(keyName = "pauseKey", name = "Toggle native layout", section = controls, position = 6,
        description = "Suspend every Immersive UI feature except this shortcut. Press again to resume.")
    default Keybind pauseKey() { return new Keybind(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK); }

    @ConfigSection(name = "General", description = "Set how long combat controls stay, filter the mouseover text and choose which indicators show.",
        position = 1, closedByDefault = true)
    String oled = "oled";

    @ConfigItem(keyName = "combatLinger", name = "Combat ends after", section = oled, position = 0,
        description = "Game ticks to keep In combat controls and Show in combat tabs visible once you stop fighting. Status bars have their own delay.")
    @Range(min = 0, max = 100)
    @Units(Units.TICKS)
    default int combatLinger() { return 5; }

    @ConfigItem(keyName = "mouseText", name = "Mouseover text", section = oled, position = 1,
        description = "Filter the native top-left action label. Hide listed hides the actions below. Right-click options stay available.")
    default MouseText mouseText() { return MouseText.NATIVE; }

    @ConfigItem(keyName = "actions", name = "Actions to hide", section = oled, position = 2,
        description = "Comma-separated action names or full actions with targets. Case insensitive.")
    default String actions() { return "Walk here"; }

    @ConfigItem(keyName = "xpTracker", name = "XP drops display", section = oled, position = 3,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility xpTracker() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "grave", name = "Grave indicator", section = oled, position = 4,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility grave() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "multi", name = "Multicombat icon", section = oled, position = 5,
        description = "Hiding this removes the area warning. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility multi() { return Visibility.NATIVE; }

    @ConfigSection(name = "Minimap & buttons", description = "Choose the visibility and frame of the minimap, then the controls around it.",
        position = 2, closedByDefault = true)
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

    @ConfigSection(name = "Status orbs", description = "Choose a style and visibility, then arrange the orbs in resizable layouts.",
        position = 3, closedByDefault = true)
    String orbs = "orbs";

    @ConfigItem(keyName = "orbStyle", name = "Orb style", section = orbs, position = 0,
        description = "Stone strip frames the four values like the inventory, with a meter in each cell. Black cells fill with colour. Both keep the game's buttons. Resizable layouts only.")
    default OrbStyle orbStyle() { return OrbStyle.NATIVE; }

    @ConfigItem(keyName = "hp", name = "Hitpoints", section = orbs, position = 1,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility hp() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "prayer", name = "Prayer", section = orbs, position = 2,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility prayer() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "runOrb", name = "Run energy", section = orbs, position = 3,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility runOrb() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "spec", name = "Special attack", section = orbs, position = 4,
        description = "Choose visibility. With panel hides it when the Modern side panel closes. In combat shows it only while you fight.")
    default Visibility spec() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "anchor", name = "Anchor", section = orbs, position = 5,
        description = "Native follows the minimap. Free Movement lets you Alt-drag or snap the group. Side Panel follows the inventory, with a column beside it and other arrangements above. Alt-right-click resets placement.")
    default Anchor anchor() { return Anchor.NATIVE; }

    @ConfigItem(keyName = "layout", name = "Arrangement", section = orbs, position = 6,
        description = "Choose the curved game layout, a row, a column or two rows. Anchor controls where the group sits. Stone strip and Black cells show Native as a row.")
    default Layout layout() { return Layout.NATIVE; }

    @ConfigItem(keyName = "order", name = "Orb order", section = orbs, position = 7,
        description = "List hp, prayer, run, spec in your chosen order. Missing entries are appended.")
    default String order() { return "hp, prayer, run, spec"; }

    @ConfigItem(keyName = "gap", name = "Gap (px)", section = orbs, position = 8,
        description = "Extra space between neighbouring Native orbs. Has no effect on Stone strip or Black cells.")
    @Range(min = 0, max = 60)
    default int gap() { return 3; }

    @ConfigItem(keyName = "orbBrightness", name = "Fill brightness (%)", section = orbs, position = 9,
        description = "Brightness of the Stone strip meters and Black cells. 100% uses the original colours. Icons, numbers and status bars are unaffected.")
    @Range(min = 20, max = 100)
    default int orbBrightness() { return 100; }

    @ConfigItem(keyName = "orbTransparency", name = "Background transparency (%)", section = orbs, position = 10,
        description = "How much of the game shows through the black background of Black cells. 0% is solid black and 100% has no background. Fills, icons and numbers are unaffected. Has no effect on Native or Stone strip.")
    @Range(min = 0, max = 100)
    default int orbTransparency() { return 60; }

    @ConfigSection(name = "Menu tabs", description = "Choose placement, automatic visibility and individual tab settings.",
        position = 4, closedByDefault = true)
    String tabs = "tabs";

    @ConfigItem(keyName = "tabPreset", name = "Preset", section = tabs, position = 0,
        description = "Native uses the individual settings below. A preset also hides the selected group. Clan to music includes the logout tab in Resizable Classic.")
    default TabPreset tabPreset() { return TabPreset.NATIVE; }

    @ConfigItem(keyName = "tabLayout", name = "Arrangement", section = tabs, position = 1,
        description = "Native keeps the game rows. Vertical left and Vertical right stack the tabs. Free movement lets you Alt-drag the two vertical groups separately. Alt-right-click resets one group. Classic keeps native rows unless the inventory already blocks clicks independently.")
    default TabLayout tabLayout() { return TabLayout.NATIVE; }

    @ConfigItem(keyName = "closeTabGaps", name = "Close gaps", section = tabs, position = 2,
        description = "Slide remaining buttons together in rows or columns. Turn off to keep the original slots.")
    default boolean closeTabGaps() { return true; }

    @ConfigItem(keyName = "hideTabsIdle", name = "Hide when idle", section = tabs, position = 3,
        description = "Hide the tabs after the delay below. Mouse or keyboard activity brings them back.")
    default boolean hideTabsIdle() { return false; }

    @ConfigItem(keyName = "idleDelay", name = "Idle after (s)", section = tabs, position = 4,
        description = "Seconds without mouse or keyboard activity before Hide when idle takes effect.")
    @Range(min = 5, max = 900)
    default int idleDelay() { return 300; }

    @ConfigItem(keyName = "showTabsCombat", name = "Show in combat", section = tabs, position = 5,
        description = "Temporarily ignore idle hiding and the group preset during combat. Individual button settings still apply.")
    default boolean showTabsCombat() { return false; }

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
        position = 5, closedByDefault = true)
    String bars = "bars";

    @ConfigItem(keyName = "barsEnabled", name = "Show status bars", section = bars, position = 0,
        description = "Show bars on the visible side panel in Resizable Classic and Resizable Modern.")
    default boolean barsEnabled() { return false; }

    @ConfigItem(keyName = "hpEdge", name = "Hitpoints position", section = bars, position = 1,
        description = "Choose an edge or Off. Meters on the same edge stack towards the centre.")
    default Edge hpEdge() { return Edge.LEFT; }

    @ConfigItem(keyName = "prayerEdge", name = "Prayer position", section = bars, position = 2,
        description = "Choose an edge or Off. Meters on the same edge stack towards the centre.")
    default Edge prayerEdge() { return Edge.RIGHT; }

    @ConfigItem(keyName = "runEdge", name = "Run energy position", section = bars, position = 3,
        description = "Choose an edge or Off. Meters on the same edge stack towards the centre.")
    default Edge runEdge() { return Edge.OFF; }

    @ConfigItem(keyName = "specialEdge", name = "Special attack position", section = bars, position = 4,
        description = "Choose an edge or Off. Meters on the same edge stack towards the centre.")
    default Edge specialEdge() { return Edge.OFF; }

    @ConfigItem(keyName = "values", name = "Show values", section = bars, position = 5,
        description = "Show points at the top of vertical bars and in the centre of horizontal bars.")
    default boolean values() { return false; }

    @ConfigItem(keyName = "barWidth", name = "Thickness (px)", section = bars, position = 6,
        description = "Sets bar thickness in Modern and for horizontal bars in Classic. Vertical Classic bars share the width of each side pillar when available.")
    @Range(min = 3, max = 30)
    default int barWidth() { return 8; }

    @ConfigItem(keyName = "inset", name = "Inset (px)", section = bars, position = 7,
        description = "Zero follows the panel border. Positive moves inward and negative moves outward.")
    @Range(min = -40, max = 40)
    default int inset() { return 0; }

    @ConfigItem(keyName = "hideFull", name = "Hide full bars", section = bars, position = 8,
        description = "Hide meters at or above maximum.")
    default boolean hideFull() { return false; }

    @ConfigItem(keyName = "hideAfterCombatDelay", name = "Hide after combat delay", section = bars, position = 9,
        description = "Game ticks to keep visible bars after combat. Zero keeps them visible while the panel is open.")
    @Range(min = 0, max = 1000)
    @Units(Units.TICKS)
    default int hideAfterCombatDelay() { return 0; }

    @ConfigItem(keyName = "hpColor", name = "Hitpoints colour", section = bars, position = 10,
        description = "Fill colour and opacity for hitpoints.")
    @Alpha
    default Color hpColor() { return new Color(143, 6, 2); }

    @ConfigItem(keyName = "prayerColor", name = "Prayer colour", section = bars, position = 11,
        description = "Fill colour and opacity for prayer.")
    @Alpha
    default Color prayerColor() { return new Color(58, 42, 86); }

    @ConfigItem(keyName = "runColor", name = "Run energy colour", section = bars, position = 12,
        description = "Fill colour and opacity for run energy.")
    @Alpha
    default Color runColor() { return new Color(164, 133, 0); }

    @ConfigItem(keyName = "specialColor", name = "Special attack colour", section = bars, position = 13,
        description = "Fill colour and opacity for special attack.")
    @Alpha
    default Color specialColor() { return new Color(48, 122, 143); }

    @ConfigSection(name = "Bar glow", description = "Pulse your status bars when a value passes its threshold.",
        position = 6, closedByDefault = true)
    String glow = "glow";

    @ConfigItem(keyName = "glowEnabled", name = "Enable bar glow", section = glow, position = 0,
        description = "Pulse the side panel bars when a threshold is reached. Each meter can also be turned off separately. The bars above your character have their own switch.")
    default boolean glowEnabled() { return true; }

    @ConfigItem(keyName = "glowCycleTicks", name = "Breathing cycle", section = glow, position = 1,
        description = "Game ticks per full pulse. Set to 1 to peak on every game tick, or increase for a slower glow.")
    @Range(min = 1, max = 10)
    @Units(Units.TICKS)
    default int glowCycleTicks() { return 1; }

    @ConfigItem(keyName = "glowStrength", name = "Glow intensity (%)", section = glow, position = 2,
        description = "Controls how much the fill fades and how bright the halo gets.")
    @Range(min = 0, max = 100)
    default int glowStrength() { return 35; }

    @ConfigItem(keyName = "glowRadius", name = "Halo width (px)", section = glow, position = 3,
        description = "Glow around each bar. Set to zero to pulse only the fill.")
    @Range(min = 0, max = 12)
    default int glowRadius() { return 4; }

    @ConfigItem(keyName = "hpGlowMode", name = "Hitpoints glow mode", section = glow, position = 4,
        description = "Trigger above or below a percentage or a fixed value. Exactly equal does not trigger.")
    default GlowMode hpGlowMode() { return GlowMode.BELOW_PERCENT; }

    @ConfigItem(keyName = "hpGlowValue", name = "Hitpoints threshold", section = glow, position = 5,
        description = "Percentage of maximum or points, according to the mode above.")
    @Range(min = 0, max = 255)
    default int hpGlowValue() { return 10; }

    @ConfigItem(keyName = "prayerGlowMode", name = "Prayer glow mode", section = glow, position = 6,
        description = "Trigger above or below a percentage or a fixed value. Exactly equal does not trigger.")
    default GlowMode prayerGlowMode() { return GlowMode.BELOW_PERCENT; }

    @ConfigItem(keyName = "prayerGlowValue", name = "Prayer threshold", section = glow, position = 7,
        description = "Percentage of maximum or points, according to the mode above.")
    @Range(min = 0, max = 255)
    default int prayerGlowValue() { return 10; }

    @ConfigItem(keyName = "runGlowMode", name = "Run energy glow mode", section = glow, position = 8,
        description = "Trigger above or below a percentage or a fixed value. Exactly equal does not trigger.")
    default GlowMode runGlowMode() { return GlowMode.BELOW_PERCENT; }

    @ConfigItem(keyName = "runGlowValue", name = "Run energy threshold", section = glow, position = 9,
        description = "Percentage of maximum or points, according to the mode above. This meter has a maximum of 100.")
    @Range(min = 0, max = 100)
    default int runGlowValue() { return 10; }

    @ConfigItem(keyName = "specialGlowMode", name = "Special attack glow mode", section = glow, position = 10,
        description = "Trigger above or below a percentage or a fixed value. Exactly equal does not trigger.")
    default GlowMode specialGlowMode() { return GlowMode.BELOW_PERCENT; }

    @ConfigItem(keyName = "specialGlowValue", name = "Special attack threshold", section = glow, position = 11,
        description = "Percentage of maximum or points, according to the mode above. This meter has a maximum of 100.")
    @Range(min = 0, max = 100)
    default int specialGlowValue() { return 10; }

    @ConfigSection(name = "Above character", description = "Show your status bars above your own character. Resizable layouts only.",
        position = 7, closedByDefault = true)
    String character = "character";

    @ConfigItem(keyName = "characterBars", name = "Show bars", section = character, position = 0,
        description = "Stack cells above your character, and replace the native hitpoints bars. The cells fill with colour and turn their number orange at 25% or lower.")
    default boolean characterBars() { return false; }

    @ConfigItem(keyName = "characterHp", name = "Hitpoints", section = character, position = 1,
        description = "Include hitpoints. If you turn it off, yours appears on its own when the game shows it.")
    default boolean characterHp() { return true; }

    @ConfigItem(keyName = "characterPrayer", name = "Prayer", section = character, position = 2,
        description = "Include prayer.")
    default boolean characterPrayer() { return true; }

    @ConfigItem(keyName = "characterRun", name = "Run energy", section = character, position = 3,
        description = "Include run energy.")
    default boolean characterRun() { return false; }

    @ConfigItem(keyName = "characterSpecial", name = "Special attack", section = character, position = 4,
        description = "Include special attack.")
    default boolean characterSpecial() { return false; }

    @ConfigItem(keyName = "characterCombat", name = "Only in combat", section = character, position = 5,
        description = "Show the bars only while you fight, and for the Combat ends after delay under General.")
    default boolean characterCombat() { return false; }

    @ConfigItem(keyName = "characterText", name = "Show numbers", section = character, position = 6,
        description = "Show the current value on each bar.")
    default boolean characterText() { return true; }

    @ConfigItem(keyName = "characterStates", name = "State colours", section = character, position = 7,
        description = "Change colour for poison, venom and disease, active prayers, running, stamina and special attack. Turn off to keep one colour for each bar.")
    default boolean characterStates() { return true; }

    @ConfigItem(keyName = "characterHpColor", name = "Hitpoints colour", section = character, position = 8,
        description = "Colour and opacity of your hitpoints bar, and of the other hitpoints bars. Until you pick one it matches the hitpoints orb. Right-click the name to reset it.")
    @Alpha
    default Color characterHpColor() { return null; }

    @ConfigItem(keyName = "characterPrayerColor", name = "Prayer colour", section = character, position = 9,
        description = "Colour and opacity of your prayer bar. Until you pick one it matches the prayer orb. Right-click the name to reset it.")
    @Alpha
    default Color characterPrayerColor() { return null; }

    @ConfigItem(keyName = "characterRunColor", name = "Run energy colour", section = character, position = 10,
        description = "Colour and opacity of your run energy bar. Until you pick one it matches the run energy orb. Right-click the name to reset it.")
    @Alpha
    default Color characterRunColor() { return null; }

    @ConfigItem(keyName = "characterSpecialColor", name = "Special attack colour", section = character, position = 11,
        description = "Colour and opacity of your special attack bar. Until you pick one it matches the special attack orb. Right-click the name to reset it.")
    @Alpha
    default Color characterSpecialColor() { return null; }

    @ConfigItem(keyName = "characterTransparency", name = "Background transparency (%)", section = character, position = 12,
        description = "How much of the game shows through the black background of your bars and the other hitpoints bars. 0% is solid black and 100% has no background. Fills and numbers are unaffected.")
    @Range(min = 0, max = 100)
    default int characterTransparency() { return 60; }

    @ConfigItem(keyName = "characterGlow", name = "Glow", section = character, position = 13,
        description = "Pulse your hitpoints and prayer bars at the thresholds under Bar glow, which also sets the timing and strength.")
    default boolean characterGlow() { return false; }

    @ConfigItem(keyName = "characterFlick", name = "Prayer bar tick", section = character, position = 14,
        description = "Sweep a line across your prayer bar once per game tick, to time prayer flicks. It never shows which prayer to use.")
    default PrayerFlick characterFlick() { return PrayerFlick.OFF; }

    @ConfigItem(keyName = "characterFlickColor", name = "Tick colour", section = character, position = 15,
        description = "Colour and opacity of the Prayer bar tick line.")
    @Alpha
    default Color characterFlickColor() { return Color.WHITE; }

    @ConfigItem(keyName = "characterWidth", name = "Width (px)", section = character, position = 16,
        description = "Width of your bars.")
    @Range(min = 32, max = 200)
    default int characterWidth() { return 54; }

    @ConfigItem(keyName = "characterBarHeight", name = "Height (px)", section = character, position = 17,
        description = "Height of each of your bars. Numbers need at least 10, and get larger from 18.")
    @Range(min = 8, max = 40)
    default int characterBarHeight() { return 12; }

    @ConfigItem(keyName = "characterGap", name = "Gap (px)", section = character, position = 18,
        description = "Space between the stacked bars. At zero they share a border.")
    @Range(min = 0, max = 20)
    default int characterGap() { return 0; }

    @ConfigItem(keyName = "characterFixed", name = "Fixed position", section = character, position = 19,
        description = "Keep the bars at one height above your tile. Turn off to follow the height of your character's model, including weapons and animations.")
    default boolean characterFixed() { return true; }

    @ConfigItem(keyName = "characterHeight", name = "Raise (px)", section = character, position = 20,
        description = "Positive moves the bars up and negative moves them down.")
    @Range(min = -200, max = 200)
    default int characterHeight() { return 0; }

    @ConfigSection(name = "Other hitpoints bars", description = "Match the bars over monsters and other players to yours. Needs Show bars under Above character.",
        position = 8, closedByDefault = true)
    String others = "others";

    @ConfigItem(keyName = "replaceBars", name = "Replace native bars", section = others, position = 0,
        description = "Replace the game's hitpoints bars over you, other players and monsters with this style while Show bars is on under Above character. Turn off to keep the native bars over everyone else.")
    default boolean replaceBars() { return true; }

    @ConfigItem(keyName = "replaceText", name = "Numbers", section = others, position = 1,
        description = "Hitpoints are estimates for most larger monsters, because the game only sends how full a bar is. They are exact for small monsters and for a boss with the game's own boss bar. Monsters without a known maximum show a percentage, and so do other players if Numbers on players is on.")
    default HitpointsText replaceText() { return HitpointsText.HITPOINTS; }

    @ConfigItem(keyName = "playerText", name = "Numbers on players", section = others, position = 2,
        description = "Show how full their bar is as a percentage over other players. Without it, their bars have no number.")
    default boolean playerText() { return false; }

    @ConfigSection(name = "Buffs & debuffs", description = "Show your buffs and debuffs in two panels beside your character or the side panel. Resizable layouts only.",
        position = 9, closedByDefault = true)
    String panels = "panels";

    @ConfigItem(keyName = "buffPanel", name = "Show buffs", section = panels, position = 0,
        description = "Track your own spells and heart, with their time left and cooldown.")
    default boolean buffPanel() { return false; }

    @ConfigItem(keyName = "debuffPanel", name = "Show debuffs", section = panels, position = 1,
        description = "Show what is harming or restricting you.")
    default boolean debuffPanel() { return false; }

    @ConfigItem(keyName = "panelVisibility", name = "Visibility", section = panels, position = 2,
        description = "Choose visibility for both panels. With panel hides them while the side panel is closed. In combat shows them only while you fight, and for the Combat ends after delay under General.")
    default PanelVisibility panelVisibility() { return PanelVisibility.WITH_PANEL; }

    @ConfigItem(keyName = "buffAnchor", name = "Buffs attach to", section = panels, position = 3,
        description = "Attach the buffs to the side panel or to your character. Both offer the same sides, distance and visibility.")
    default PanelAnchor buffAnchor() { return PanelAnchor.SIDE_PANEL; }

    @ConfigItem(keyName = "buffSide", name = "Buffs side", section = panels, position = 4,
        description = "Left and right are columns. Above and below are rows. A panel at the side panel moves past the orbs and tabs, and to the opposite side if it does not fit. In the default layout the side panel touches the right edge of the screen, so Right shows on its left.")
    default PanelSide buffSide() { return PanelSide.RIGHT; }

    @ConfigItem(keyName = "buffDistance", name = "Buffs distance (px)", section = panels, position = 5,
        description = "Positive moves the buffs away from your character or the side panel. Negative moves them closer, up to the edge of the side panel.")
    @Range(min = -400, max = 400)
    default int buffDistance() { return 0; }

    @ConfigItem(keyName = "debuffAnchor", name = "Debuffs attach to", section = panels, position = 6,
        description = "Attach the debuffs to the side panel or to your character. Both offer the same sides, distance and visibility.")
    default PanelAnchor debuffAnchor() { return PanelAnchor.SIDE_PANEL; }

    @ConfigItem(keyName = "debuffSide", name = "Debuffs side", section = panels, position = 7,
        description = "Uses the same sides as the buffs. If both share a place, the debuffs sit outside the buffs.")
    default PanelSide debuffSide() { return PanelSide.RIGHT; }

    @ConfigItem(keyName = "debuffDistance", name = "Debuffs distance (px)", section = panels, position = 8,
        description = "Positive moves the debuffs away from your character or the side panel. Negative moves them closer, up to the edge of the side panel.")
    @Range(min = -400, max = 400)
    default int debuffDistance() { return 0; }

    @ConfigItem(keyName = "panelIcons", name = "Icons", section = panels, position = 9,
        description = "Show the game's icon for each entry. A dark icon is on cooldown or has faded.")
    default boolean panelIcons() { return true; }

    @ConfigItem(keyName = "panelTimer", name = "Timers", section = panels, position = 10,
        description = "Count in seconds or game ticks. Green is time left, yellow is about to end, grey is a cooldown and red is a debuff. White on a debuff's icon is the damage or prayer drain to come. A question mark means the time is not known, such as after logging in.")
    default EffectTimer panelTimer() { return EffectTimer.SECONDS; }

    @ConfigItem(keyName = "panelSize", name = "Icon size (px)", section = panels, position = 11,
        description = "The default makes each row about as tall as the bars above your character. The game's own icons are about 20 to 25 pixels.")
    @Range(min = 10, max = 60)
    default int panelSize() { return 14; }

    @ConfigItem(keyName = "panelBackground", name = "Background", section = panels, position = 12,
        description = "Draw the see-through black background and border behind both panels. Without it, only the icons and numbers show.")
    default boolean panelBackground() { return false; }

    @ConfigItem(keyName = "panelWarning", name = "Warning (s)", section = panels, position = 13,
        description = "Turn a timer yellow this many seconds before it ends.")
    @Range(min = 0, max = 60)
    default int panelWarning() { return 5; }

    @ConfigItem(keyName = "panelReady", name = "Keep when ready (s)", section = panels, position = 14,
        description = "Keep a buff on screen this long after it ends or its cooldown finishes.")
    @Range(min = 0, max = 300)
    default int panelReady() { return 10; }

    @ConfigItem(keyName = "panelPreview", name = "Preview (debug)", section = panels, position = 15,
        description = "Play a loop of example buffs and debuffs, marked Preview, that appear, count down and change with each hit. It ignores Show buffs, Show debuffs and In combat, and replaces your real effects until you turn this off.")
    default boolean panelPreview() { return false; }

    @ConfigSection(name = "Tracked buffs", description = "Choose what the buffs panel includes.",
        position = 10, closedByDefault = true)
    String trackedBuffs = "trackedBuffs";

    @ConfigItem(keyName = "buffThrall", name = "Thrall", section = trackedBuffs, position = 0,
        description = "Show the time left, worked out from your Magic level, then the cooldown.")
    default boolean buffThrall() { return true; }

    @ConfigItem(keyName = "buffVengeance", name = "Vengeance", section = trackedBuffs, position = 1,
        description = "Show a red skull while active, and a white skull once it is spent, until you can cast it again.")
    default boolean buffVengeance() { return true; }

    @ConfigItem(keyName = "buffDeathCharge", name = "Death Charge", section = trackedBuffs, position = 2,
        description = "Show the time left, then the cooldown once it is used or runs out.")
    default boolean buffDeathCharge() { return true; }

    @ConfigItem(keyName = "buffMark", name = "Mark of Darkness", section = trackedBuffs, position = 3,
        description = "Show the time left, worked out from your Magic level. The icon darkens when it fades.")
    default boolean buffMark() { return true; }

    @ConfigItem(keyName = "buffCorruption", name = "Corruption", section = trackedBuffs, position = 4,
        description = "Show the cooldown of your own Corruption spell.")
    default boolean buffCorruption() { return true; }

    @ConfigItem(keyName = "buffWard", name = "Ward of Arceuus", section = trackedBuffs, position = 5,
        description = "Show the time left, worked out from your Magic level, then the cooldown.")
    default boolean buffWard() { return true; }

    @ConfigItem(keyName = "buffHeart", name = "Heart", section = trackedBuffs, position = 6,
        description = "Show the cooldown that the Imbued and Saturated hearts share.")
    default boolean buffHeart() { return true; }

    @ConfigItem(keyName = "effectImmunity", name = "Freeze and teleblock immunity", section = trackedBuffs, position = 7,
        description = "Show the short time after a freeze or teleblock runs out when another cannot land.")
    default boolean effectImmunity() { return true; }

    @ConfigSection(name = "Tracked debuffs", description = "Choose what the debuffs panel includes.",
        position = 11, closedByDefault = true)
    String trackedDebuffs = "trackedDebuffs";

    @ConfigItem(keyName = "effectFreeze", name = "Freezes and binds", section = trackedDebuffs, position = 0,
        description = "Show when you are frozen or bound and the time until you can move.")
    default boolean effectFreeze() { return true; }

    @ConfigItem(keyName = "effectTeleblock", name = "Teleblock", section = trackedDebuffs, position = 1,
        description = "Show how long you cannot teleport.")
    default boolean effectTeleblock() { return true; }

    @ConfigItem(keyName = "effectPrayerLock", name = "Prayer lock", section = trackedDebuffs, position = 2,
        description = "Show how long a dragon scimitar special attack blocks your protection prayers.")
    default boolean effectPrayerLock() { return true; }

    @ConfigItem(keyName = "effectCorruption", name = "Corruption", section = trackedDebuffs, position = 3,
        description = "Show how long an opponent's Corruption keeps draining your prayer.")
    default boolean effectCorruption() { return true; }

    @ConfigItem(keyName = "effectPoison", name = "Poison, venom and disease", section = trackedDebuffs, position = 4,
        description = "Poison and venom count down to the next hit. Disease has no timer.")
    default boolean effectPoison() { return true; }

    @ConfigItem(keyName = "effectBurn", name = "Burn", section = trackedDebuffs, position = 5,
        description = "Show the burn damage left, instead of a time.")
    default boolean effectBurn() { return true; }

    @ConfigSection(name = "Chat", description = "Choose chat visibility, typing and message sources, then adjust timing and placement.",
        position = 12, closedByDefault = true)
    String chat = "chat";

    @ConfigItem(keyName = "chatMode", name = "Chat box visibility", section = chat, position = 0,
        description = "With panel follows the in-game side panel in Resizable Modern. In combat shows it only while you fight.")
    default Visibility chatMode() { return Visibility.NATIVE; }

    @ConfigItem(keyName = "fadeChat", name = "Show fading messages", section = chat, position = 1,
        description = "Display incoming messages with a timed fade.")
    default boolean fadeChat() { return true; }

    @ConfigItem(keyName = "onlyHidden", name = "Only with chat hidden", section = chat, position = 2,
        description = "Avoid a duplicate feed while the normal chat is visible.")
    default boolean onlyHidden() { return true; }

    @ConfigItem(keyName = "showTypingInput", name = "Show typing input", section = chat, position = 3,
        description = "Show your unsent chat and a blinking prompt while chat is hidden. The text takes the colour of the channel it will be sent to.")
    default boolean showTypingInput() { return true; }

    @ConfigItem(keyName = "game", name = "Game messages", section = chat, position = 4,
        description = "Include game notifications, examine text and messages from other plugins.")
    default boolean game() { return true; }

    @ConfigItem(keyName = "publicChat", name = "Public chat", section = chat, position = 5,
        description = "Include nearby players. Incoming events can include messages filtered by other plugins.")
    default boolean publicChat() { return true; }

    @ConfigItem(keyName = "friends", name = "Friends & clan chat", section = chat, position = 6,
        description = "Include friends chat, clan and group channels.")
    default boolean friends() { return true; }

    @ConfigItem(keyName = "privateChat", name = "Private chat", section = chat, position = 7,
        description = "Include private messages and friend login notices. Be careful when streaming.")
    default boolean privateChat() { return true; }

    @ConfigItem(keyName = "requests", name = "Trades & requests", section = chat, position = 8,
        description = "Include trade and duel requests, clan challenges and group invitations.")
    default boolean requests() { return true; }

    @ConfigItem(keyName = "duration", name = "Visible seconds", section = chat, position = 9,
        description = "Full opacity before fading.")
    @Range(min = 1, max = 120)
    default int duration() { return 7; }

    @ConfigItem(keyName = "fadeTime", name = "Fade seconds", section = chat, position = 10,
        description = "Time from full opacity to transparent.")
    @Range(min = 1, max = 30)
    default int fadeTime() { return 3; }

    @ConfigItem(keyName = "lines", name = "Maximum lines", section = chat, position = 11,
        description = "Includes wrapped lines.")
    @Range(min = 1, max = 20)
    default int lines() { return 6; }

    @ConfigItem(keyName = "feedWidth", name = "Width (px)", section = chat, position = 12,
        description = "Long messages wrap to fit.")
    @Range(min = 140, max = 950)
    default int feedWidth() { return 450; }

    @ConfigItem(keyName = "feedX", name = "Left inset (px)", section = chat, position = 13,
        description = "Offset from the left edge.")
    @Range(min = 0, max = 2400)
    default int feedX() { return 14; }

    @ConfigItem(keyName = "feedY", name = "Bottom inset (px)", section = chat, position = 14,
        description = "Offset from the bottom edge.")
    @Range(min = 0, max = 1600)
    default int feedY() { return 35; }

    @ConfigSection(name = "Chat colours", description = "Colour each kind of message and the backdrop of the fading messages.",
        position = 13, closedByDefault = true)
    String chatColours = "chatColours";

    @ConfigItem(keyName = "gameColours", name = "Keep in-game colours", section = chatColours, position = 0,
        description = "Keep colours the game puts inside a message, such as highlighted drops. The colours below apply to the rest.")
    default boolean gameColours() { return true; }

    @ConfigItem(keyName = "feedColor", name = "Public chat colour", section = chatColours, position = 1,
        description = "Colour and opacity for public chat.")
    @Alpha
    default Color feedColor() { return Color.WHITE; }

    @ConfigItem(keyName = "nameColor", name = "Player name colour", section = chatColours, position = 2,
        description = "Colour and opacity for the player name in front of a message.")
    @Alpha
    default Color nameColor() { return Color.WHITE; }

    @ConfigItem(keyName = "privateColor", name = "Private chat colour", section = chatColours, position = 3,
        description = "Colour and opacity for private messages.")
    @Alpha
    default Color privateColor() { return new Color(100, 255, 200); }

    @ConfigItem(keyName = "notificationColor", name = "Friend notice colour", section = chatColours, position = 4,
        description = "Colour and opacity for friend login notices and changes to your friend and ignore lists.")
    @Alpha
    default Color notificationColor() { return new Color(255, 255, 100); }

    @ConfigItem(keyName = "friendsColor", name = "Friends chat colour", section = chatColours, position = 5,
        description = "Colour and opacity for friends chat channels.")
    @Alpha
    default Color friendsColor() { return new Color(255, 160, 100); }

    @ConfigItem(keyName = "clanColor", name = "Clan chat colour", section = chatColours, position = 6,
        description = "Colour and opacity for your clan channel.")
    @Alpha
    default Color clanColor() { return new Color(255, 130, 130); }

    @ConfigItem(keyName = "guestColor", name = "Guest clan colour", section = chatColours, position = 7,
        description = "Colour and opacity for guest clan channels.")
    @Alpha
    default Color guestColor() { return new Color(0, 211, 0); }

    @ConfigItem(keyName = "groupColor", name = "Group Ironman colour", section = chatColours, position = 8,
        description = "Colour and opacity for your Group Ironman channel.")
    @Alpha
    default Color groupColor() { return new Color(127, 0, 0); }

    @ConfigItem(keyName = "gameColor", name = "Game message colour", section = chatColours, position = 9,
        description = "Colour and opacity for game messages without a colour of their own.")
    @Alpha
    default Color gameColor() { return new Color(100, 200, 255); }

    @ConfigItem(keyName = "broadcastColor", name = "Broadcast colour", section = chatColours, position = 10,
        description = "Colour and opacity for game broadcasts.")
    @Alpha
    default Color broadcastColor() { return new Color(255, 215, 0); }

    @ConfigItem(keyName = "examineColor", name = "Examine colour", section = chatColours, position = 11,
        description = "Colour and opacity for examine text.")
    @Alpha
    default Color examineColor() { return new Color(150, 255, 150); }

    @ConfigItem(keyName = "requestColor", name = "Trade & request colour", section = chatColours, position = 12,
        description = "Colour and opacity for trade, duel and group requests.")
    @Alpha
    default Color requestColor() { return new Color(220, 150, 255); }

    @ConfigItem(keyName = "backColor", name = "Backdrop", section = chatColours, position = 13,
        description = "Background colour and opacity per line.")
    @Alpha
    default Color backColor() { return new Color(0, 0, 0, 135); }
}
