package com.immersiveui;

import java.awt.Color;
import java.util.Arrays;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.util.Text;

/** The player's own effects, from the counters, messages and spell graphics the game sends to the client. */
final class StatusEffects
{
    static final int INACTIVE = -2, UNTIMED = -1;
    // Poison and venom hit at this interval.
    private static final int POISON_TICKS = 30;
    private static final int VENOM = 1_000_000;
    // The game keeps counting for this long after a teleblock ends, while a new one cannot land.
    private static final int TELEBLOCK_COOLDOWN = 100;

    // A new freeze cannot land for this long after one runs out.
    private static final int FREEZE_IMMUNITY_TICKS = 5;
    // Sever, the dragon scimitar special attack, blocks protection prayers for five seconds.
    private static final int PRAYER_LOCK_TICKS = 8;

    // Corruption drains prayer at this interval, or twice as fast from a caster with Mark of Darkness.
    private static final int DRAIN_TICKS = 10, FAST_DRAIN_TICKS = 5;

    static final int NO_BADGE = -1;
    // The shield from the hitsplat for damage to a target's shield.
    private static final int SHIELD = SpriteID.Hitmark._6;

    /** Effects that share a setting. */
    enum Group { FREEZE, IMMUNITY, TELEBLOCK, PRAYER_LOCK, CORRUPTION, POISON, BURN }

    // Restrictions come first, then damage.
    enum Effect
    {
        FREEZE(Group.FREEZE, SpriteID.Magicon2.ICE_BARRAGE, NO_BADGE, 0x9ad4f0),
        FREEZE_IMMUNITY(Group.IMMUNITY, SpriteID.Magicon2.ICE_BARRAGE, SHIELD, 0xd8dde2),
        TELEBLOCK(Group.TELEBLOCK, SpriteID.Magicon2.TELE_BLOCK, NO_BADGE, 0xc58be0),
        TELEBLOCK_IMMUNITY(Group.IMMUNITY, SpriteID.Magicon2.TELE_BLOCK, SHIELD, 0xa9a2b0),
        PRAYER_LOCK(Group.PRAYER_LOCK, SpriteID.Prayeron.PROTECT_FROM_MELEE, SpriteID.Bankbuttons.PLACEHOLDERS_LOCK, 0xe58a8a),
        CORRUPTION(Group.CORRUPTION, SpriteID.MagicNecroOn.GREATER_CORRUPTION, NO_BADGE, 0xc080d8),
        POISON(Group.POISON, SpriteID.Hitmark.HITSPLAT_GREEN_POISON, NO_BADGE, 0x4fc04f),
        VENOM(Group.POISON, SpriteID.Hitmark.HITSPLAT_DARK_GREEN_VENOM, NO_BADGE, 0x3f9a78),
        DISEASE(Group.POISON, SpriteID.Hitmark._3, NO_BADGE, 0xd0a53a),
        BURN(Group.BURN, SpriteID.Hitmark.BURN_DAMAGE, NO_BADGE, 0xf08a3c);

        final Group group;
        final int icon, badge;
        final Color colour;

        Effect(Group group, int icon, int badge, int colour)
        {
            this.group = group;
            this.icon = icon;
            this.badge = badge;
            this.colour = new Color(colour);
        }
    }

    private static final int POISON_VALUE = 0, TELEBLOCK = 1, BURN_TOTAL = 2, BURN_HIT = 3, DRAINS_DONE = 4, DRAINS = 5,
        DRAIN_BASE = 6;
    // The varbit behind each counter above. Poison is a varp.
    private static final int[] VARBITS = {-1, VarbitID.TELEBLOCK_CYCLES,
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
        for (int i = TELEBLOCK; i < VARBITS.length; i++) update(i, client.getVarbitValue(VARBITS[i]));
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
                return countdown(TELEBLOCK, values[TELEBLOCK] - TELEBLOCK_COOLDOWN);
            case TELEBLOCK_IMMUNITY:
                return values[TELEBLOCK] <= TELEBLOCK_COOLDOWN ? countdown(TELEBLOCK, values[TELEBLOCK]) : INACTIVE;
            case PRAYER_LOCK:
                return prayerLockUntil > tick ? prayerLockUntil - tick : INACTIVE;
            default:
                return INACTIVE;
        }
    }

    boolean active(Effect effect)
    {
        return remaining(effect) != INACTIVE;
    }

    /** The sprite to draw. A freeze and the immunity after it use the icon of the spell. */
    int icon(Effect effect)
    {
        return effect == Effect.FREEZE || effect == Effect.FREEZE_IMMUNITY ? freezeIcon : effect.icon;
    }

    /** Stamina only colours the run energy bar. */
    boolean stamina()
    {
        return stamina;
    }

    private int nextHit()
    {
        return hitKnown ? POISON_TICKS - elapsed(POISON_VALUE) % POISON_TICKS : UNTIMED;
    }

    // Fill in the ticks since the counter last changed.
    private int countdown(int index, int ticks)
    {
        return ticks <= 0 ? INACTIVE : Math.max(0, ticks - elapsed(index));
    }

    private int elapsed(int index)
    {
        return Math.max(0, tick - changed[index]);
    }
}
