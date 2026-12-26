package com.immersiveui;

import java.awt.Color;
import com.immersiveui.ImmersiveUIConfig.TriggerMode;
import com.immersiveui.ImmersiveUIConfig.Meter;
import net.runelite.api.Client;
import net.runelite.api.Constants;

/** The thresholds and timing of the bars. Thresholds follow the meter when the player swaps the two bars. */
final class BarEffects
{
    private static final int CYCLES_PER_TICK = Constants.GAME_TICK_LENGTH / Constants.CLIENT_TICK_LENGTH;
    private int gameTick;
    private int startCycle;
    private boolean synced;

    void sample(Client client)
    {
        gameTick = client.getTickCount();
        startCycle = client.getGameCycle();
        synced = true;
    }

    void reset()
    {
        synced = false;
    }

    double position(Client client)
    {
        return synced ? gameTick + tick(client) : 0;
    }

    /** How far the current game tick is, from 0 to 1. */
    double tick(Client client)
    {
        if (!synced) return 0;
        // Client cycles smooth the transition within a game tick. Wait at
        // the next boundary if the server is late, then sync on GameTick.
        int elapsed = Math.max(0, Math.min(CYCLES_PER_TICK, client.getGameCycle() - startCycle));
        return elapsed / (double) CYCLES_PER_TICK;
    }

    /** Whether a meter passed its threshold, so that its bar breathes. */
    static boolean reached(ImmersiveUIConfig config, Meter meter, double value, int maximum)
    {
        if (config.glowStrength() <= 0 || maximum <= 0) return false;
        TriggerMode mode;
        int threshold;
        switch (meter)
        {
            case HITPOINTS:
                mode = config.hpGlowMode();
                threshold = config.hpGlowValue();
                break;
            case PRAYER:
                mode = config.prayerGlowMode();
                threshold = config.prayerGlowValue();
                break;
            case RUN:
                mode = config.runGlowMode();
                threshold = config.runGlowValue();
                break;
            case SPECIAL:
                mode = config.specialGlowMode();
                threshold = config.specialGlowValue();
                break;
            default:
                return false;
        }
        switch (mode)
        {
            case BELOW_PERCENT: return value * 100 < (double) maximum * threshold;
            case ABOVE_PERCENT: return value * 100 > (double) maximum * threshold;
            case BELOW_POINTS: return value < threshold;
            case ABOVE_POINTS: return value > threshold;
            default: return false;
        }
    }

    static double phase(double tickPosition, int cycleTicks)
    {
        int period = Math.max(1, cycleTicks);
        double turn = (tickPosition % period) / period;
        return 0.5 + 0.5 * Math.cos(turn * 2 * Math.PI);
    }

    /** The tint that breathing lays over a whole bar, so that it also shows on one that is almost empty. */
    static Color breath(ImmersiveUIConfig config, Color color, double tickPosition)
    {
        double amount = Math.min(1, Math.max(0, config.glowStrength() / 100.0));
        return scale(vivid(color), amount * phase(tickPosition, config.breathTicks()));
    }

    /** The same hue at full brightness, for fills that are too dark to see as light. */
    private static Color vivid(Color color)
    {
        float[] hue = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        return Color.getHSBColor(hue[0], hue[1], 1);
    }

    private static Color scale(Color color, double factor)
    {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
            (int) Math.round(color.getAlpha() * factor));
    }
}
