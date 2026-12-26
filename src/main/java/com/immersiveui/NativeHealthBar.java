package com.immersiveui;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.SpriteID;

/** Hides the small hitpoints bar that the game draws over players. Sprites are shared, so this affects everyone who uses it. */
final class NativeHealthBar
{
    // Larger monsters use wider sprites, which stay visible.
    static final int[] SPRITES = {SpriteID.StandardHealth30.FRONT, SpriteID.StandardHealth30.BACK,
        SpriteID.StandardPoison30.FRONT, SpriteID.StandardPoison30.BACK};

    private final Client client;
    // Overrides of a resource pack, to put back afterwards.
    private final Map<Integer, SpritePixels> replaced = new HashMap<>();
    private SpritePixels blank;
    private boolean reload;

    NativeHealthBar(Client client)
    {
        this.client = client;
    }

    /** Loading a scene can bring back bars that the game drew before. */
    void sceneLoaded()
    {
        reload = blank != null;
    }

    void update(boolean hide)
    {
        if (!hide)
        {
            show();
            return;
        }
        if (blank == null) blank = client.createSpritePixels(new int[]{0}, 1, 1);
        Map<Integer, SpritePixels> overrides = client.getSpriteOverrides();
        for (int id : SPRITES)
        {
            SpritePixels current = overrides.get(id);
            if (current == blank) continue;
            replaced.put(id, current);
            overrides.put(id, blank);
            reload = true;
        }
        if (reload) client.resetHealthBarCaches();
        reload = false;
    }

    void show()
    {
        if (blank == null) return;
        Map<Integer, SpritePixels> overrides = client.getSpriteOverrides();
        for (int id : SPRITES)
        {
            // Leave an override that something else has set since.
            if (overrides.get(id) != blank) continue;
            SpritePixels previous = replaced.get(id);
            if (previous == null) overrides.remove(id);
            else overrides.put(id, previous);
        }
        replaced.clear();
        blank = null;
        reload = false;
        client.resetHealthBarCaches();
    }
}
