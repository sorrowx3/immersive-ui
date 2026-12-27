package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.BarEffect;
import com.immersiveui.ImmersiveUIConfig.BarVisibility;
import com.immersiveui.ImmersiveUIConfig.IconAnchor;
import com.immersiveui.ImmersiveUIConfig.OrbSide;
import com.immersiveui.ImmersiveUIConfig.PanelSide;
import com.immersiveui.ImmersiveUIConfig.OrbStyle;
import com.immersiveui.ImmersiveUIConfig.PanelVisibility;
import java.awt.Color;
import java.util.Arrays;
import net.runelite.client.config.ConfigManager;

/** Carries settings over to the regrouped sections, once for each RuneLite profile. */
final class LayoutSettings
{
    private static final String GROUP = ImmersiveUIConfig.GROUP;
    // RuneLite saves defaults like choices. These are every earlier default of the shared colours.
    private static final Color GREEN = new Color(63, 196, 120, 210), GOLD = new Color(237, 198, 54, 210);
    private static final Color[] HITPOINTS = {new Color(205, 75, 70, 210), new Color(143, 6, 2), new Color(152, 5, 2)};
    private static final Color[] PRAYER = {new Color(87, 184, 209, 210), new Color(58, 42, 86), new Color(59, 43, 88)};
    private static final Color[] RUN = {GREEN, GOLD, new Color(164, 133, 0), new Color(210, 170, 0),
        new Color(0x919185)};
    private static final Color[] SPECIAL = {GREEN, GOLD, new Color(48, 122, 143), new Color(39, 156, 185)};

    // The settings of the panels and each effect they tracked, then the first switches of the icons.
    private static final String[] PANELS = {"buffPanel", "debuffPanel", "panelVisibility", "buffAnchor", "buffSide", "buffDistance",
        "debuffAnchor", "debuffSide", "debuffDistance", "panelSize", "panelIcons", "panelBackground", "panelTransparency",
        "transparencyImported", "panelWarning", "panelReady", "buffThrall", "buffVengeance", "buffDeathCharge",
        "buffMark", "buffCorruption", "buffWard", "buffHeart", "effectImmunity", "effectFreeze", "effectTeleblock",
        "effectCorruption", "effectPoison", "effectBurn", "effectPrayerLock", "overheadIcons",
        "sideIcons"};

    private LayoutSettings() {}

    static void upgrade(ConfigManager settings)
    {
        regroup(settings);
        compactOverhead(settings);
        enlargeOverhead(settings);
        raiseOverhead(settings);
        chooseEffects(settings);
        followModel(settings);
        darkenOrbs(settings);
        restoreOrbs(settings);
        darkenOverhead(settings);
        chooseSide(settings);
        soften(settings);
        raiseInset(settings);
        separateInset(settings);
        useSeconds(settings);
        replacePanels(settings);
    }

    // Icons replaced the buff and debuff panels. Someone who showed the debuffs gets the icons in the same area.
    // For a short time the icons had a switch for each place. Those at the overhead bars were always on the right.
    private static void replacePanels(ConfigManager settings)
    {
        boolean panel = "true".equals(settings.getConfiguration(GROUP, "debuffPanel")),
            character = "CHARACTER".equals(settings.getConfiguration(GROUP, "debuffAnchor")),
            overhead = panel && character || "true".equals(settings.getConfiguration(GROUP, "overheadIcons")),
            side = panel && !character || "true".equals(settings.getConfiguration(GROUP, "sideIcons"));
        if (overhead || side) settings.setConfiguration(GROUP, "debuffIcons", true);
        // With both on, the side panel keeps its icons and their side.
        if (overhead && !side)
        {
            settings.setConfiguration(GROUP, "iconAnchor", IconAnchor.OVERHEAD_BARS);
            settings.setConfiguration(GROUP, "iconSide", PanelSide.RIGHT);
        }
        for (String key : PANELS) if (settings.getConfiguration(GROUP, key) != null) settings.unsetConfiguration(GROUP, key);
    }

    // The combat delay was in game ticks and started at 5. Keep any other choice, in seconds and within the range.
    private static void useSeconds(ConfigManager settings)
    {
        String ticks = settings.getConfiguration(GROUP, "combatLinger");
        if (ticks == null) return;
        if (!"5".equals(ticks)) settings.setConfiguration(GROUP, "combatSeconds",
            Math.max(ImmersiveUIConfig.MIN_COMBAT_SECONDS, (Integer.parseInt(ticks) * 3 + 4) / 5));
        settings.unsetConfiguration(GROUP, "combatLinger");
    }

    // Rows sat above the side panel or below the minimap. Columns sat on the left of the side panel or below the minimap.
    private static void chooseSide(ConfigManager settings)
    {
        String shape = settings.getConfiguration(GROUP, "layout");
        if (shape == null) return;
        OrbSide side = OrbSide.NATIVE;
        if ("COLUMN".equals(shape)) side = OrbSide.LEFT;
        else if ("TWO_ROWS".equals(shape)) side = OrbSide.TWO_ROWS;
        else if ("ROW".equals(shape))
            side = "SIDE_PANEL".equals(settings.getConfiguration(GROUP, "anchor")) ? OrbSide.ABOVE : OrbSide.BELOW;
        settings.setConfiguration(GROUP, "orbSide", side);
        settings.unsetConfiguration(GROUP, "layout");
    }

    // The inset started at 8. This comes before a gap carries over, so a gap of 8 picked by hand stays.
    private static void raiseInset(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "insetRaised") != null) return;
        if ("8".equals(settings.getConfiguration(GROUP, "orbInset")))
            settings.setConfiguration(GROUP, "orbInset", new ImmersiveUIConfig() {}.orbInset());
        settings.setConfiguration(GROUP, "insetRaised", true);
    }

    // Gap was also the space between the cells and the side panel. Keep a space that was picked by hand.
    private static void separateInset(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "insetImported") != null) return;
        String style = settings.getConfiguration(GROUP, "orbStyle"), gap = settings.getConfiguration(GROUP, "gap");
        if (style != null && !OrbStyle.NATIVE.name().equals(style) && gap != null && !"3".equals(gap))
            settings.setConfiguration(GROUP, "orbInset", Integer.parseInt(gap));
        settings.setConfiguration(GROUP, "insetImported", true);
    }

    // The orbs and bars had the bright colours of the game's own orbs. Keep any other choice.
    private static void soften(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "coloursImported") != null) return;
        soften(settings, "hpColor", HITPOINTS, MeterColours.HITPOINTS);
        soften(settings, "prayerColor", PRAYER, MeterColours.PRAYER);
        soften(settings, "runColor", RUN, MeterColours.RUN);
        soften(settings, "specialColor", SPECIAL, MeterColours.SPECIAL);
        settings.setConfiguration(GROUP, "coloursImported", true);
    }

    private static void soften(ConfigManager settings, String key, Color[] defaults, Color usual)
    {
        if (Arrays.asList(defaults).contains(settings.getConfiguration(GROUP, key, Color.class)))
            settings.setConfiguration(GROUP, key, usual);
    }

    // The background of the orbs started at 60%.
    private static void darkenOrbs(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "orbBackgroundImported") != null) return;
        if ("60".equals(settings.getConfiguration(GROUP, "orbTransparency")))
            settings.setConfiguration(GROUP, "orbTransparency", new ImmersiveUIConfig() {}.orbTransparency());
        settings.setConfiguration(GROUP, "orbBackgroundImported", true);
    }

    // For a short time it started at 40%, and profiles with this marker switched to that.
    private static void restoreOrbs(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "orbsLightened") == null) return;
        if ("40".equals(settings.getConfiguration(GROUP, "orbTransparency")))
            settings.setConfiguration(GROUP, "orbTransparency", new ImmersiveUIConfig() {}.orbTransparency());
        settings.unsetConfiguration(GROUP, "orbsLightened");
    }

    // The background of the overhead bars started at 60%.
    private static void darkenOverhead(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "overheadBackgroundImported") != null) return;
        if ("60".equals(settings.getConfiguration(GROUP, "characterTransparency")))
            settings.setConfiguration(GROUP, "characterTransparency", new ImmersiveUIConfig() {}.characterTransparency());
        settings.setConfiguration(GROUP, "overheadBackgroundImported", true);
    }

    // The overhead bars started at 54 by 14 or 12, with a background of 20%.
    private static void compactOverhead(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "overheadCompacted") != null) return;
        ImmersiveUIConfig defaults = new ImmersiveUIConfig() {};
        if ("54".equals(settings.getConfiguration(GROUP, "characterWidth")))
            settings.setConfiguration(GROUP, "characterWidth", defaults.characterWidth());
        String height = settings.getConfiguration(GROUP, "characterBarHeight");
        if ("14".equals(height) || "12".equals(height))
            settings.setConfiguration(GROUP, "characterBarHeight", defaults.characterBarHeight());
        if ("20".equals(settings.getConfiguration(GROUP, "characterTransparency")))
            settings.setConfiguration(GROUP, "characterTransparency", defaults.characterTransparency());
        settings.setConfiguration(GROUP, "overheadCompacted", true);
    }

    // They then started at 40 by 10.
    private static void enlargeOverhead(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "overheadEnlarged") != null) return;
        ImmersiveUIConfig defaults = new ImmersiveUIConfig() {};
        if ("40".equals(settings.getConfiguration(GROUP, "characterWidth")))
            settings.setConfiguration(GROUP, "characterWidth", defaults.characterWidth());
        if ("10".equals(settings.getConfiguration(GROUP, "characterBarHeight")))
            settings.setConfiguration(GROUP, "characterBarHeight", defaults.characterBarHeight());
        settings.setConfiguration(GROUP, "overheadEnlarged", true);
    }

    // The overhead bars started without a raise.
    private static void raiseOverhead(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "overheadRaised") != null) return;
        if ("0".equals(settings.getConfiguration(GROUP, "characterHeight")))
            settings.setConfiguration(GROUP, "characterHeight", new ImmersiveUIConfig() {}.characterHeight());
        settings.setConfiguration(GROUP, "overheadRaised", true);
    }

    // Fixed position was on by default, and now starts off.
    private static void followModel(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "positionImported") != null) return;
        if ("true".equals(settings.getConfiguration(GROUP, "characterFixed")))
            settings.setConfiguration(GROUP, "characterFixed", new ImmersiveUIConfig() {}.characterFixed());
        settings.setConfiguration(GROUP, "positionImported", true);
    }

    // Each set of bars had a glow switch. The overhead one was on by default, and now starts off.
    private static void chooseEffects(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "effectsImported") != null) return;
        if ("false".equals(settings.getConfiguration(GROUP, "glowEnabled")))
            settings.setConfiguration(GROUP, "panelEffect", BarEffect.OFF);
        settings.unsetConfiguration(GROUP, "glowEnabled");
        settings.unsetConfiguration(GROUP, "characterGlow");
        settings.setConfiguration(GROUP, "effectsImported", true);
    }

    private static void regroup(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "layoutImported") != null) return;
        shareColour(settings, "hpColor", "characterHpColor");
        shareColour(settings, "prayerColor", "characterPrayerColor");
        shareColour(settings, "runColor", "characterRunColor");
        shareColour(settings, "specialColor", "characterSpecialColor");

        String delay = settings.getConfiguration(GROUP, "hideAfterCombatDelay");
        if (delay != null && !"0".equals(delay)) settings.setConfiguration(GROUP, "barsVisibility", BarVisibility.IN_COMBAT);
        settings.unsetConfiguration(GROUP, "hideAfterCombatDelay");
        if ("true".equals(settings.getConfiguration(GROUP, "characterCombat")))
            settings.setConfiguration(GROUP, "characterVisibility", PanelVisibility.IN_COMBAT);
        settings.unsetConfiguration(GROUP, "characterCombat");

        settings.setConfiguration(GROUP, "layoutImported", true);
    }

    // Both sets of bars had their own colours. An overhead colour was always picked by hand, so it wins.
    private static void shareColour(ConfigManager settings, String key, String overhead)
    {
        Color picked = settings.getConfiguration(GROUP, overhead, Color.class);
        if (picked != null) settings.setConfiguration(GROUP, key, picked);
        settings.unsetConfiguration(GROUP, overhead);
    }
}
