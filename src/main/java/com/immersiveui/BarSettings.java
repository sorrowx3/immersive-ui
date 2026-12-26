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
