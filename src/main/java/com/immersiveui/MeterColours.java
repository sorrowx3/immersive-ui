package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.Meter;
import com.immersiveui.StatusEffects.Effect;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.WeakHashMap;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID.Orbs;
import net.runelite.api.gameval.SpriteID.OrbFiller;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;

/** One colour for each stat, shared by the orb cells, the side panel bars and the overhead bars. */
final class MeterColours
{
    // Muted versions of the game's orb colours, to sit beside the stone panels.
    // A setting with one of these follows a resource pack that has its own orbs.
    static final Color HITPOINTS = new Color(0x741f1a), PRAYER = new Color(0x40345a), RUN = new Color(0x6b581f),
        SPECIAL = new Color(0x2f5663);
    private static final Color VENOM = new Color(0x1f4a38), POISON = new Color(0x3d6b2a), DISEASE = new Color(0x857838),
        STAMINA = new Color(0x8f5426);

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

    /** The colour of one of the player's own meters right now. */
    Color of(Meter meter)
    {
        boolean states = config.characterStates();
        switch (meter)
        {
            case HITPOINTS:
                if (states && effects.active(Effect.VENOM)) return poison(OrbFiller.HITPOINTS_VENOM, VENOM);
                if (states && effects.active(Effect.POISON)) return poison(OrbFiller.HITPOINTS_POISON, POISON);
                if (states && effects.active(Effect.DISEASE)) return poison(OrbFiller.HITPOINTS_DISEASE, DISEASE);
                return hitpoints();
            case PRAYER:
                return colour(config.prayerColor(), PRAYER, Orbs.PRAYER_INDICATOR, OrbFiller.PRAYER,
                    OrbFiller.PRAYER_ACTIVATED, states && praying());
            case RUN:
                if (states && effects.stamina()) return STAMINA;
                return colour(config.runColor(), RUN, Orbs.RUNENERGY_INDICATOR, OrbFiller.RUN,
                    OrbFiller.RUN_ACTIVATED, states && client.getVarpValue(VarPlayerID.OPTION_RUN) == 1);
            default:
                Color special = colour(config.specialColor(), SPECIAL, Orbs.SPECENERGY_INDICATOR, OrbFiller.SPECIAL,
                    OrbFiller.SPECIAL_ACTIVATED, states && client.getVarpValue(VarPlayerID.SA_ATTACK) == 1);
                return states && noSpecial() ? darker(special) : special;
        }
    }

    /** Hitpoints without poison, venom or disease, for the bars over everyone else. */
    Color hitpoints()
    {
        return colour(config.hpColor(), HITPOINTS, Orbs.HEALTH_INDICATOR, OrbFiller.HITPOINTS, -1, false);
    }

    boolean praying()
    {
        return client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE) != 0
            || client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE_RUINOUS) != 0;
    }

    // The game gives the special attack orb the grey run fill while your weapon has no special attack.
    private boolean noSpecial()
    {
        Widget orb = client.getWidget(Orbs.SPECENERGY_INDICATOR);
        return orb != null && orb.getSpriteId() == OrbFiller.RUN;
    }

    private Color poison(int id, Color usual)
    {
        Color pack = pack(Orbs.HEALTH_EXTRAPOISONHALF_CONTENTS, id);
        return pack == null ? usual : pack;
    }

    private Color colour(Color chosen, Color usual, int widget, int id, int activeId, boolean active)
    {
        Color colour = chosen == null ? usual : chosen;
        if (colour.equals(usual))
        {
            Color pack = active ? pack(widget, activeId) : null;
            if (pack != null) return pack;
            pack = pack(widget, id);
            if (pack != null) colour = pack;
        }
        return active ? lighter(colour) : colour;
    }

    // Null unless a resource pack replaces the orb.
    private Color pack(int widget, int id)
    {
        BufferedImage sprite = sprites.pack(widget, id);
        return sprite == null ? null : colours.computeIfAbsent(sprite, StatusCells::meterColour);
    }

    // Brightens first, so muted colours do not turn pale.
    private static Color lighter(Color c)
    {
        return new Color(lighter(c.getRed()), lighter(c.getGreen()), lighter(c.getBlue()), c.getAlpha());
    }

    private static int lighter(int part)
    {
        int bright = Math.min(255, part * 6 / 5);
        return bright + (255 - bright) / 10;
    }

    private static Color darker(Color c)
    {
        return new Color(c.getRed() * 7 / 10, c.getGreen() * 7 / 10, c.getBlue() * 7 / 10, c.getAlpha());
    }
}
