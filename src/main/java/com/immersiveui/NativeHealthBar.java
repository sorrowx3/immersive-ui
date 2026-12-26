package com.immersiveui;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.SpriteID;

/** Hides the game's own hitpoints bars while HitpointsBars and CharacterBars draw theirs. */
final class NativeHealthBar
{
    // Every size and theme. Shield, armour and charge bars are not hitpoints and stay.
    static final int[] SPRITES = {
        SpriteID.StandardHealth30.FRONT, SpriteID.StandardHealth30.BACK, SpriteID.StandardPoison30.FRONT, SpriteID.StandardPoison30.BACK,
        SpriteID.StandardHealth40.FRONT, SpriteID.StandardHealth40.BACK, SpriteID.StandardPoison40.FRONT, SpriteID.StandardPoison40.BACK,
        SpriteID.StandardHealth50.FRONT, SpriteID.StandardHealth50.BACK, SpriteID.StandardPoison50.FRONT, SpriteID.StandardPoison50.BACK,
        SpriteID.StandardHealth60.FRONT, SpriteID.StandardHealth60.BACK, SpriteID.StandardPoison60.FRONT, SpriteID.StandardPoison60.BACK,
        SpriteID.StandardHealth70.FRONT, SpriteID.StandardHealth70.BACK, SpriteID.StandardPoison70.FRONT, SpriteID.StandardPoison70.BACK,
        SpriteID.StandardHealth80.FRONT, SpriteID.StandardHealth80.BACK, SpriteID.StandardPoison80.FRONT, SpriteID.StandardPoison80.BACK,
        SpriteID.StandardHealth90.FRONT, SpriteID.StandardHealth90.BACK, SpriteID.StandardPoison90.FRONT, SpriteID.StandardPoison90.BACK,
        SpriteID.StandardHealth100.FRONT, SpriteID.StandardHealth100.BACK, SpriteID.StandardPoison100.FRONT, SpriteID.StandardPoison100.BACK,
        SpriteID.StandardHealth120.FRONT, SpriteID.StandardHealth120.BACK, SpriteID.StandardPoison120.FRONT, SpriteID.StandardPoison120.BACK,
        SpriteID.StandardHealth140.FRONT, SpriteID.StandardHealth140.BACK, SpriteID.StandardPoison140.FRONT, SpriteID.StandardPoison140.BACK,
        SpriteID.StandardHealth160.FRONT, SpriteID.StandardHealth160.BACK, SpriteID.StandardPoison160.FRONT, SpriteID.StandardPoison160.BACK,
        SpriteID.HeadbarBlood30.FRONT, SpriteID.HeadbarBlood30.BACK, SpriteID.HeadbarBlood90.FRONT, SpriteID.HeadbarBlood90.BACK,
        SpriteID.HeadbarBlood120.FRONT, SpriteID.HeadbarBlood120.BACK, SpriteID.HeadbarIce90.FRONT, SpriteID.HeadbarIce90.BACK,
        SpriteID.HeadbarIce120.FRONT, SpriteID.HeadbarIce120.BACK, SpriteID.HeadbarHeat90.FRONT, SpriteID.HeadbarHeat90.BACK,
        SpriteID.HeadbarHeat120.FRONT, SpriteID.HeadbarHeat120.BACK,
        SpriteID.HeadbarShootingStar50.FRONT, SpriteID.HeadbarShootingStar50.BACK};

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
