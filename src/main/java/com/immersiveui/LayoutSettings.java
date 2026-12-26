package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.BarEffect;
import com.immersiveui.ImmersiveUIConfig.BarVisibility;
import com.immersiveui.ImmersiveUIConfig.PanelVisibility;
import java.awt.Color;
import java.util.Arrays;
import net.runelite.client.config.ConfigManager;

/** Carries settings over to the regrouped sections, once for each RuneLite profile. */
final class LayoutSettings
{
    private static final String GROUP = ImmersiveUIConfig.GROUP;
    // RuneLite saves defaults like choices. These are every default the side panel colours have had.
    private static final Color GREEN = new Color(63, 196, 120, 210), GOLD = new Color(237, 198, 54, 210);
    private static final Color[] HITPOINTS = {new Color(205, 75, 70, 210), new Color(143, 6, 2), new Color(152, 5, 2)};
    private static final Color[] PRAYER = {new Color(87, 184, 209, 210), new Color(58, 42, 86), new Color(59, 43, 88)};
    private static final Color[] RUN = {GREEN, GOLD, new Color(164, 133, 0), new Color(210, 170, 0)};
    private static final Color[] SPECIAL = {GREEN, GOLD, new Color(48, 122, 143), new Color(39, 156, 185)};

    private LayoutSettings() {}

    static void upgrade(ConfigManager settings)
    {
        regroup(settings);
        chooseEffects(settings);
        followModel(settings);
        raise(settings);
    }

    // The overhead bars were too low without a raise.
    private static void raise(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "raiseImported") != null) return;
        if ("0".equals(settings.getConfiguration(GROUP, "characterHeight")))
            settings.setConfiguration(GROUP, "characterHeight", new ImmersiveUIConfig() {}.characterHeight());
        settings.setConfiguration(GROUP, "raiseImported", true);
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
        if ("14".equals(settings.getConfiguration(GROUP, "panelSize")))
            settings.setConfiguration(GROUP, "panelSize", new ImmersiveUIConfig() {}.panelSize());
        settings.setConfiguration(GROUP, "effectsImported", true);
    }

    private static void regroup(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "layoutImported") != null) return;
        shareColour(settings, "hpColor", "characterHpColor", HITPOINTS);
        shareColour(settings, "prayerColor", "characterPrayerColor", PRAYER);
        shareColour(settings, "runColor", "characterRunColor", RUN);
        shareColour(settings, "specialColor", "characterSpecialColor", SPECIAL);

        String delay = settings.getConfiguration(GROUP, "hideAfterCombatDelay");
        if (delay != null && !"0".equals(delay)) settings.setConfiguration(GROUP, "barsVisibility", BarVisibility.IN_COMBAT);
        settings.unsetConfiguration(GROUP, "hideAfterCombatDelay");
        if ("true".equals(settings.getConfiguration(GROUP, "characterCombat")))
            settings.setConfiguration(GROUP, "characterVisibility", PanelVisibility.IN_COMBAT);
        settings.unsetConfiguration(GROUP, "characterCombat");

        ImmersiveUIConfig defaults = new ImmersiveUIConfig() {};
        if ("12".equals(settings.getConfiguration(GROUP, "characterBarHeight")))
            settings.setConfiguration(GROUP, "characterBarHeight", defaults.characterBarHeight());
        if (PanelVisibility.WITH_PANEL.name().equals(settings.getConfiguration(GROUP, "panelVisibility")))
            settings.setConfiguration(GROUP, "panelVisibility", defaults.panelVisibility());
        settings.setConfiguration(GROUP, "layoutImported", true);
    }

    // Both sets of bars had their own colours. An overhead colour was always picked by hand, so it wins.
    private static void shareColour(ConfigManager settings, String key, String overhead, Color[] defaults)
    {
        Color picked = settings.getConfiguration(GROUP, overhead, Color.class);
        if (picked != null) settings.setConfiguration(GROUP, key, picked);
        else if (Arrays.asList(defaults).contains(settings.getConfiguration(GROUP, key, Color.class)))
            settings.unsetConfiguration(GROUP, key);
        settings.unsetConfiguration(GROUP, overhead);
    }
}
