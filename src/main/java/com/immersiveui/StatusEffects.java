package com.immersiveui;

import java.awt.Color;
import java.util.Arrays;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.util.Text;

/** The player's own effects, from the counters, messages and spell graphics the game sends to the client. */
final class StatusEffects
{
    static final int INACTIVE = -2, UNTIMED = -1;
    // Poison and venom hit at this interval, and one step of protection lasts as long.
    private static final int POISON_TICKS = 30;
    private static final int VENOM = 1_000_000;
    // Lower values mean immunity to venom as well as poison.
    private static final int VENOM_IMMUNITY = -38;
    // The game keeps counting for this long after a teleblock ends, while a new one cannot land.
    private static final int TELEBLOCK_COOLDOWN = 100;

    enum Effect
    {
        FREEZE(false, SpriteID.Magicon2.ICE_BARRAGE, new Color(0x9ad4f0)),
        POISON(false, SpriteID.Hitmark.HITSPLAT_GREEN_POISON, new Color(0x4fc04f)),
        VENOM(false, SpriteID.Hitmark.HITSPLAT_DARK_GREEN_VENOM, new Color(0x3f9a78)),
        DISEASE(false, SpriteID.OrbIcon.HITPOINTS, new Color(0xd0a53a)),
        TELEBLOCK(false, SpriteID.Magicon2.TELE_BLOCK, new Color(0xc58be0)),
        STAMINA(true, ItemID._4DOSESTAMINA, new Color(0xe09a5a)),
        ANTIFIRE(true, ItemID._4DOSE1ANTIDRAGON, new Color(0xc99af0)),
        SUPER_ANTIFIRE(true, ItemID._4DOSE3ANTIDRAGON, new Color(0xf08ac0)),
        ANTIPOISON(true, ItemID._4DOSEANTIPOISON, new Color(0x9fdc6a)),
        ANTIVENOM(true, ItemID.ANTIVENOM4, new Color(0x7fc8b0));

        final boolean item;
        final int icon;
        final Color colour;

        Effect(boolean item, int icon, Color colour)
        {
            this.item = item;
            this.icon = icon;
            this.colour = colour;
        }
    }

    private static final int POISON_VALUE = 0, STAMINA = 1, ANTIFIRE = 2, SUPER = 3, TELEBLOCK = 4;
    private final int[] values = new int[5];
    private final int[] changed = new int[5];
    private boolean sampled, hitKnown, stamina, disease;
    private int tick;
    private int frozenAt = -1, frozenUntil = -1, iceAt = -1, iceTicks;
    private WorldPoint location;

    void reset()
    {
        sampled = hitKnown = stamina = disease = false;
        Arrays.fill(values, 0);
        frozenAt = frozenUntil = iceAt = -1;
        location = null;
    }

    /** The message confirms an ice spell froze the player. Its graphic alone also appears during freeze immunity. */
    void message(Client client, ChatMessage event)
    {
        ChatMessageType type = event.getType();
        if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM
            || !"You have been frozen!".equals(Text.removeTags(event.getMessage()))) return;
        int now = client.getTickCount();
        freeze(now, iceAt == now ? iceTicks : 32);
    }

    void graphic(Client client, Player player)
    {
        int now = client.getTickCount();
        // Spells on the standard spellbook hold the player without a message.
        if (player.hasSpotAnim(181)) bind(now, 8); // Bind
        else if (player.hasSpotAnim(180)) bind(now, 16); // Snare
        else if (player.hasSpotAnim(179)) bind(now, 24); // Entangle
        else if (player.hasSpotAnim(361)) ice(now, 8); // Ice Rush
        else if (player.hasSpotAnim(363)) ice(now, 16); // Ice Burst
        else if (player.hasSpotAnim(367)) ice(now, 24); // Ice Blitz
        else if (player.hasSpotAnim(369)) ice(now, 32); // Ice Barrage
    }

    // A second spell cannot extend the first.
    private void bind(int now, int ticks)
    {
        if (now >= frozenUntil) freeze(now, ticks);
    }

    // The message and graphic share a tick but can arrive in either order.
    private void ice(int now, int ticks)
    {
        iceAt = now;
        iceTicks = ticks;
        if (frozenAt == now) freeze(now, ticks);
    }

    private void freeze(int now, int ticks)
    {
        tick = frozenAt = now;
        frozenUntil = now + ticks;
    }

    void sample(Client client)
    {
        tick = client.getTickCount();
        Player player = client.getLocalPlayer();
        WorldPoint current = player == null ? null : player.getWorldLocation();
        // Moving means the freeze ended early.
        if (tick != frozenAt && current != null && !current.equals(location)) frozenUntil = -1;
        location = current;
        int before = values[POISON_VALUE];
        update(POISON_VALUE, client.getVarpValue(VarPlayerID.POISON));
        int poison = values[POISON_VALUE];
        // The time of the last hit is unknown when logging in while poisoned.
        if (sampled && poison != before) hitKnown = true;
        update(STAMINA, client.getVarbitValue(VarbitID.STAMINA_DURATION));
        update(ANTIFIRE, client.getVarbitValue(VarbitID.ANTIFIRE_POTION));
        update(SUPER, client.getVarbitValue(VarbitID.SUPER_ANTIFIRE_POTION));
        update(TELEBLOCK, client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES));
        stamina = client.getVarbitValue(VarbitID.STAMINA_ACTIVE) == 1;
        disease = client.getVarpValue(VarPlayerID.DISEASE) > 0;
        sampled = true;
    }

    private void update(int index, int value)
    {
        if (sampled && values[index] == value) return;
        values[index] = value;
        changed[index] = tick;
    }

    /** Game ticks left, UNTIMED for an active effect without a known end, or INACTIVE. */
    int remaining(Effect effect)
    {
        int poison = values[POISON_VALUE];
        switch (effect)
        {
            case FREEZE:
                return frozenUntil > tick ? frozenUntil - tick : INACTIVE;
            case POISON:
                return poison > 0 && poison < VENOM ? nextHit() : INACTIVE;
            case VENOM:
                return poison >= VENOM ? nextHit() : INACTIVE;
            case DISEASE:
                return disease ? UNTIMED : INACTIVE;
            case TELEBLOCK:
                return countdown(TELEBLOCK, values[TELEBLOCK] - TELEBLOCK_COOLDOWN, 1);
            case STAMINA:
                if (!stamina) return INACTIVE;
                return values[STAMINA] > 0 ? countdown(STAMINA, values[STAMINA], 10) : UNTIMED;
            case ANTIFIRE:
                return countdown(ANTIFIRE, values[ANTIFIRE], 30);
            case SUPER_ANTIFIRE:
                return countdown(SUPER, values[SUPER], 20);
            case ANTIPOISON:
                return poison >= VENOM_IMMUNITY ? countdown(POISON_VALUE, -poison, POISON_TICKS) : INACTIVE;
            case ANTIVENOM:
                return countdown(POISON_VALUE, VENOM_IMMUNITY - poison, POISON_TICKS);
            default:
                return INACTIVE;
        }
    }

    boolean active(Effect effect)
    {
        return remaining(effect) != INACTIVE;
    }

    private int nextHit()
    {
        return hitKnown ? POISON_TICKS - elapsed(POISON_VALUE) % POISON_TICKS : UNTIMED;
    }

    // Counters can drop once per step. Fill in the ticks since the last drop.
    private int countdown(int index, int steps, int length)
    {
        return steps <= 0 ? INACTIVE : Math.max(0, steps * length - elapsed(index));
    }

    private int elapsed(int index)
    {
        return Math.max(0, tick - changed[index]);
    }
}
