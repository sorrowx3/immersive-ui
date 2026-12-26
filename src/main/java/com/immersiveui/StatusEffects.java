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

    // A new freeze cannot land for this long after one runs out.
    private static final int FREEZE_IMMUNITY_TICKS = 5;
    // Sever, the dragon scimitar special attack, blocks protection prayers for five seconds.
    private static final int PRAYER_LOCK_TICKS = 8;

    // Corruption drains prayer at this interval, or twice as fast from a caster with Mark of Darkness.
    private static final int DRAIN_TICKS = 10, FAST_DRAIN_TICKS = 5;

    /** Effects that share a setting. */
    enum Group { FREEZE, IMMUNITY, TELEBLOCK, PRAYER_LOCK, CORRUPTION, POISON, BURN, ANTIPOISON, ANTIFIRE, STAMINA, DIVINE, REGENERATION }

    // Restrictions come first, then damage, then potions.
    enum Effect
    {
        FREEZE(Group.FREEZE, false, SpriteID.Magicon2.ICE_BARRAGE, 0x9ad4f0),
        FREEZE_IMMUNITY(Group.IMMUNITY, false, SpriteID.COMBAT_SHIELD, 0xd8dde2),
        TELEBLOCK(Group.TELEBLOCK, false, SpriteID.Magicon2.TELE_BLOCK, 0xc58be0),
        TELEBLOCK_IMMUNITY(Group.IMMUNITY, false, SpriteID.Magicoff2.TELE_BLOCK, 0xa9a2b0),
        PRAYER_LOCK(Group.PRAYER_LOCK, false, SpriteID.Prayeroff.PROTECT_FROM_MELEE_DISABLED, 0xe58a8a),
        CORRUPTION(Group.CORRUPTION, false, SpriteID.MagicNecroOn.GREATER_CORRUPTION, 0xc080d8),
        POISON(Group.POISON, false, SpriteID.Hitmark.HITSPLAT_GREEN_POISON, 0x4fc04f),
        VENOM(Group.POISON, false, SpriteID.Hitmark.HITSPLAT_DARK_GREEN_VENOM, 0x3f9a78),
        DISEASE(Group.POISON, false, SpriteID.OrbIcon.HITPOINTS, 0xd0a53a),
        BURN(Group.BURN, false, SpriteID.Hitmark.BURN_DAMAGE, 0xf08a3c),
        ANTIPOISON(Group.ANTIPOISON, true, ItemID._4DOSEANTIPOISON, 0x9fdc6a),
        ANTIVENOM(Group.ANTIPOISON, true, ItemID.ANTIVENOM4, 0x7fc8b0),
        ANTIFIRE(Group.ANTIFIRE, true, ItemID._4DOSE1ANTIDRAGON, 0xc99af0),
        SUPER_ANTIFIRE(Group.ANTIFIRE, true, ItemID._4DOSE3ANTIDRAGON, 0xf08ac0),
        STAMINA(Group.STAMINA, true, ItemID._4DOSESTAMINA, 0xe09a5a),
        DIVINE_COMBAT(Group.DIVINE, true, ItemID._4DOSEDIVINECOMBAT, 0x8fc46a),
        DIVINE_BASTION(Group.DIVINE, true, ItemID._4DOSEDIVINEBASTION, 0xe0a070),
        DIVINE_BATTLEMAGE(Group.DIVINE, true, ItemID._4DOSEDIVINEBATTLEMAGE, 0xb79af0),
        DIVINE_ATTACK(Group.DIVINE, true, ItemID._4DOSEDIVINEATTACK, 0x7fb0f0),
        DIVINE_STRENGTH(Group.DIVINE, true, ItemID._4DOSEDIVINESTRENGTH, 0xf0f0f0),
        DIVINE_DEFENCE(Group.DIVINE, true, ItemID._4DOSEDIVINEDEFENCE, 0xe0d070),
        DIVINE_RANGING(Group.DIVINE, true, ItemID._4DOSEDIVINERANGE, 0x7fd0e0),
        DIVINE_MAGIC(Group.DIVINE, true, ItemID._4DOSEDIVINEMAGIC, 0xe0b8a0),
        PRAYER_REGENERATION(Group.REGENERATION, true, ItemID._4DOSE1PRAYER_REGENERATION, 0x70e0c8),
        MENAPHITE_REMEDY(Group.REGENERATION, true, ItemID._4DOSESTATRENEWAL, 0xe0a0b8);

        final Group group;
        final boolean item;
        final int icon;
        final Color colour;

        Effect(Group group, boolean item, int icon, int colour)
        {
            this.group = group;
            this.item = item;
            this.icon = icon;
            this.colour = new Color(colour);
        }
    }

    private static final int POISON_VALUE = 0, STAMINA = 1, ANTIFIRE = 2, SUPER = 3, TELEBLOCK = 4, COMBAT = 5, BASTION = 6,
        BATTLEMAGE = 7, ATTACK = 8, STRENGTH = 9, DEFENCE = 10, RANGING = 11, MAGIC = 12, PRAYER = 13, REMEDY = 14,
        BURN_TOTAL = 15, BURN_HIT = 16, DRAINS_DONE = 17, DRAINS = 18, DRAIN_BASE = 19;
    // The varbit behind each counter above. Poison is a varp.
    private static final int[] VARBITS = {-1, VarbitID.STAMINA_DURATION, VarbitID.ANTIFIRE_POTION, VarbitID.SUPER_ANTIFIRE_POTION,
        VarbitID.TELEBLOCK_CYCLES, VarbitID.DIVINECOMBAT_POTION_TIME, VarbitID.DIVINEBASTION_POTION_TIME,
        VarbitID.DIVINEBATTLEMAGE_POTION_TIME, VarbitID.DIVINEATTACK_POTION_TIME, VarbitID.DIVINESTRENGTH_POTION_TIME,
        VarbitID.DIVINEDEFENCE_POTION_TIME, VarbitID.DIVINERANGE_POTION_TIME, VarbitID.DIVINEMAGIC_POTION_TIME,
        VarbitID.PRAYER_REGENERATION_POTION_TIMER, VarbitID.STATRENEWAL_POTION_TIMER,
        VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL, VarbitID.PLAYER_OWN_BURN_DAMAGE_HITSPLAT_SIZE,
        VarbitID.CORRUPTION_CURRENT_ITERATIONS, VarbitID.CORRUPTION_TARGET_ITERATIONS, VarbitID.CORRUPTION_BASE_DAMAGE};
    private final int[] values = new int[VARBITS.length];
    private final int[] changed = new int[VARBITS.length];
    private boolean sampled, hitKnown, stamina, disease;
    private int tick;
    private int frozenAt = -1, frozenUntil = -FREEZE_IMMUNITY_TICKS, freezeIcon, iceAt = -1, iceTicks, iceIcon, prayerLockUntil = -1;
    private int drainedAt = -1, drainInterval = DRAIN_TICKS;
    private WorldPoint location;

    void reset()
    {
        sampled = hitKnown = stamina = disease = false;
        Arrays.fill(values, 0);
        drainedAt = -1;
        death();
        location = null;
    }

    /** The game clears its own counters. These timers need clearing here. */
    void death()
    {
        frozenAt = iceAt = prayerLockUntil = -1;
        frozenUntil = -FREEZE_IMMUNITY_TICKS;
    }

    /** The message confirms an ice spell froze the player. Its graphic alone also appears during freeze immunity. */
    void message(Client client, ChatMessage event)
    {
        ChatMessageType type = event.getType();
        if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM) return;
        String text = Text.removeTags(event.getMessage());
        int now = client.getTickCount();
        if (text.contains("protection prayers have been disabled"))
        {
            tick = now;
            prayerLockUntil = now + PRAYER_LOCK_TICKS;
        }
        if (!"You have been frozen!".equals(text) || now < frozenUntil) return;
        if (iceAt == now) freeze(now, iceTicks, iceIcon);
        else freeze(now, 32, Effect.FREEZE.icon);
    }

    void graphic(Client client, Player player)
    {
        int now = client.getTickCount();
        // Spells on the standard spellbook hold the player without a message.
        if (player.hasSpotAnim(181)) bind(now, 8, SpriteID.Magicon2.BIND);
        else if (player.hasSpotAnim(180)) bind(now, 16, SpriteID.Magicon2.SNARE);
        else if (player.hasSpotAnim(179)) bind(now, 24, SpriteID.Magicon2.ENTANGLE);
        else if (player.hasSpotAnim(361)) ice(now, 8, SpriteID.Magicon2.ICE_RUSH);
        else if (player.hasSpotAnim(363)) ice(now, 16, SpriteID.Magicon2.ICE_BURST);
        else if (player.hasSpotAnim(367)) ice(now, 24, SpriteID.Magicon2.ICE_BLITZ);
        else if (player.hasSpotAnim(369)) ice(now, 32, SpriteID.Magicon2.ICE_BARRAGE);
    }

    // A second spell cannot extend the first or land during the immunity after it.
    private void bind(int now, int ticks, int icon)
    {
        if (now >= frozenUntil + FREEZE_IMMUNITY_TICKS) freeze(now, ticks, icon);
    }

    // The message and graphic share a tick but can arrive in either order.
    private void ice(int now, int ticks, int icon)
    {
        iceAt = now;
        iceTicks = ticks;
        iceIcon = icon;
        if (frozenAt == now) freeze(now, ticks, icon);
    }

    private void freeze(int now, int ticks, int icon)
    {
        tick = frozenAt = now;
        frozenUntil = now + ticks;
        freezeIcon = icon;
    }

    void sample(Client client)
    {
        tick = client.getTickCount();
        Player player = client.getLocalPlayer();
        WorldPoint current = player == null ? null : player.getWorldLocation();
        // Moving means the freeze ended early, which gives no immunity.
        if (tick != frozenAt && tick < frozenUntil && current != null && !current.equals(location))
            frozenUntil = -FREEZE_IMMUNITY_TICKS;
        location = current;
        int before = values[POISON_VALUE];
        update(POISON_VALUE, client.getVarpValue(VarPlayerID.POISON));
        int poison = values[POISON_VALUE];
        // The time of the last hit is unknown when logging in while poisoned.
        if (sampled && poison != before) hitKnown = true;
        int done = values[DRAINS_DONE];
        boolean corrupted = corrupted();
        for (int i = STAMINA; i < VARBITS.length; i++) update(i, client.getVarbitValue(VARBITS[i]));
        trackDrains(corrupted, done);
        stamina = client.getVarbitValue(VarbitID.STAMINA_ACTIVE) == 1;
        disease = client.getVarpValue(VarPlayerID.DISEASE) > 0;
        sampled = true;
    }

    // The time of the last drain is unknown when logging in while corrupted.
    private void trackDrains(boolean corrupted, int done)
    {
        if (!corrupted()) drainedAt = -1;
        else if (sampled && (!corrupted || values[DRAINS_DONE] < done))
        {
            drainedAt = tick;
            drainInterval = DRAIN_TICKS;
        }
        else if (sampled && values[DRAINS_DONE] > done)
        {
            // Allow for a tick or two of drift around the faster interval.
            if (drainedAt >= 0) drainInterval = tick - drainedAt <= FAST_DRAIN_TICKS + 2 ? FAST_DRAIN_TICKS : DRAIN_TICKS;
            drainedAt = tick;
        }
    }

    private boolean corrupted()
    {
        return values[DRAINS_DONE] < values[DRAINS];
    }

    /** Ticks until corruption next drains prayer. Only valid while its remaining time is known. */
    int nextDrain()
    {
        return Math.max(0, drainedAt + drainInterval - tick);
    }

    /** Prayer points the next drain takes. Each drain takes the base amount more than the one before. */
    int drain()
    {
        return values[DRAIN_BASE] * (values[DRAINS_DONE] + 1);
    }

    int burnTotal()
    {
        return values[BURN_TOTAL];
    }

    int burnHit()
    {
        return values[BURN_HIT];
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
            case FREEZE_IMMUNITY:
                int immune = frozenUntil + FREEZE_IMMUNITY_TICKS - tick;
                return tick >= frozenUntil && immune > 0 ? immune : INACTIVE;
            case CORRUPTION:
                if (!corrupted()) return INACTIVE;
                return drainedAt < 0 ? UNTIMED
                    : nextDrain() + (values[DRAINS] - values[DRAINS_DONE] - 1) * drainInterval;
            case BURN:
                return values[BURN_TOTAL] > 0 ? UNTIMED : INACTIVE;
            case POISON:
                return poison > 0 && poison < VENOM ? nextHit() : INACTIVE;
            case VENOM:
                return poison >= VENOM ? nextHit() : INACTIVE;
            case DISEASE:
                return disease ? UNTIMED : INACTIVE;
            case TELEBLOCK:
                return countdown(TELEBLOCK, values[TELEBLOCK] - TELEBLOCK_COOLDOWN, 1);
            case TELEBLOCK_IMMUNITY:
                return values[TELEBLOCK] <= TELEBLOCK_COOLDOWN ? countdown(TELEBLOCK, values[TELEBLOCK], 1) : INACTIVE;
            case PRAYER_LOCK:
                return prayerLockUntil > tick ? prayerLockUntil - tick : INACTIVE;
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
            case DIVINE_COMBAT:
                return countdown(COMBAT, values[COMBAT], 1);
            case DIVINE_BASTION:
                return countdown(BASTION, values[BASTION], 1);
            case DIVINE_BATTLEMAGE:
                return countdown(BATTLEMAGE, values[BATTLEMAGE], 1);
            case DIVINE_ATTACK:
                return divine(ATTACK, COMBAT);
            case DIVINE_STRENGTH:
                return divine(STRENGTH, COMBAT);
            case DIVINE_DEFENCE:
                return divine(DEFENCE, COMBAT, BASTION, BATTLEMAGE);
            case DIVINE_RANGING:
                return divine(RANGING, BASTION);
            case DIVINE_MAGIC:
                return divine(MAGIC, BATTLEMAGE);
            case PRAYER_REGENERATION:
                return countdown(PRAYER, values[PRAYER], 12);
            case MENAPHITE_REMEDY:
                return countdown(REMEDY, values[REMEDY], 25);
            default:
                return INACTIVE;
        }
    }

    boolean active(Effect effect)
    {
        return remaining(effect) != INACTIVE;
    }

    /** The sprite or item to draw. A freeze uses the icon of the spell that caused it. */
    int icon(Effect effect)
    {
        return effect == Effect.FREEZE ? freezeIcon : effect.icon;
    }

    private int nextHit()
    {
        return hitKnown ? POISON_TICKS - elapsed(POISON_VALUE) % POISON_TICKS : UNTIMED;
    }

    // A combined potion also runs the counters of its single potions. Show those only when they outlast it.
    private int divine(int index, int... combined)
    {
        for (int other : combined) if (values[index] <= values[other]) return INACTIVE;
        return countdown(index, values[index], 1);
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
