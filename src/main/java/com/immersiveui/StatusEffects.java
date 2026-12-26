package com.immersiveui;

import java.awt.Color;
import java.util.Arrays;
import java.util.function.LongSupplier;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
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
    // The value of poison and venom moves a tick before its hit shows, which makes the first hit a tick later too.
    private static final int HIT_DELAY = 1;
    // A poison or venom hit this soon after the value moved belongs to it. Others come from attacks that share the hitsplat.
    private static final int MAX_HIT_DELAY = 2;
    // Real time has to be this many ticks ahead to count as lag. A tick more or less is normal.
    private static final int LAG_TICKS = 2;
    private static final long TICK_NANOS = Constants.GAME_TICK_LENGTH * 1_000_000L;
    private static final int VENOM = 1_000_000, MAX_VENOM_DAMAGE = 20;
    // The game keeps counting for this long after a teleblock ends, while a new one cannot land.
    private static final int TELEBLOCK_COOLDOWN = 100;

    // A new freeze cannot land for this long after one runs out.
    private static final int FREEZE_IMMUNITY_TICKS = 5, GRASP_IMMUNITY_TICKS = 2;

    // Corruption drains prayer at this interval, or twice as fast from a caster with Mark of Darkness.
    private static final int DRAIN_TICKS = 10, FAST_DRAIN_TICKS = 5;
    // Every active burn deals one damage at this interval.
    private static final int BURN_TICKS = 4;

    /** Effects that share a setting. */
    enum Group { FREEZE, IMMUNITY, TELEBLOCK, CORRUPTION, POISON, BURN }

    // Restrictions come first, then damage. Damage uses the hitsplats, which are unnamed for disease and corruption.
    enum Effect
    {
        FREEZE(Group.FREEZE, SpriteID.Magicon2.ICE_BARRAGE, 0x9ad4f0),
        FREEZE_IMMUNITY(Group.IMMUNITY, SpriteID.Magicon2.ICE_BARRAGE, 0xd8dde2),
        TELEBLOCK(Group.TELEBLOCK, SpriteID.PvpwIcons._3, 0xc58be0),
        TELEBLOCK_IMMUNITY(Group.IMMUNITY, SpriteID.PvpwIcons._3, 0xa9a2b0),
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
    private boolean sampled, stamina, disease;
    private int tick;
    // The tick of the next poison or venom hit, or -1 when unknown, and the same moment in real time.
    private int nextHit = -1;
    private long nextHitTime, now;
    // The tick at which the value last moved for a hit, or -1 once the hit has shown.
    private int steppedAt = -1;
    private boolean poisonHit;
    LongSupplier time = System::nanoTime;
    private int frozenAt = -1, frozenUntil = -FREEZE_IMMUNITY_TICKS;
    private int immunityTicks = FREEZE_IMMUNITY_TICKS, hitAt = -1, hitTicks, hitImmunity;
    private int drainedAt = -1, drainInterval = DRAIN_TICKS;
    // Hits left of the longest burn, or zero when unknown, and the tick of the last hit.
    private int burnHits, burnedAt;
    private WorldPoint location;

    void reset()
    {
        sampled = stamina = disease = poisonHit = false;
        nextHit = steppedAt = -1;
        Arrays.fill(values, 0);
        drainedAt = -1;
        burnHits = 0;
        death();
        location = null;
    }

    /** The game clears its own counters. These timers need clearing here. */
    void death()
    {
        frozenAt = hitAt = -1;
        frozenUntil = -FREEZE_IMMUNITY_TICKS;
    }

    /** The message confirms a hit froze the player. Its graphic alone also appears without a freeze. */
    void message(Client client, ChatMessage event)
    {
        ChatMessageType type = event.getType();
        if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM) return;
        String text = Text.removeTags(event.getMessage());
        int now = client.getTickCount();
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

    void hit(Hitsplat hitsplat)
    {
        int type = hitsplat.getHitsplatType();
        if (type == HitsplatID.POISON || type == HitsplatID.VENOM) poisonHit = true;
    }

    void sample(Client client)
    {
        tick = client.getTickCount();
        now = time.getAsLong();
        Player player = client.getLocalPlayer();
        WorldPoint current = player == null ? null : player.getWorldLocation();
        // Moving means the freeze ended early, which gives no immunity.
        if (tick != frozenAt && tick < frozenUntil && current != null && !current.equals(location))
            frozenUntil = -FREEZE_IMMUNITY_TICKS;
        location = current;
        int before = values[POISON_VALUE];
        update(POISON_VALUE, client.getVarpValue(VarPlayerID.POISON));
        trackPoison(before);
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
     * Only a real hit restarts the countdown. A stronger poison, or an antipoison that turns venom into poison, changes the
     * value but not the time of the next hit. That time is unknown when logging in while poisoned.
     */
    private void trackPoison(int before)
    {
        int poison = values[POISON_VALUE];
        if (poison <= 0) nextHit = steppedAt = -1;
        else if (sampled && before <= 0) hitIn(POISON_TICKS + HIT_DELAY);
        // Each hit takes one off the value of poison, and adds one to venom.
        else if (sampled && poison == (before < VENOM ? before - 1 : before + 1))
        {
            steppedAt = tick;
            hitIn(HIT_DELAY);
        }
        if (steppedAt >= 0)
        {
            int since = tick - steppedAt;
            // Without a hitsplat, assume the usual delay.
            if (poisonHit) hitIn(POISON_TICKS);
            else if (since >= MAX_HIT_DELAY) hitIn(POISON_TICKS + HIT_DELAY - since);
            if (poisonHit || since >= MAX_HIT_DELAY) steppedAt = -1;
        }
        poisonHit = false;
    }

    private void hitIn(int ticks)
    {
        nextHit = tick + ticks;
        nextHitTime = now + ticks * TICK_NANOS;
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

    /** Whether the effect ends within this many ticks. Venom lasts until cured, and poison until its last hit.
     * The value of poison drops just before each hit shows, so the hit before the last does not count. */
    boolean ending(Effect effect, int warningTicks)
    {
        int left = remaining(effect);
        return left >= 0 && left <= warningTicks && effect != Effect.VENOM
            && (effect != Effect.POISON || values[POISON_VALUE] == 1 && steppedAt < 0);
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

    // A late hit waits on the last tick.
    private int nextHit()
    {
        if (nextHit < 0) return UNTIMED;
        int left = nextHit - tick;
        // The game carries on while a lagging client misses ticks.
        int real = (int) Math.round((nextHitTime - now) / (double) TICK_NANOS);
        return Math.max(1, left - real >= LAG_TICKS ? real : left);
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
