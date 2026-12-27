package com.immersiveui;

import com.immersiveui.StatusEffects.Effect;

/** A looping example of every debuff and of stamina. It counts game ticks like the real ones, with the long effects shortened. */
final class EffectPreview
{
    static final int LOOP = 100;
    // The three that colour the hitpoints follow each other, and leave its usual colour for the end of the loop.
    private static final int DISEASE_TICKS = 8;
    private static final int POISON_START = 16, POISON_TICKS = 10, VENOM_START = 46, VENOM_TICKS = 12, VENOM_END = 82;
    private static final int STAMINA_START = 70;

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

    boolean on()
    {
        return start >= 0;
    }

    int remaining(Effect effect)
    {
        switch (effect)
        {
            case FREEZE: return left(4, 24);
            case TELEBLOCK: return left(24, 40);
            case CORRUPTION: return left(36, 30);
            case POISON: return nextHit(POISON_START, POISON_TICKS, VENOM_START);
            case VENOM: return nextHit(VENOM_START, VENOM_TICKS, VENOM_END);
            case DISEASE: return nextHit(0, DISEASE_TICKS, POISON_START);
            case BURN: return left(60, 32);
            default: return StatusEffects.INACTIVE;
        }
    }

    /** The same rule as the real effects, so poison and disease only end with their last hit. */
    boolean ending(Effect effect, int warningTicks)
    {
        int left = remaining(effect);
        return left >= 0 && left <= warningTicks && effect != Effect.VENOM
            && (effect != Effect.POISON || time >= VENOM_START - POISON_TICKS)
            && (effect != Effect.DISEASE || time >= POISON_START - DISEASE_TICKS);
    }

    boolean stamina()
    {
        return time >= STAMINA_START;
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
