package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.Visibility;
import java.util.HashSet;
import java.util.Set;
import net.runelite.client.config.ConfigManager;

/** Carries the earlier tab settings over to one choice for each group. */
final class TabSettings
{
    private static final String GROUP = ImmersiveUIConfig.GROUP;
    private static final String[] COMBAT = {"combatTab", "skillsTab", "questsTab", "inventoryTab", "equipmentTab",
        "prayerTab", "spellbookTab"};
    private static final String[] SOCIAL = {"clanTab", "accountTab", "friendsTab", "settingsTab", "emotesTab", "musicTab"};
    private static final String[] REMOVED = {"allTabs", "tabPreset", "tabPresetImported", "hideTabsIdle", "idleDelay",
        "showTabsCombat", "tabLayout", "closeTabGaps"};

    private TabSettings() {}

    static void upgrade(ConfigManager settings)
    {
        String preset = settings.getConfiguration(GROUP, "tabPreset");
        // Until the individual settings existed, the groups had the same keys as now, and allTabs covered both.
        // A later version left those values behind, so its own settings come first.
        if (preset != null)
        {
            boolean combat = "true".equals(settings.getConfiguration(GROUP, "showTabsCombat"));
            boolean all = "HIDE_ALL".equals(preset);
            merge(settings, "combatTabs", COMBAT, all || "HIDE_COMBAT".equals(preset), combat);
            merge(settings, "socialTabs", SOCIAL, all || "HIDE_SOCIAL".equals(preset), combat);
        }
        else
        {
            String all = settings.getConfiguration(GROUP, "allTabs");
            if (Visibility.HIDDEN.name().equals(all) || Visibility.WITH_PANEL.name().equals(all))
                for (String key : new String[]{"combatTabs", "socialTabs"})
                    if (!Visibility.HIDDEN.name().equals(settings.getConfiguration(GROUP, key)))
                        settings.setConfiguration(GROUP, key, Visibility.valueOf(all));
        }
        remove(settings, REMOVED);
        remove(settings, COMBAT);
        remove(settings, SOCIAL);
    }

    // Keep a choice that every tab shared. Mixed choices show the whole group, so no tab disappears unexpectedly.
    private static void merge(ConfigManager settings, String group, String[] tabs, boolean hidden, boolean showInCombat)
    {
        Set<String> choices = new HashSet<>();
        for (String key : tabs)
        {
            String choice = settings.getConfiguration(GROUP, key);
            choices.add(choice == null ? Visibility.NATIVE.name() : choice);
        }
        Visibility shared = choices.size() == 1 ? Visibility.valueOf(choices.iterator().next()) : Visibility.NATIVE;
        if (hidden && shared != Visibility.HIDDEN) shared = showInCombat ? Visibility.IN_COMBAT : Visibility.HIDDEN;
        settings.setConfiguration(GROUP, group, shared);
    }

    private static void remove(ConfigManager settings, String[] keys)
    {
        for (String key : keys)
            if (settings.getConfiguration(GROUP, key) != null) settings.unsetConfiguration(GROUP, key);
    }
}
