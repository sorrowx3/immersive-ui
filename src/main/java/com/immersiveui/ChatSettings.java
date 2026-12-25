package com.immersiveui;

import java.awt.Color;
import net.runelite.client.config.ConfigManager;

/** Carry a custom feed colour over to every message type once per RuneLite profile. */
final class ChatSettings
{
    private static final String GROUP = ImmersiveUIConfig.GROUP;

    private ChatSettings() {}

    static void upgrade(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "feedColoursImported") != null) return;
        Color previous = settings.getConfiguration(GROUP, "feedColor", Color.class);
        if (previous != null && !previous.equals(new ImmersiveUIConfig() {}.feedColor()))
        {
            for (String key : new String[]{"privateColor", "clanColor", "gameColor", "requestColor"})
                settings.setConfiguration(GROUP, key, previous);
        }
        settings.setConfiguration(GROUP, "feedColoursImported", true);
    }
}
