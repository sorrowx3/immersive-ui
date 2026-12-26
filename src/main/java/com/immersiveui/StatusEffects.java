package com.immersiveui;

import java.awt.Color;
import java.util.Arrays;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.util.Text;

/** The player's own effects, from the counters, messages and spell graphics the game sends to the client. */
final class StatusEffects
{
    static final int INACTIVE = -2, UNTIMED = -1;
    // Poison and venom hit at this interval.
    private static final int POISON_TICKS = 30;
    private static final int VENOM = 1_000_000, MAX_VENOM_DAMAGE = 20;
    // The game keeps counting for this long after a teleblock ends, while a new one cannot land.
    private static final int TELEBLOCK_COOLDOWN = 100;

    // A new freeze cannot land for this long after one runs out.
    private static final int FREEZE_IMMUNITY_TICKS = 5, GRASP_IMMUNITY_TICKS = 2;
    // No freeze lasts this long. A longer time is left over from another world's clock.
    private static final int MAX_FREEZE_TICKS = 100;
    // Sever, the dragon scimitar special attack, blocks protection prayers for five seconds.
    private static final int PRAYER_LOCK_TICKS = 8;

    // Corruption drains prayer at this interval, or twice as fast from a caster with Mark of Darkness.
    private static final int DRAIN_TICKS = 10, FAST_DRAIN_TICKS = 5;
    // Every active burn deals one damage at this interval.
    private static final int BURN_TICKS = 4;

    /** Effects that share a setting. */
    enum Group { FREEZE, IMMUNITY, TELEBLOCK, PRAYER_LOCK, CORRUPTION, POISON, BURN }

    // Restrictions come first, then damage. Damage uses the hitsplats, which are unnamed for disease and corruption.
    enum Effect
    {
        FREEZE(Group.FREEZE, SpriteID.Magicon2.ICE_BARRAGE, 0x9ad4f0),
        FREEZE_IMMUNITY(Group.IMMUNITY, SpriteID.Magicon2.ICE_BARRAGE, 0xd8dde2),
        TELEBLOCK(Group.TELEBLOCK, SpriteID.PvpwIcons._3, 0xc58be0),
        TELEBLOCK_IMMUNITY(Group.IMMUNITY, SpriteID.PvpwIcons._3, 0xa9a2b0),
        PRAYER_LOCK(Group.PRAYER_LOCK, SpriteID.Prayeron.PROTECT_FROM_MELEE, 0xe58a8a),
        CORRUPTION(Group.CORRUPTION, SpriteID.Hitmark._17, 0xc080d8),
        POISON(Group.POISON, SpriteID.Hitmark.HITSPLAT_GREEN_POISON, 0x4fc04f),
        VENOM(Group.POISON, SpriteID.Hitmark.HITSPLAT_DARK_GREEN_VENOM, 0x3f9a78),
        DISEASE(Group.POISON, SpriteID.Hitmark._3, 0xd0a53a),
        BURN(Group.BURN, SpriteID.Hitmark.BURN_DAMAGE, 0xf08a3c);

        final Group group;
        final int icon;
        final Color colour;

        Effect(Group group, int icon, int colour)
        {
            this.group = group;
            this.icon = icon;
            this.colour = new Color(colour);
        }
    }

    private static final int POISON_VALUE = 0, TELEBLOCK = 1, BURN_TOTAL = 2, DRAINS_DONE = 3, DRAINS = 4, BURNS = 5, DRAIN_BASE = 6;
    // The varbit behind each counter above. Poison is a varp.
    private static final int[] VARBITS = {-1, VarbitID.TELEBLOCK_CYCLES,
        VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL,
        VarbitID.CORRUPTION_CURRENT_ITERATIONS, VarbitID.CORRUPTION_TARGET_ITERATIONS,
        VarbitID.PLAYER_OWN_BURN_DAMAGE_HITSPLAT_SIZE, VarbitID.CORRUPTION_BASE_DAMAGE};
    private final int[] values = new int[VARBITS.length];
    private final int[] changed = new int[VARBITS.length];
    private boolean sampled, hitKnown, stamina, disease;
    private int tick;
    private int frozenAt = -1, frozenUntil = -FREEZE_IMMUNITY_TICKS, prayerLockUntil = -1;
    private int immunityTicks = FREEZE_IMMUNITY_TICKS, hitAt = -1, hitTicks, hitImmunity, gameFreeze;
    private int drainedAt = -1, drainInterval = DRAIN_TICKS;
    // Hits left of the longest burn, or zero when unknown, and the tick of the last hit.
    private int burnHits, burnedAt;
    private WorldPoint location;

    void reset()
    {
        sampled = hitKnown = stamina = disease = false;
        Arrays.fill(values, 0);
        drainedAt = -1;
        burnHits = gameFreeze = 0;
        death();
        location = null;
    }

    /** The game clears its own counters. These timers need clearing here. */
    void death()
    {
        frozenAt = hitAt = prayerLockUntil = -1;
        frozenUntil = -FREEZE_IMMUNITY_TICKS;
    }

    /** The message confirms a hit froze the player. Its graphic alone also appears without a freeze. */
    void message(Client client, ChatMessage event)
    {
        ChatMessageType type = event.getType();
        if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM) return;
        String text = Text.removeTags(event.getMessage());
        int now = client.getTickCount();
        // Only from another player's dragon scimitar. The rules do not allow timers for boss mechanics.
        if (CombatTimer.pvp(client) && text.contains("protection prayers have been disabled"))
        {
            tick = now;
            prayerLockUntil = now + PRAYER_LOCK_TICKS;
        }
        if (!"You have been frozen!".equals(text) || now < frozenUntil) return;
        // Without a known graphic, assume the longest freeze.
        if (hitAt == now) freeze(now, hitTicks, hitImmunity);
        else freeze(now, 32, FREEZE_IMMUNITY_TICKS);
    }

    void graphic(Client client, Player player)
    {
        int now = client.getTickCount();
        // Spells on the standard spellbook hold the player without a message.
        if (player.hasSpotAnim(181)) bind(now, 8);
        else if (player.hasSpotAnim(180)) bind(now, 16);
        else if (player.hasSpotAnim(179)) bind(now, 24);
        else if (player.hasSpotAnim(361)) hit(now, 8, FREEZE_IMMUNITY_TICKS);
        else if (player.hasSpotAnim(363)) hit(now, 16, FREEZE_IMMUNITY_TICKS);
        else if (player.hasSpotAnim(367)) hit(now, 24, FREEZE_IMMUNITY_TICKS);
        else if (player.hasSpotAnim(369)) hit(now, 32, FREEZE_IMMUNITY_TICKS);
        // Ghostly, Skeletal and Undead Grasp.
        else if (player.hasSpotAnim(1857)) hit(now, 2, GRASP_IMMUNITY_TICKS);
        else if (player.hasSpotAnim(1860)) hit(now, 3, GRASP_IMMUNITY_TICKS);
        else if (player.hasSpotAnim(1863)) hit(now, 4, GRASP_IMMUNITY_TICKS);
        // The abyssal tentacle's special attack.
        else if (player.hasSpotAnim(341)) hit(now, 8, FREEZE_IMMUNITY_TICKS);
    }

    // A second spell cannot extend the first or land during the immunity after it.
    private void bind(int now, int ticks)
    {
        if (now >= frozenUntil + immunityTicks) freeze(now, ticks, FREEZE_IMMUNITY_TICKS);
    }

    // The message and graphic share a tick but can arrive in either order.
    private void hit(int now, int ticks, int immunity)
    {
        hitAt = now;
        hitTicks = ticks;
        hitImmunity = immunity;
        if (frozenAt == now) freeze(now, ticks, immunity);
    }

    private void freeze(int now, int ticks, int immunity)
    {
        immunityTicks = immunity;
        tick = frozenAt = now;
        frozenUntil = now + ticks;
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
        gameFreeze(client);
        int before = values[POISON_VALUE];
        update(POISON_VALUE, client.getVarpValue(VarPlayerID.POISON));
        int poison = values[POISON_VALUE];
        // The time of the last hit is unknown when logging in while poisoned.
        if (sampled && poison != before) hitKnown = true;
        int done = values[DRAINS_DONE];
        int burn = values[BURN_TOTAL];
        boolean corrupted = corrupted();
        for (int i = TELEBLOCK; i < VARBITS.length; i++) update(i, client.getVarbitValue(VARBITS[i]));
        trackDrains(corrupted, done);
        trackBurn(burn);
        stamina = client.getVarbitValue(VarbitID.STAMINA_ACTIVE) == 1;
        disease = client.getVarpValue(VarPlayerID.DISEASE) > 0;
        sampled = true;
    }

    /**
     * The client keeps the end of a freeze for the game's own buff bar, even while the bar is hidden. It replaces the
     * standard length. Only a new end counts, because the old one stays in place after a freeze ends early.
     */
    private void gameFreeze(Client client)
    {
        int end = client.getVarcIntValue(VarClientID.BUFF_PLAYER_FROZEN_TIME);
        if (end == gameFreeze) return;
        gameFreeze = end;
        int left = end - client.getVarpValue(VarPlayerID.MAP_CLOCK);
        if (left > 0 && left <= MAX_FREEZE_TICKS) freeze(tick, left, frozenUntil > tick ? immunityTicks : FREEZE_IMMUNITY_TICKS);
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

    // Burns overlap and end separately. The game only sends the damage left of all of them and how many there are.
    private void trackBurn(int before)
    {
        int total = values[BURN_TOTAL];
        if (total <= 0) burnHits = 0;
        else if (sampled && total > before)
        {
            if (before <= 0) burnedAt = tick;
            // Without the older burn, only a lone one is certain.
            if (before <= 0 || burnHits > 0) burnHits = Math.max(burnHits, total - before);
        }
        else if (sampled && total < before)
        {
            burnedAt = tick;
            if (burnHits > 0) burnHits--;
        }
    }

    private int burnTime()
    {
        int total = values[BURN_TOTAL], burns = values[BURNS];
        if (total <= 0) return INACTIVE;
        if (burns <= 0) return UNTIMED;
        // Each of the other burns has at least one damage left, and none has more than the longest.
        int least = (total + burns - 1) / burns, most = Math.max(least, total - burns + 1);
        if (burnHits == 0 && least != most) return UNTIMED;
        int hits = Math.max(least, Math.min(most, burnHits));
        return (hits - 1) * BURN_TICKS + Math.max(0, burnedAt + BURN_TICKS - tick);
    }

    private boolean corrupted()
    {
        return values[DRAINS_DONE] < values[DRAINS];
    }

    // Ticks until corruption next drains prayer.
    private int nextDrain()
    {
        return Math.max(0, drainedAt + drainInterval - tick);
    }

    /** What the effect takes by the end of its time: hitpoints, or prayer points for corruption. Zero for other effects. */
    int amount(Effect effect)
    {
        switch (effect)
        {
            case POISON:
            case VENOM:
                return poisonDamage();
            case BURN:
                return values[BURN_TOTAL];
            case CORRUPTION:
                // Each drain takes the base amount more than the one before.
                int drains = 0;
                for (int i = values[DRAINS_DONE] + 1; i <= values[DRAINS]; i++) drains += i;
                return drains * values[DRAIN_BASE];
            default:
                return 0;
        }
    }

    // Damage of the next hit.
    private int poisonDamage()
    {
        int value = values[POISON_VALUE];
        // Venom starts at 6 and rises by 2 with each hit. Poison falls by 1 after every fifth hit.
        if (value >= VENOM) return Math.min(MAX_VENOM_DAMAGE, 6 + 2 * Math.min(MAX_VENOM_DAMAGE, value - VENOM));
        return value > 0 ? (value + 4) / 5 : 0;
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
                int immune = frozenUntil + immunityTicks - tick;
                return tick >= frozenUntil && immune > 0 ? immune : INACTIVE;
            case CORRUPTION:
                if (!corrupted()) return INACTIVE;
                return drainedAt < 0 ? UNTIMED
                    : nextDrain() + (values[DRAINS] - values[DRAINS_DONE] - 1) * drainInterval;
            case BURN:
                return burnTime();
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
