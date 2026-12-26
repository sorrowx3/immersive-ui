package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.Meter;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import net.runelite.api.Client;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class BarGlowTest
{
    @Test
    public void eachMeterUsesItsOwnStrictThreshold()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public GlowMode hpGlowMode() { return GlowMode.BELOW_PERCENT; }
            public int hpGlowValue() { return 25; }
            public GlowMode prayerGlowMode() { return GlowMode.ABOVE_POINTS; }
            public int prayerGlowValue() { return 32; }
            public GlowMode runGlowMode() { return GlowMode.BELOW_POINTS; }
            public int runGlowValue() { return 15; }
            public GlowMode specialGlowMode() { return GlowMode.ABOVE_PERCENT; }
            public int specialGlowValue() { return 50; }
        };
        assertTrue(BarGlow.active(config, Meter.HITPOINTS, 19, 80));
        assertFalse(BarGlow.active(config, Meter.HITPOINTS, 20, 80));
        assertFalse(BarGlow.active(config, Meter.HITPOINTS, 21, 80));
        assertFalse(BarGlow.active(config, Meter.PRAYER, 32, 70));
        assertTrue(BarGlow.active(config, Meter.PRAYER, 33, 70));
        assertTrue(BarGlow.active(config, Meter.RUN, 14.99, 100));
        assertFalse(BarGlow.active(config, Meter.RUN, 15, 100));
        assertFalse(BarGlow.active(config, Meter.SPECIAL, 50, 100));
        assertTrue(BarGlow.active(config, Meter.SPECIAL, 50.1, 100));
        assertFalse(BarGlow.active(config, Meter.OFF, 0, 100));
        assertFalse(BarGlow.active(config, Meter.HITPOINTS, 0, 0));
    }

    @Test
    public void localAndGlobalSwitches()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public GlowMode prayerGlowMode() { return GlowMode.OFF; }
        };
        assertFalse(BarGlow.active(config, Meter.PRAYER, 1, 99));
        assertTrue(BarGlow.active(config, Meter.HITPOINTS, 1, 99));
        assertFalse(BarGlow.active(new ImmersiveUIConfig()
        {
            public BarEffect panelEffect() { return BarEffect.OFF; }
        }, Meter.HITPOINTS, 0, 99));
        assertFalse(BarGlow.active(new ImmersiveUIConfig()
        {
            public int glowStrength() { return 0; }
        }, Meter.HITPOINTS, 0, 99));
    }

    @Test
    public void gameTicksAnchorEveryPulseAndLateTicksDoNotFreeRun()
    {
        BarGlow glow = new BarGlow();
        Client client = mock(Client.class);
        when(client.getTickCount()).thenReturn(12);
        when(client.getGameCycle()).thenReturn(100);
        assertEquals(0, glow.position(client), 0);
        glow.sample(client);
        when(client.getTickCount()).thenReturn(13);
        assertEquals(12, glow.position(client), 0);
        when(client.getGameCycle()).thenReturn(115);
        assertEquals(0, BarGlow.phase(glow.position(client), 1), 0.0001);
        when(client.getGameCycle()).thenReturn(193);
        assertEquals(13, glow.position(client), 0);
        glow.sample(client);
        assertEquals(1, BarGlow.phase(glow.position(client), 1), 0.0001);
        assertEquals(0, BarGlow.phase(glow.position(client), 2), 0.0001);
        when(client.getGameCycle()).thenReturn(208);
        assertEquals(13.5, glow.position(client), 0);
        // An early tick also takes priority over the interpolation.
        when(client.getTickCount()).thenReturn(14);
        glow.sample(client);
        assertEquals(14, glow.position(client), 0);
        glow.reset();
        assertEquals(0, glow.position(client), 0);
    }

    @Test
    public void breathingTintsInTheSameHueAndFadesAway()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig() {};
        Color peak = BarGlow.breath(config, new Color(152, 5, 2), 0);
        assertEquals(89, peak.getAlpha());
        assertEquals(255, peak.getRed());
        assertEquals(45, BarGlow.breath(config, Color.RED, 1).getAlpha());
        assertEquals(0, BarGlow.breath(config, Color.RED, 2).getAlpha());
        assertEquals(89, BarGlow.breath(config, Color.RED, 4).getAlpha());
    }

    @Test
    public void smoothCycleScalesAlphaAndDrawsARimAtZero()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig() {};
        Color color = new Color(200, 85, 72, 200);
        BufferedImage image = new BufferedImage(40, 80, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try
        {
            assertEquals(color, BarGlow.draw(g, config, color, 0, 12, 10, 8, 60));
            assertTrue((image.getRGB(11, 40) >>> 24) > 0);
            assertEquals(0, image.getRGB(6, 40));
            assertEquals(0, image.getRGB(14, 40));
            assertEquals(1, config.glowCycleTicks());
            Color dim = BarGlow.draw(g, config, color, 0.5, 12, 10, 8, 60);
            assertEquals(130, dim.getAlpha());
            assertEquals(color.getRed(), dim.getRed());
            assertEquals(0.5, BarGlow.phase(1, 4), 0.0001);
            assertEquals(1, BarGlow.phase(4, 4), 0.0001);
            assertEquals(0, BarGlow.phase(2, 4), 0.0001);
        }
        finally
        {
            g.dispose();
        }
    }
}
