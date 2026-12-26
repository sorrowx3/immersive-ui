package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.Meter;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import net.runelite.api.Client;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class BarEffectsTest
{
    @Test
    public void eachMeterUsesItsOwnStrictThreshold()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public TriggerMode hpGlowMode() { return TriggerMode.BELOW_PERCENT; }
            public int hpGlowValue() { return 25; }
            public TriggerMode prayerGlowMode() { return TriggerMode.ABOVE_POINTS; }
            public int prayerGlowValue() { return 32; }
            public TriggerMode runGlowMode() { return TriggerMode.BELOW_POINTS; }
            public int runGlowValue() { return 15; }
            public TriggerMode specialGlowMode() { return TriggerMode.ABOVE_PERCENT; }
            public int specialGlowValue() { return 50; }
        };
        assertTrue(BarEffects.reached(config, Meter.HITPOINTS, 19, 80));
        assertFalse(BarEffects.reached(config, Meter.HITPOINTS, 20, 80));
        assertFalse(BarEffects.reached(config, Meter.HITPOINTS, 21, 80));
        assertFalse(BarEffects.reached(config, Meter.PRAYER, 32, 70));
        assertTrue(BarEffects.reached(config, Meter.PRAYER, 33, 70));
        assertTrue(BarEffects.reached(config, Meter.RUN, 14.99, 100));
        assertFalse(BarEffects.reached(config, Meter.RUN, 15, 100));
        assertFalse(BarEffects.reached(config, Meter.SPECIAL, 50, 100));
        assertTrue(BarEffects.reached(config, Meter.SPECIAL, 50.1, 100));
        assertFalse(BarEffects.reached(config, Meter.OFF, 0, 100));
        assertFalse(BarEffects.reached(config, Meter.HITPOINTS, 0, 0));
    }

    @Test
    public void localAndGlobalSwitches()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public TriggerMode prayerGlowMode() { return TriggerMode.OFF; }
        };
        assertFalse(BarEffects.reached(config, Meter.PRAYER, 1, 99));
        assertTrue(BarEffects.reached(config, Meter.HITPOINTS, 1, 99));
        assertFalse(BarEffects.reached(new ImmersiveUIConfig()
        {
            public int glowStrength() { return 0; }
        }, Meter.HITPOINTS, 0, 99));
    }

    @Test
    public void gameTicksAnchorEveryPulseAndLateTicksDoNotFreeRun()
    {
        BarEffects effects = new BarEffects();
        Client client = mock(Client.class);
        when(client.getTickCount()).thenReturn(12);
        when(client.getGameCycle()).thenReturn(100);
        assertEquals(0, effects.position(client), 0);
        effects.sample(client);
        when(client.getTickCount()).thenReturn(13);
        assertEquals(12, effects.position(client), 0);
        when(client.getGameCycle()).thenReturn(115);
        assertEquals(0, BarEffects.phase(effects.position(client), 1), 0.0001);
        when(client.getGameCycle()).thenReturn(193);
        assertEquals(13, effects.position(client), 0);
        effects.sample(client);
        assertEquals(1, BarEffects.phase(effects.position(client), 1), 0.0001);
        assertEquals(0, BarEffects.phase(effects.position(client), 2), 0.0001);
        when(client.getGameCycle()).thenReturn(208);
        assertEquals(13.5, effects.position(client), 0);
        // An early tick also takes priority over the interpolation.
        when(client.getTickCount()).thenReturn(14);
        effects.sample(client);
        assertEquals(14, effects.position(client), 0);
        effects.reset();
        assertEquals(0, effects.position(client), 0);
    }

    @Test
    public void breathingTintsInTheSameHueAndFadesAway()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig() {};
        Color peak = BarEffects.breath(config, new Color(152, 5, 2), 0);
        assertEquals(89, peak.getAlpha());
        assertEquals(255, peak.getRed());
        assertEquals(45, BarEffects.breath(config, Color.RED, 1).getAlpha());
        assertEquals(0, BarEffects.breath(config, Color.RED, 2).getAlpha());
        assertEquals(89, BarEffects.breath(config, Color.RED, 4).getAlpha());
    }

    @Test
    public void breathsRunSmoothlyFromPeakToPeak()
    {
        assertEquals(1, BarEffects.phase(0, 4), 0.0001);
        assertEquals(0.5, BarEffects.phase(1, 4), 0.0001);
        assertEquals(0, BarEffects.phase(2, 4), 0.0001);
        assertEquals(1, BarEffects.phase(4, 4), 0.0001);
    }
}
