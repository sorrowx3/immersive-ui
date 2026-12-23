package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.TabPreset;
import com.immersiveui.ImmersiveUIConfig.Visibility;
import net.runelite.client.config.ConfigManager;

/** Convert the previous three visibility controls once per RuneLite profile. */
final class TabSettings
{
    private static final String GROUP = ImmersiveUIConfig.GROUP;

    private TabSettings() {}

    static void upgrade(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "tabPresetImported") != null) return;
        Visibility all = settings.getConfiguration(GROUP, "allTabs", Visibility.class);
        Visibility combat = settings.getConfiguration(GROUP, "combatTabs", Visibility.class);
        Visibility social = settings.getConfiguration(GROUP, "socialTabs", Visibility.class);
        if (all == null && combat == null && social == null) return;

        boolean hideCombat = all == Visibility.HIDDEN || combat == Visibility.HIDDEN;
        boolean hideSocial = all == Visibility.HIDDEN || social == Visibility.HIDDEN;
        TabPreset current = settings.getConfiguration(GROUP, "tabPreset", TabPreset.class);
        if ((current == null || current == TabPreset.NATIVE) && (hideCombat || hideSocial))
        {
            TabPreset preset = hideCombat && hideSocial ? TabPreset.HIDE_ALL
                : hideCombat ? TabPreset.HIDE_COMBAT : TabPreset.HIDE_SOCIAL;
            settings.setConfiguration(GROUP, "tabPreset", preset);
        }

        // A panel-dependent group is now expressed by its individual tabs.
        // Preserve explicit hides even when the panel is open.
        if (all == Visibility.WITH_PANEL || combat == Visibility.WITH_PANEL)
            followPanel(settings, "combatTab", "skillsTab", "questsTab", "inventoryTab",
                "equipmentTab", "prayerTab", "spellbookTab");
        if (all == Visibility.WITH_PANEL || social == Visibility.WITH_PANEL)
            followPanel(settings, "clanTab", "accountTab", "friendsTab",
                "settingsTab", "emotesTab", "musicTab");
        settings.setConfiguration(GROUP, "tabPresetImported", true);
    }

    private static void followPanel(ConfigManager settings, String... keys)
    {
        for (String key : keys)
        {
            Visibility value = settings.getConfiguration(GROUP, key, Visibility.class);
            if (value == null || value == Visibility.NATIVE)
                settings.setConfiguration(GROUP, key, Visibility.WITH_PANEL);
        }
    }
}
