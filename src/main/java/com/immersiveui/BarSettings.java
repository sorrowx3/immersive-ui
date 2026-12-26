package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.BarEffect;
import com.immersiveui.ImmersiveUIConfig.Edge;
import com.immersiveui.ImmersiveUIConfig.Meter;
import java.awt.Color;
import net.runelite.client.config.ConfigManager;

/** Upgrade previous bar settings once for each existing RuneLite profile. */
final class BarSettings
{
    private static final String GROUP = ImmersiveUIConfig.GROUP;

    private BarSettings() {}

    static void upgrade(ConfigManager settings)
    {
        removeGlow(settings);
        if (settings.getConfiguration(GROUP, "barPositionsImported") != null) return;
        Meter left = settings.getConfiguration(GROUP, "left", Meter.class);
        Meter right = settings.getConfiguration(GROUP, "right", Meter.class);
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

    // Bars could also glow, with a speed and halo of their own.
    private static void removeGlow(ConfigManager settings)
    {
        for (String key : new String[]{"panelEffect", "overheadEffect"})
            if ("GLOW".equals(settings.getConfiguration(GROUP, key))) settings.setConfiguration(GROUP, key, BarEffect.BREATHING);
        for (String key : new String[]{"glowCycleTicks", "glowRadius", "glowPeriod", "glowTicksImported"})
            if (settings.getConfiguration(GROUP, key) != null) settings.unsetConfiguration(GROUP, key);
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
