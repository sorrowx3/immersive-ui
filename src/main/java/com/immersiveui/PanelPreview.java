package com.immersiveui;

import com.immersiveui.BuffTracker.Buff;
import com.immersiveui.BuffTracker.State;
import com.immersiveui.StatusEffects.Effect;

/** A looping example of every buff and debuff. It counts game ticks like the real ones, with the long effects shortened. */
final class PanelPreview
{
    static final int LOOP = 94;
    private static final int POISON_START = 6, POISON_TICKS = 12, VENOM_START = 30, VENOM_TICKS = 15, VENOM_END = 90;
    private static final int CORRUPTION_START = 16, DRAIN_TICKS = 10, DRAINS = 3;
    private static final int BURN_START = 48, BURN_TICKS = 4, BURN_DAMAGE = 10;

    private int start = -1, time;

    /** Starts again each time the preview is turned on. */
    void update(boolean on, int tick)
    {
        if (!on)
        {
            start = -1;
            return;
        }
        if (start < 0 || tick < start) start = tick;
        time = (tick - start) % LOOP;
    }

    State state(Buff buff, int readyTicks)
    {
        int elapsed = time - start(buff), active = active(buff), end = Math.max(active, cooldown(buff));
        if (elapsed < 0) return State.NONE;
        if (elapsed < active) return State.ACTIVE;
        if (elapsed < end) return State.COOLDOWN;
        return elapsed < end + readyTicks ? State.READY : State.NONE;
    }

    /** Ticks left of the effect, or of its cooldown afterwards. */
    int remaining(Buff buff)
    {
        int elapsed = time - start(buff), active = active(buff);
        return Math.max(0, (elapsed < active ? active : cooldown(buff)) - elapsed);
    }

    boolean ending(Buff buff, int warningTicks)
    {
        return buff != Buff.VENGEANCE && state(buff, 0) == State.ACTIVE && remaining(buff) <= warningTicks;
    }

    private static int start(Buff buff)
    {
        switch (buff)
        {
            case THRALL: return 0;
            case VENGEANCE: return 3;
            case DEATH_CHARGE: return 8;
            case MARK_OF_DARKNESS: return 13;
            case CORRUPTION: return 18;
            case WARD_OF_ARCEUUS: return 22;
            default: return 26;
        }
    }

    private static int active(Buff buff)
    {
        switch (buff)
        {
            case THRALL: return 45;
            case VENGEANCE: return 20;
            case DEATH_CHARGE: return 25;
            case MARK_OF_DARKNESS: return 50;
            case WARD_OF_ARCEUUS: return 28;
            // Corruption and the heart only have a cooldown.
            default: return 0;
        }
    }

    // From the cast, so it can run out before the effect does.
    private static int cooldown(Buff buff)
    {
        switch (buff)
        {
            case THRALL: return 17;
            case DEATH_CHARGE: return 45;
            case MARK_OF_DARKNESS: return 0;
            case HEART: return 64;
            default: return 50;
        }
    }

    int remaining(Effect effect)
    {
        switch (effect)
        {
            case FREEZE: return left(0, 16);
            case FREEZE_IMMUNITY: return left(16, 5);
            case TELEBLOCK: return left(4, 30);
            case TELEBLOCK_IMMUNITY: return left(34, 20);
            case CORRUPTION: return left(CORRUPTION_START, DRAINS * DRAIN_TICKS);
            // Venom replaces poison.
            case POISON: return nextHit(POISON_START, POISON_TICKS, VENOM_START);
            case VENOM: return nextHit(VENOM_START, VENOM_TICKS, VENOM_END);
            case DISEASE: return left(36, 24) < 0 ? StatusEffects.INACTIVE : StatusEffects.UNTIMED;
            case BURN: return left(BURN_START, BURN_DAMAGE * BURN_TICKS);
            default: return StatusEffects.INACTIVE;
        }
    }

    /** The same rule as the real effects. The example poison becomes venom instead of ending. */
    boolean ending(Effect effect, int warningTicks)
    {
        int left = remaining(effect);
        return left >= 0 && left <= warningTicks && effect != Effect.VENOM && effect != Effect.POISON;
    }

    /** Damage or prayer drain to come. It changes with each hit. */
    int amount(Effect effect)
    {
        switch (effect)
        {
            case POISON: return 6 - (time - POISON_START) / POISON_TICKS;
            case VENOM: return 6 + 2 * ((time - VENOM_START) / VENOM_TICKS);
            case BURN: return BURN_DAMAGE - (time - BURN_START) / BURN_TICKS;
            case CORRUPTION:
                // Drains of 2, 4 and 6 prayer points.
                int done = (time - CORRUPTION_START) / DRAIN_TICKS;
                return DRAINS * (DRAINS + 1) - done * (done + 1);
            default: return 0;
        }
    }

    private int left(int from, int ticks)
    {
        return time >= from && time < from + ticks ? from + ticks - time : StatusEffects.INACTIVE;
    }

    private int nextHit(int from, int interval, int end)
    {
        return time >= from && time < end ? interval - (time - from) % interval : StatusEffects.INACTIVE;
    }
}
