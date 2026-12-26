package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.Edge;
import com.immersiveui.ImmersiveUIConfig.Meter;
import java.awt.Color;
import net.runelite.api.Constants;
import net.runelite.client.config.ConfigManager;

/** Upgrade previous bar settings once for each existing RuneLite profile. */
final class BarSettings
{
    private static final String GROUP = ImmersiveUIConfig.GROUP;

    private BarSettings() {}

    static void upgrade(ConfigManager settings)
    {
        upgradeColours(settings);
        matchOrbs(settings);
        boolean imported = settings.getConfiguration(GROUP, "barPositionsImported") != null;
        if (imported)
        {
            upgradeGlow(settings, false);
            return;
        }
        Meter left = settings.getConfiguration(GROUP, "left", Meter.class);
        Meter right = settings.getConfiguration(GROUP, "right", Meter.class);
        upgradeGlow(settings, left != null || right != null);
        if (left == null && right == null) return;
        if (left == null) left = Meter.HITPOINTS;
        if (right == null) right = Meter.PRAYER;
        importMeter(settings, "hp", Meter.HITPOINTS, left, right);
        importMeter(settings, "prayer", Meter.PRAYER, left, right);
        importMeter(settings, "run", Meter.RUN, left, right);
        importMeter(settings, "special", Meter.SPECIAL, left, right);
        // RuneLite persists default values as well as user selections.
        ImmersiveUIConfig defaults = new ImmersiveUIConfig() {};
        if ("80".equals(settings.getConfiguration(GROUP, "glowStrength")))
            settings.setConfiguration(GROUP, "glowStrength", defaults.glowStrength());
        settings.setConfiguration(GROUP, "barPositionsImported", true);
    }

    private static void upgradeColours(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "orbPaletteImported") != null) return;
        ImmersiveUIConfig defaults = new ImmersiveUIConfig() {};
        // RuneLite persists defaults. Match the old colours including alpha, once per profile.
        replaceDefault(settings, "hpColor", new Color(205, 75, 70, 210), defaults.hpColor());
        replaceDefault(settings, "prayerColor", new Color(87, 184, 209, 210), defaults.prayerColor());
        Color green = new Color(63, 196, 120, 210);
        Color gold = new Color(237, 198, 54, 210);
        boolean legacyPair = settings.getConfiguration(GROUP, "barColoursSwapped") == null
            && gold.equals(settings.getConfiguration(GROUP, "runColor", Color.class))
            && green.equals(settings.getConfiguration(GROUP, "specialColor", Color.class));
        replaceDefault(settings, "runColor", legacyPair ? gold : green, defaults.runColor());
        replaceDefault(settings, "specialColor", legacyPair ? green : gold, defaults.specialColor());
        settings.setConfiguration(GROUP, "orbPaletteImported", true);
    }

    // The first palette was darker than the orbs.
    private static void matchOrbs(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "orbColoursMatched") != null) return;
        ImmersiveUIConfig defaults = new ImmersiveUIConfig() {};
        replaceDefault(settings, "hpColor", new Color(143, 6, 2), defaults.hpColor());
        replaceDefault(settings, "prayerColor", new Color(58, 42, 86), defaults.prayerColor());
        replaceDefault(settings, "runColor", new Color(164, 133, 0), defaults.runColor());
        replaceDefault(settings, "specialColor", new Color(48, 122, 143), defaults.specialColor());
        settings.setConfiguration(GROUP, "orbColoursMatched", true);
    }

    private static void replaceDefault(ConfigManager settings, String key, Color previous, Color next)
    {
        if (previous.equals(settings.getConfiguration(GROUP, key, Color.class)))
            settings.setConfiguration(GROUP, key, next);
    }

    private static void upgradeGlow(ConfigManager settings, boolean from13)
    {
        if (settings.getConfiguration(GROUP, "glowTicksImported") != null) return;
        Integer ms = settings.getConfiguration(GROUP, "glowPeriod", Integer.class);
        if (ms == null) return;
        // Profiles store defaults too. Let the old defaults follow the new
        // one-pulse-per-tick setting, preserving custom speeds as whole ticks.
        if (ms != (from13 ? 2000 : 2600))
        {
            int ticks = Math.round(ms / (float) Constants.GAME_TICK_LENGTH);
            settings.setConfiguration(GROUP, "glowCycleTicks", Math.max(1, Math.min(10, ticks)));
        }
        settings.setConfiguration(GROUP, "glowTicksImported", true);
    }

    private static void importMeter(ConfigManager settings, String key, Meter meter, Meter left, Meter right)
    {
        Edge edge = left == meter ? Edge.LEFT : right == meter ? Edge.RIGHT : Edge.OFF;
        settings.setConfiguration(GROUP, key + "Edge", edge);
        if (edge == Edge.OFF) return;
        Color color = settings.getConfiguration(GROUP, edge == Edge.LEFT ? "leftColor" : "rightColor", Color.class);
        if (color != null) settings.setConfiguration(GROUP, key + "Color", color);
    }
}
