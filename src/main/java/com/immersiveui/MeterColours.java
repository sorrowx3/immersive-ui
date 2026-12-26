package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.Meter;
import com.immersiveui.StatusEffects.Effect;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.WeakHashMap;
import net.runelite.api.Client;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/** One colour for each stat, shared by the side panel bars and the overhead bars. */
final class MeterColours
{
    // The game's own orbs. A setting with one of these follows the orb, and so a resource pack.
    static final Color HITPOINTS = new Color(0x980502), PRAYER = new Color(0x3b2b58), RUN = new Color(0x919185),
        SPECIAL = new Color(0x279cb9);
    // The game only turns the run icon orange, and the bars have no icons.
    private static final Color STAMINA = new Color(0xc8691e);

    private final Client client;
    private final ImmersiveUIConfig config;
    private final StatusEffects effects;
    private final GameSprites sprites;
    private final Map<BufferedImage, Color> colours = new WeakHashMap<>();

    MeterColours(Client client, ImmersiveUIConfig config, StatusEffects effects, GameSprites sprites)
    {
        this.client = client;
        this.config = config;
        this.effects = effects;
        this.sprites = sprites;
    }

    /** The colour of one of the player's own bars right now. */
    Color of(Meter meter)
    {
        boolean states = config.characterStates();
        switch (meter)
        {
            case HITPOINTS:
                if (states && effects.active(Effect.VENOM)) return colour(SpriteID.OrbFiller.HITPOINTS_VENOM, 0x1c4530);
                if (states && effects.active(Effect.POISON)) return colour(SpriteID.OrbFiller.HITPOINTS_POISON, 0x13aa00);
                if (states && effects.active(Effect.DISEASE)) return colour(SpriteID.OrbFiller.HITPOINTS_DISEASE, 0xc5b54f);
                return hitpoints();
            case PRAYER:
                return states && praying() ? colour(SpriteID.OrbFiller.PRAYER_ACTIVATED, 0x6a69a5)
                    : colour(config.prayerColor(), SpriteID.OrbFiller.PRAYER, PRAYER);
            case RUN:
                if (states && effects.stamina()) return STAMINA;
                return states && client.getVarpValue(VarPlayerID.OPTION_RUN) == 1
                    ? colour(SpriteID.OrbFiller.RUN_ACTIVATED, 0xd2aa00)
                    : colour(config.runColor(), SpriteID.OrbFiller.RUN, RUN);
            default:
                return states && client.getVarpValue(VarPlayerID.SA_ATTACK) == 1
                    ? colour(SpriteID.OrbFiller.SPECIAL_ACTIVATED, 0x97a5a9)
                    : colour(config.specialColor(), SpriteID.OrbFiller.SPECIAL, SPECIAL);
        }
    }

    /** Hitpoints without poison, venom or disease, for the bars over everyone else. */
    Color hitpoints()
    {
        return colour(config.hpColor(), SpriteID.OrbFiller.HITPOINTS, HITPOINTS);
    }

    boolean praying()
    {
        return client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE) != 0
            || client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE_RUINOUS) != 0;
    }

    private Color colour(Color chosen, int id, Color usual)
    {
        return chosen == null || chosen.equals(usual) ? colour(id, usual.getRGB()) : chosen;
    }

    // The fallbacks are the colours of the game's own orbs.
    private Color colour(int id, int fallback)
    {
        BufferedImage sprite = sprites.get(id);
        return sprite == null ? new Color(fallback) : colours.computeIfAbsent(sprite, StatusCells::meterColour);
    }
}
