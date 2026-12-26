package com.immersiveui;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.runelite.api.Client;
import net.runelite.api.SpritePixels;

/** The game's sprites as images, replaced by the resource pack's version while one is active. */
final class GameSprites
{
    private final Client client;
    private final Map<Integer, BufferedImage> sprites = new HashMap<>();
    // Resource packs replace their sprite objects when they load or change.
    private final Map<SpritePixels, BufferedImage> packSprites = new WeakHashMap<>();

    GameSprites(Client client)
    {
        this.client = client;
    }

    /** Null until the game has loaded the sprite. */
    BufferedImage get(int id)
    {
        BufferedImage pack = image(client.getSpriteOverrides().get(id));
        if (pack != null) return pack;
        return sprites.computeIfAbsent(id, key ->
        {
            SpritePixels[] data = client.getSprites(client.getIndexSprites(), key, 0);
            return data == null || data.length == 0 || data[0] == null ? null : data[0].toBufferedImage();
        });
    }

    /** The resource pack's artwork for this widget or sprite, or null if it has none. */
    BufferedImage pack(int widget, int id)
    {
        BufferedImage own = image(client.getWidgetSpriteOverrides().get(widget));
        return own == null ? image(client.getSpriteOverrides().get(id)) : own;
    }

    private BufferedImage image(SpritePixels pack)
    {
        return pack == null ? null : packSprites.computeIfAbsent(pack, SpritePixels::toBufferedImage);
    }
}
