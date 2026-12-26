package com.immersiveui;

import java.awt.Color;
import net.runelite.client.config.ConfigManager;

/** Move each RuneLite profile to separate message colours and longer visibility once, keeping custom choices. */
final class ChatSettings
{
    private static final String GROUP = ImmersiveUIConfig.GROUP;

    private ChatSettings() {}

    static void upgrade(ConfigManager settings)
    {
        lengthen(settings);
        if (settings.getConfiguration(GROUP, "chatPaletteImported") != null) return;
        // RuneLite persists defaults, so match the old ones exactly.
        Color feed = replaceDefault(settings, "feedColor", new Color(225, 229, 222), Color.WHITE);
        if (settings.getConfiguration(GROUP, "feedColoursImported") == null)
        {
            // One colour used to cover the whole feed.
            carry(settings, feed, "nameColor", "privateColor", "notificationColor", "friendsColor", "clanColor",
                "guestColor", "groupColor", "gameColor", "broadcastColor", "examineColor", "requestColor");
        }
        else
        {
            ImmersiveUIConfig defaults = new ImmersiveUIConfig() {};
            carry(settings, replaceDefault(settings, "privateColor", new Color(112, 214, 235), defaults.privateColor()),
                "notificationColor");
            carry(settings, replaceDefault(settings, "clanColor", new Color(143, 214, 150), defaults.clanColor()),
                "friendsColor", "guestColor", "groupColor");
            carry(settings, replaceDefault(settings, "gameColor", new Color(233, 212, 150), defaults.gameColor()),
                "broadcastColor", "examineColor");
            replaceDefault(settings, "requestColor", new Color(226, 150, 240), defaults.requestColor());
        }
        settings.setConfiguration(GROUP, "chatPaletteImported", true);
    }

    // Messages stayed for 7 seconds and faded over 3, on up to 6 lines.
    private static void lengthen(ConfigManager settings)
    {
        if (settings.getConfiguration(GROUP, "chatTimingImported") != null) return;
        ImmersiveUIConfig defaults = new ImmersiveUIConfig() {};
        replaceDefault(settings, "duration", 7, defaults.duration());
        replaceDefault(settings, "fadeTime", 3, defaults.fadeTime());
        replaceDefault(settings, "lines", 6, defaults.lines());
        settings.setConfiguration(GROUP, "chatTimingImported", true);
    }

    private static void replaceDefault(ConfigManager settings, String key, int previous, int next)
    {
        if (Integer.toString(previous).equals(settings.getConfiguration(GROUP, key))) settings.setConfiguration(GROUP, key, next);
    }

    // Returns a custom colour, or null if the profile follows the defaults.
    private static Color replaceDefault(ConfigManager settings, String key, Color previous, Color next)
    {
        Color saved = settings.getConfiguration(GROUP, key, Color.class);
        if (saved == null || saved.equals(next)) return null;
        if (!saved.equals(previous)) return saved;
        settings.setConfiguration(GROUP, key, next);
        return null;
    }

    private static void carry(ConfigManager settings, Color custom, String... keys)
    {
        if (custom == null) return;
        for (String key : keys) settings.setConfiguration(GROUP, key, custom);
    }
}
