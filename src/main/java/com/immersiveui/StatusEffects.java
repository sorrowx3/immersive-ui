package com.immersiveui;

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
    // Poison, venom and disease hit at this interval.
    private static final int POISON_TICKS = 30;
    // Their value moves a tick before its hit shows, which makes the first hit a tick later too.
    private static final int HIT_DELAY = 1;
    // A hit this soon after the value moved belongs to it. Others come from attacks that share the hitsplat.
    private static final int MAX_HIT_DELAY = 2;
    // Real time has to be this many ticks ahead to count as lag. A tick more or less is normal.
    private static final int LAG_TICKS = 2;
    private static final long TICK_NANOS = Constants.GAME_TICK_LENGTH * 1_000_000L;
    private static final int VENOM = 1_000_000;
    // The game keeps counting for this long after a teleblock ends, while a new one cannot land.
    private static final int TELEBLOCK_COOLDOWN = 100;

    // A new freeze cannot land for this long after one runs out.
    private static final int FREEZE_IMMUNITY_TICKS = 5, GRASP_IMMUNITY_TICKS = 2;

    // Corruption drains prayer at this interval, or twice as fast from a caster with Mark of Darkness.
    private static final int DRAIN_TICKS = 10, FAST_DRAIN_TICKS = 5;
    // Every active burn deals one damage at this interval.
    private static final int BURN_TICKS = 4;

    // The icons keep this order, from the most to the least important: what holds the player, then what needs a quick
    // reaction, then slow damage. Damage uses the hitsplats, which are unnamed for disease and corruption.
    enum Effect
    {
        FREEZE(SpriteID.Magicon2.ICE_BARRAGE),
        TELEBLOCK(SpriteID.PvpwIcons._3),
        BURN(SpriteID.Hitmark.BURN_DAMAGE),
        CORRUPTION(SpriteID.Hitmark._17),
        VENOM(SpriteID.Hitmark.HITSPLAT_DARK_GREEN_VENOM),
        POISON(SpriteID.Hitmark.HITSPLAT_GREEN_POISON),
        DISEASE(SpriteID.Hitmark._3);

        final int icon;

        Effect(int icon)
        {
            this.icon = icon;
        }
    }

    private static final int TELEBLOCK = 0, BURN_TOTAL = 1, DRAINS_DONE = 2, DRAINS = 3, BURNS = 4;
    // The varbit behind each counter above.
    private static final int[] VARBITS = {VarbitID.TELEBLOCK_CYCLES,
        VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL,
        VarbitID.CORRUPTION_CURRENT_ITERATIONS, VarbitID.CORRUPTION_TARGET_ITERATIONS,
        VarbitID.PLAYER_OWN_BURN_DAMAGE_HITSPLAT_SIZE};
    private final int[] values = new int[VARBITS.length];
    private final int[] changed = new int[VARBITS.length];
    private boolean sampled, stamina;
    private int tick;
    // Venom shares its value and timer with poison.
    private final RepeatingHit poison = new RepeatingHit(), disease = new RepeatingHit();
    private long now;
    LongSupplier time = System::nanoTime;
    private int frozenAt = -1, frozenUntil = -FREEZE_IMMUNITY_TICKS;
    private int immunityTicks = FREEZE_IMMUNITY_TICKS, hitAt = -1, hitTicks, hitImmunity;
    private int drainedAt = -1, drainInterval = DRAIN_TICKS;
    // Hits left of the longest burn, or zero when unknown, and the tick of the last hit.
    private int burnHits, burnedAt;
    private WorldPoint location;
    // While it plays, it stands in for the real effects. Those are still tracked underneath.
    private final EffectPreview example = new EffectPreview();

    void reset()
    {
        sampled = stamina = false;
        poison.reset();
        disease.reset();
        Arrays.fill(values, 0);
        drainedAt = -1;
        burnHits = 0;
        death();
        location = null;
        example.update(false, 0);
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
        if (type == HitsplatID.POISON || type == HitsplatID.VENOM) poison.shown = true;
        else if (type == HitsplatID.DISEASE || type == HitsplatID.DISEASE_BLOCKED) disease.shown = true;
    }

    void sample(Client client, boolean preview)
    {
        tick = client.getTickCount();
        example.update(preview, tick);
        now = time.getAsLong();
        Player player = client.getLocalPlayer();
        WorldPoint current = player == null ? null : player.getWorldLocation();
        // Moving means the freeze ended early, which gives no immunity.
        if (tick != frozenAt && tick < frozenUntil && current != null && !current.equals(location))
            frozenUntil = -FREEZE_IMMUNITY_TICKS;
        location = current;
        poison.track(client.getVarpValue(VarPlayerID.POISON));
        disease.track(client.getVarpValue(VarPlayerID.DISEASE));
        int done = values[DRAINS_DONE];
        int burn = values[BURN_TOTAL];
        boolean corrupted = corrupted();
        for (int i = 0; i < VARBITS.length; i++) update(i, client.getVarbitValue(VARBITS[i]));
        trackDrains(corrupted, done);
        trackBurn(burn);
        stamina = client.getVarbitValue(VarbitID.STAMINA_ACTIVE) == 1;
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

    /** Whether the effect ends within this many ticks. Venom lasts until cured, and poison and disease until their last hit. */
    boolean ending(Effect effect, int warningTicks)
    {
        if (example.on()) return example.ending(effect, warningTicks);
        int left = remaining(effect);
        return left >= 0 && left <= warningTicks && effect != Effect.VENOM
            && (effect != Effect.POISON || poison.last()) && (effect != Effect.DISEASE || disease.last());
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
        if (example.on()) return example.remaining(effect);
        switch (effect)
        {
            case FREEZE:
                return frozenUntil > tick ? frozenUntil - tick : INACTIVE;
            case CORRUPTION:
                if (!corrupted()) return INACTIVE;
                return drainedAt < 0 ? UNTIMED
                    : nextDrain() + (values[DRAINS] - values[DRAINS_DONE] - 1) * drainInterval;
            case BURN:
                return burnTime();
            case POISON:
                return poison.value < VENOM ? poison.remaining() : INACTIVE;
            case VENOM:
                return poison.value >= VENOM ? poison.remaining() : INACTIVE;
            case DISEASE:
                return disease.remaining();
            case TELEBLOCK:
                return countdown(TELEBLOCK, values[TELEBLOCK] - TELEBLOCK_COOLDOWN);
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
        return example.on() ? example.stamina() : stamina;
    }

    boolean preview()
    {
        return example.on();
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

    /** Damage that repeats at a fixed interval, while its value counts the hits. */
    private final class RepeatingHit
    {
        private int value;
        // The tick of the next hit, or -1 when unknown, and the same moment in real time.
        private int next = -1;
        private long nextTime;
        // The tick at which the value last moved for a hit, or -1 once the hit has shown.
        private int steppedAt = -1;
        private boolean shown;

        private void reset()
        {
            value = 0;
            next = steppedAt = -1;
            shown = false;
        }

        /**
         * Only a real hit restarts the countdown. A stronger poison, or an antipoison that turns venom into poison, changes
         * the value but not the time of the next hit. That time is unknown when logging in while poisoned or diseased.
         */
        private void track(int current)
        {
            int before = value;
            value = current;
            if (value <= 0) next = steppedAt = -1;
            else if (sampled && before <= 0) hitIn(POISON_TICKS + HIT_DELAY);
            // Each hit takes one off the value of poison and disease, and adds one to venom.
            else if (sampled && value == (before < VENOM ? before - 1 : before + 1))
            {
                steppedAt = tick;
                hitIn(HIT_DELAY);
            }
            if (steppedAt >= 0)
            {
                int since = tick - steppedAt;
                // Without a hitsplat, assume the usual delay.
                if (shown) hitIn(POISON_TICKS);
                else if (since >= MAX_HIT_DELAY) hitIn(POISON_TICKS + HIT_DELAY - since);
                if (shown || since >= MAX_HIT_DELAY) steppedAt = -1;
            }
            shown = false;
        }

        private void hitIn(int ticks)
        {
            next = tick + ticks;
            nextTime = now + ticks * TICK_NANOS;
        }

        // A late hit waits on the last tick.
        private int remaining()
        {
            if (value <= 0) return INACTIVE;
            if (next < 0) return UNTIMED;
            int left = next - tick;
            // The game carries on while a lagging client misses ticks.
            int real = (int) Math.round((nextTime - now) / (double) TICK_NANOS);
            return Math.max(1, left - real >= LAG_TICKS ? real : left);
        }

        // The value drops just before each hit shows, so the hit before the last does not count.
        private boolean last()
        {
            return value == 1 && steppedAt < 0;
        }
    }
}
