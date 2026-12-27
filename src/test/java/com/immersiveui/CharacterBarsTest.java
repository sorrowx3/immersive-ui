package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.BarEffect;
import com.immersiveui.ImmersiveUIConfig.PanelVisibility;
import com.immersiveui.ImmersiveUIConfig.PrayerFlick;
import com.immersiveui.StatusEffects.Effect;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashMap;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.HeadIcon;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.SkullIcon;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

public class CharacterBarsTest
{
    private static final int BLACK = Color.BLACK.getRGB();
    private final Client client = mock(Client.class);
    private final Player player = mock(Player.class);
    private final StatusEffects effects = new StatusEffects();
    private final Settings config = new Settings();
    private final ImmersiveUIPlugin plugin = new ImmersiveUIPlugin();
    private GameHud hud;
    private CharacterBars bars;
    private BufferedImage image;

    private static final class Settings implements ImmersiveUIConfig
    {
        int width = CharacterBars.WIDTH, tall = CharacterBars.HEIGHT;
        boolean show = true, hp = true, others = true, states = true, fixed = true, combat, text = true, replace;
        int gap, height;
        BarEffect effect = BarEffect.OFF, panelEffect = BarEffect.BREATHING;
        PrayerFlick flick = PrayerFlick.OFF;
        Color hpColour, prayerColour;
        int transparency = 60;

        @Override public boolean characterBars() { return show; }
        @Override public boolean characterHp() { return hp; }
        @Override public boolean characterPrayer() { return others; }
        @Override public boolean characterRun() { return others; }
        @Override public boolean characterSpecial() { return others; }
        @Override public boolean characterStates() { return states; }
        @Override public boolean characterFixed() { return fixed; }
        @Override public PanelVisibility characterVisibility() { return combat ? PanelVisibility.IN_COMBAT : PanelVisibility.ALWAYS; }
        @Override public boolean characterText() { return text; }
        @Override public boolean replaceBars() { return replace; }
        @Override public Color hpColor() { return hpColour; }
        @Override public Color prayerColor() { return prayerColour; }
        @Override public int characterTransparency() { return transparency; }
        @Override public BarEffect overheadEffect() { return effect; }
        @Override public BarEffect panelEffect() { return panelEffect; }
        @Override public PrayerFlick characterFlick() { return flick; }
        @Override public Color characterFlickColor() { return Color.MAGENTA; }
        @Override public int characterGap() { return gap; }
        @Override public int characterWidth() { return width; }
        @Override public int characterBarHeight() { return tall; }
        @Override public int characterHeight() { return height; }
    }

    @Before
    public void setup()
    {
        scene(client, player);
        for (Skill skill : new Skill[]{Skill.HITPOINTS, Skill.PRAYER})
        {
            when(client.getRealSkillLevel(skill)).thenReturn(60);
            when(client.getBoostedSkillLevel(skill)).thenReturn(60);
        }
        when(client.getEnergy()).thenReturn(10000);
        when(client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(1000);
        hud = new GameHud(client, config);
        GameSprites sprites = new GameSprites(client);
        bars = new CharacterBars(plugin, client, config, hud, new MeterColours(client, config, effects, sprites),
            new DebuffIcons(plugin, client, config, hud, effects, sprites));
    }

    /** Stand the player in the middle of an 800 by 600 view. */
    static void scene(Client client, Player player)
    {
        when(client.isResized()).thenReturn(true);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_PRE_EOC);
        when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
        when(client.getSpriteOverrides()).thenReturn(new HashMap<>());
        when(client.getCanvasWidth()).thenReturn(800);
        when(client.getCanvasHeight()).thenReturn(600);
        // Look straight north at the player from a level camera 1,000 units away.
        when(client.getViewportWidth()).thenReturn(800);
        when(client.getViewportHeight()).thenReturn(600);
        when(client.getScale()).thenReturn(1000);
        when(client.getCameraX()).thenReturn(6464);
        when(client.getCameraY()).thenReturn(5464);
        when(client.getCameraZ()).thenReturn(-150);
        when(client.getCameraFpZ()).thenReturn(-150f);
        when(client.getCameraFpX()).thenReturn(6464f);
        when(client.getCameraFpY()).thenReturn(5464f);

        WorldView world = mock(WorldView.class);
        when(world.getId()).thenReturn(WorldView.TOPLEVEL);
        when(world.getSizeX()).thenReturn(104);
        when(world.getSizeY()).thenReturn(104);
        when(world.getTileHeights()).thenReturn(new int[4][105][105]);
        when(world.getTileSettings()).thenReturn(new byte[4][105][105]);
        when(client.getWorldView(anyInt())).thenReturn(world);
        when(client.getTopLevelWorldView()).thenReturn(world);
        when(player.getWorldView()).thenReturn(world);
        when(player.getFootprintSize()).thenReturn(1);
        LocalPoint location = new LocalPoint(6464, 6464, world);
        when(player.getLocalLocation()).thenReturn(location);
        when(player.getLogicalHeight()).thenReturn(200);
        when(player.getHealthRatio()).thenReturn(-1);
        when(player.getSkullIcon()).thenReturn(SkullIcon.NONE);
        when(client.getLocalPlayer()).thenReturn(player);
    }

    private Rectangle draw()
    {
        image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        bars.render(g);
        g.dispose();
        Rectangle area = null;
        for (int y = 0; y < 600; y++)
        {
            for (int x = 0; x < 800; x++)
            {
                if (image.getRGB(x, y) == 0) continue;
                if (area == null) area = new Rectangle(x, y, 1, 1);
                else area.add(new Rectangle(x, y, 1, 1));
            }
        }
        return area;
    }

    private void tick(int tick)
    {
        when(client.getTickCount()).thenReturn(tick);
        effects.sample(client, false);
    }

    @Test
    public void stacksSelectedBarsWithTheChosenGap()
    {
        Rectangle all = draw();
        assertEquals(CharacterBars.WIDTH, all.width);
        assertEquals(4 * CharacterBars.HEIGHT - 3, all.height);
        assertEquals(400, all.x + all.width / 2);
        config.gap = 4;
        Rectangle spaced = draw();
        assertEquals(4 * config.tall + 3 * 3, spaced.height);
        assertEquals(all.y + all.height, spaced.y + spaced.height);
        assertEquals(0, image.getRGB(400, spaced.y + config.tall + 1));
        config.others = false;
        assertEquals(config.tall, draw().height);
        config.show = false;
        assertNull(draw());
    }

    @Test
    public void numbersAreCentredAtEveryHeight()
    {
        for (int height = 10; height <= 40; height++)
        {
            for (String text : new String[]{"7", "99", "120", "45%", "100%"})
            {
                BufferedImage bar = new BufferedImage(60, 50, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = bar.createGraphics();
                CharacterBars.drawBar(g, 3, 4, CharacterBars.WIDTH, height, 0, Color.RED, null, text, false, false, 0);
                g.dispose();
                Rectangle digits = null;
                for (int y = 0; y < 50; y++)
                {
                    for (int x = 0; x < 60; x++)
                    {
                        if (bar.getRGB(x, y) != 0xffe1c079) continue;
                        if (digits == null) digits = new Rectangle(x, y, 1, 1);
                        else digits.add(new Rectangle(x, y, 1, 1));
                    }
                }
                String at = text + " at " + height;
                assertEquals(at, height < 18 ? 8 : 10, digits.height);
                assertEquals(at, digits.y - 4, 4 + height - digits.y - digits.height, 1);
                assertEquals(at, digits.x - 3, 3 + CharacterBars.WIDTH - digits.x - digits.width, 1);
            }
        }
    }

    @Test
    public void theDefaultColourFollowsAResourcePack()
    {
        config.hpColour = MeterColours.HITPOINTS;
        Rectangle area = draw();
        assertEquals(MeterColours.HITPOINTS.getRGB(), image.getRGB(area.x + 2, area.y + 2));
        BufferedImage orb = new BufferedImage(26, 26, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 26; y++) for (int x = 0; x < 26; x++) orb.setRGB(x, y, Color.MAGENTA.getRGB());
        net.runelite.api.SpritePixels pixels = mock(net.runelite.api.SpritePixels.class);
        when(pixels.toBufferedImage()).thenReturn(orb);
        int id = net.runelite.api.gameval.SpriteID.OrbFiller.HITPOINTS;
        // The game's own bright orb is left alone.
        when(client.getSprites(any(), eq(id), eq(0))).thenReturn(new net.runelite.api.SpritePixels[]{pixels});
        draw();
        assertEquals(MeterColours.HITPOINTS.getRGB(), image.getRGB(area.x + 2, area.y + 2));
        when(client.getSpriteOverrides()).thenReturn(java.util.Collections.singletonMap(id, pixels));
        draw();
        assertEquals(Color.MAGENTA.getRGB(), image.getRGB(area.x + 2, area.y + 2));
        config.hpColour = Color.GREEN;
        draw();
        assertEquals(Color.GREEN.getRGB(), image.getRGB(area.x + 2, area.y + 2));
    }

    @Test
    public void barsUseChosenColoursAndBackgroundTransparency()
    {
        Rectangle area = draw();
        int hp = area.y + 5, prayer = hp + 11, x = area.x + 3;
        int run = image.getRGB(x, prayer + 11);
        config.hpColour = Color.GREEN;
        config.prayerColour = Color.PINK;
        draw();
        assertEquals(Color.GREEN.getRGB(), image.getRGB(x, hp));
        assertEquals(Color.PINK.getRGB(), image.getRGB(x, prayer));
        assertEquals(run, image.getRGB(x, prayer + 11));
        // An active prayer lightens the chosen colour, unless state colours are off.
        when(client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE)).thenReturn(1);
        draw();
        assertEquals(new Color(255, 214, 214).getRGB(), image.getRGB(x, prayer));
        config.states = false;
        draw();
        assertEquals(Color.PINK.getRGB(), image.getRGB(x, prayer));

        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(0);
        config.text = false;
        draw();
        assertEquals(102, new Color(image.getRGB(x, hp), true).getAlpha());
        config.transparency = 0;
        draw();
        assertEquals(BLACK, image.getRGB(x, hp));
        config.transparency = 100;
        draw();
        assertEquals(0, image.getRGB(x, hp));
        assertEquals(0, image.getRGB(area.x, hp));
        // The fill has its own opacity.
        config.prayerColour = new Color(255, 0, 0, 100);
        draw();
        assertEquals(100, new Color(image.getRGB(x, prayer), true).getAlpha(), 1);
    }

    @Test
    public void onlyLowHitpointsAndPrayerBreatheAndOnlyWhenChosen()
    {
        // Low run energy never breathes here.
        when(client.getEnergy()).thenReturn(0);
        int[] steady = pixels();
        // The side panel bars have their own choice.
        config.panelEffect = BarEffect.OFF;
        config.effect = BarEffect.BREATHING;
        assertArrayEquals(steady, pixels());
        when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(5);
        int[] breathing = pixels();
        config.effect = BarEffect.OFF;
        config.panelEffect = BarEffect.BREATHING;
        assertFalse(Arrays.equals(breathing, pixels()));
    }

    private int[] pixels()
    {
        draw();
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    @Test
    public void breathingTintsTheWholeLowBarOnly()
    {
        when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(5);
        Rectangle plain = draw();
        BufferedImage steady = image;
        config.effect = BarEffect.BREATHING;
        when(client.getTickCount()).thenReturn(4);
        when(client.getGameCycle()).thenReturn(0);
        hud.effects.sample(client);
        assertEquals(plain, draw());
        int changed = 0;
        for (int y = plain.y; y < plain.y + plain.height; y++)
        {
            for (int x = plain.x; x < plain.x + plain.width; x++)
            {
                if (steady.getRGB(x, y) == image.getRGB(x, y)) continue;
                changed++;
                assertTrue(y > plain.y + CharacterBars.HEIGHT - 1 && x > plain.x && x < plain.x + plain.width - 1);
            }
        }
        // The empty part too, but not the number.
        assertTrue(changed > 38 * 8 / 2);
        // Halfway through a breath the bar looks as usual.
        when(client.getTickCount()).thenReturn(6);
        hud.effects.sample(client);
        draw();
        for (int y = plain.y; y < plain.y + plain.height; y++)
            for (int x = plain.x; x < plain.x + plain.width; x++) assertEquals(steady.getRGB(x, y), image.getRGB(x, y));
    }

    @Test
    public void prayerFlickLineCrossesThePrayerBarOncePerTick()
    {
        Rectangle area = draw();
        assertEquals(-1, flick(area));
        config.flick = PrayerFlick.PRAYING;
        assertEquals(-1, flick(area));
        when(client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE)).thenReturn(1);
        when(client.getGameCycle()).thenReturn(100);
        hud.effects.sample(client);
        assertEquals(1, flick(area));
        when(client.getGameCycle()).thenReturn(115);
        assertEquals(20, flick(area), 1);
        // It waits at the end when the next tick is late.
        when(client.getGameCycle()).thenReturn(130);
        assertEquals(38, flick(area));
        when(client.getGameCycle()).thenReturn(140);
        assertEquals(38, flick(area));
        hud.effects.sample(client);
        assertEquals(1, flick(area));
        when(client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE)).thenReturn(0);
        assertEquals(-1, flick(area));
        config.flick = PrayerFlick.ALWAYS;
        assertEquals(1, flick(area));
    }

    // Where the line is in the second bar, or -1. No other bar may have one.
    private int flick(Rectangle area)
    {
        draw();
        int found = -1;
        for (int y = area.y; y < area.y + area.height; y++)
        {
            for (int x = area.x; x < area.x + area.width; x++)
            {
                if (image.getRGB(x, y) != Color.MAGENTA.getRGB()) continue;
                assertTrue(y > area.y + CharacterBars.HEIGHT - 1 && y < area.y + 2 * CharacterBars.HEIGHT - 2);
                found = x - area.x;
            }
        }
        return found;
    }

    @Test
    public void barsUseTheChosenSizeAndKeepTheirBottomEdge()
    {
        Rectangle usual = draw();
        config.width = 80;
        config.tall = 20;
        Rectangle large = draw();
        assertEquals(80, large.width);
        assertEquals(4 * 20 - 3, large.height);
        assertEquals(usual.x + usual.width / 2, large.x + 40);
        assertEquals(usual.y + usual.height, large.y + large.height);
        assertEquals(large.y, (int) bars.top());
        config.tall = 8;
        draw();
        BufferedImage low = image;
        config.text = false;
        draw();
        // Too low for a number.
        for (int y = 0; y < 600; y++) for (int x = 0; x < 800; x++) assertEquals(low.getRGB(x, y), image.getRGB(x, y));
    }

    @Test
    public void fixedBarsIgnoreTheModelAndMovingBarsFollowIt()
    {
        Rectangle fixed = draw();
        when(player.getLogicalHeight()).thenReturn(300);
        when(player.getAnimationHeightOffset()).thenReturn(20);
        assertEquals(fixed, draw());
        config.fixed = false;
        Rectangle moving = draw();
        assertTrue(moving.y < fixed.y - 50);
        config.height = 12;
        assertEquals(moving.y - 12, draw().y);
        config.fixed = true;
        assertEquals(fixed.y - 12, draw().y);
    }

    @Test
    public void overheadIconsStayVisibleWithoutMovingFixedBarsDuringAnimations()
    {
        Rectangle usual = draw();
        when(player.getOverheadIcon()).thenReturn(HeadIcon.MELEE);
        Rectangle raised = draw();
        assertTrue(raised.y + raised.height <= usual.y + usual.height - 25);
        for (int height : new int[]{190, 180, 200})
        {
            when(player.getLogicalHeight()).thenReturn(height);
            assertEquals(raised, draw());
        }
        when(player.getOverheadIcon()).thenReturn(null);
        assertEquals(usual, draw());
        // Icons above a tall weapon already clear the bars.
        when(player.getLogicalHeight()).thenReturn(320);
        when(player.getOverheadIcon()).thenReturn(HeadIcon.MELEE);
        assertEquals(usual, draw());
    }

    @Test
    public void barsHideOutsideCombatWhenSuspendedAndInFixedClassic()
    {
        config.combat = true;
        assertNull(draw());
        config.combat = false;
        assertNotNull(draw());
        plugin.paused = true;
        assertNull(draw());
        plugin.paused = false;
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL);
        when(client.isResized()).thenReturn(false);
        assertNull(draw());
    }

    @Test
    public void coloursFollowEachState()
    {
        Rectangle area = draw();
        int[] rows = {area.y + 2, area.y + 11, area.y + 20, area.y + 29};
        int[] usual = new int[4];
        for (int i = 0; i < 4; i++) usual[i] = image.getRGB(area.x + 3, rows[i]);
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(20);
        when(client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE)).thenReturn(1);
        when(client.getVarpValue(VarPlayerID.OPTION_RUN)).thenReturn(1);
        when(client.getVarpValue(VarPlayerID.SA_ATTACK)).thenReturn(1);
        tick(1);
        draw();
        int[] active = new int[4];
        for (int i = 0; i < 4; i++)
        {
            active[i] = image.getRGB(area.x + 3, rows[i]);
            assertNotEquals(BLACK, active[i]);
            assertNotEquals(usual[i], active[i]);
        }
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(1_000_002);
        when(client.getVarbitValue(VarbitID.STAMINA_ACTIVE)).thenReturn(1);
        tick(2);
        draw();
        assertNotEquals(active[0], image.getRGB(area.x + 3, rows[0]));
        assertNotEquals(active[2], image.getRGB(area.x + 3, rows[2]));
        config.states = false;
        draw();
        for (int i = 0; i < 4; i++) assertEquals(usual[i], image.getRGB(area.x + 3, rows[i]));
    }

    @Test
    public void backgroundsMatchTheOrbsAndHideTheNativeHitpointsBar()
    {
        when(client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(0);
        Rectangle area = draw();
        // Shared lines look like the rest.
        for (int y = 0; y < 4; y++)
            assertEquals(StatusCells.EDGE.getRGB(), image.getRGB(area.x, area.y + y * (config.tall - 1)));
        assertFalse(solid(area, 5));
        when(player.getHealthRatio()).thenReturn(20);
        config.fixed = false;
        area = draw();
        assertTrue(solid(area, 5));
        assertFalse(solid(area, 3));
        // Nothing to cover while the game's bar is hidden.
        config.replace = true;
        assertEquals(area, draw());
        assertFalse(solid(area, 5));
        config.replace = false;
        config.hp = false;
        area = draw();
        assertFalse(solid(area, 5));
    }

    @Test
    public void numbersCanBeHidden()
    {
        Rectangle area = draw();
        assertTrue(contains(new Color(0xe1c079)));
        config.text = false;
        assertEquals(area, draw());
        assertFalse(contains(new Color(0xe1c079)));
    }

    private boolean contains(Color colour)
    {
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) if (image.getRGB(x, y) == colour.getRGB()) return true;
        return false;
    }

    // Whether the empty special attack bar at the bottom has an opaque pixel in this column.
    private boolean solid(Rectangle area, int x)
    {
        for (int y = 1; y < config.tall; y++)
            if (image.getRGB(area.x + x, area.y + area.height - y) >>> 24 == 255) return true;
        return false;
    }

    @Test
    public void aSpentTeleblockIsOver()
    {
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(60);
        tick(1);
        assertFalse(effects.active(Effect.TELEBLOCK));
    }

    @Test
    public void countersBecomeRemainingTicks()
    {
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(150);
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(-40);
        tick(10);
        assertEquals(50, effects.remaining(Effect.TELEBLOCK));
        assertFalse(effects.active(Effect.POISON) || effects.active(Effect.VENOM) || effects.active(Effect.DISEASE));
        tick(14);
        assertEquals(46, effects.remaining(Effect.TELEBLOCK));
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(100);
        tick(20);
        assertFalse(effects.active(Effect.TELEBLOCK));
        effects.reset();
        for (Effect effect : Effect.values()) assertFalse(effects.active(effect));
    }

    private void poison(int tick, int value, boolean hitsplat)
    {
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(value);
        if (hitsplat)
        {
            Hitsplat hit = mock(Hitsplat.class);
            when(hit.getHitsplatType()).thenReturn(value < 1_000_000 ? HitsplatID.POISON : HitsplatID.VENOM);
            effects.hit(hit);
        }
        tick(tick);
    }

    @Test
    public void poisonTimerWaitsForAHitAfterLogin()
    {
        when(client.getVarpValue(VarPlayerID.DISEASE)).thenReturn(5);
        poison(5, 20, false);
        assertEquals(StatusEffects.UNTIMED, effects.remaining(Effect.POISON));
        assertEquals(StatusEffects.UNTIMED, effects.remaining(Effect.DISEASE));
        // A stronger poison says nothing about the time.
        poison(7, 30, false);
        assertEquals(StatusEffects.UNTIMED, effects.remaining(Effect.POISON));
        poison(9, 29, false);
        assertEquals(1, effects.remaining(Effect.POISON));
        poison(10, 29, true);
        assertEquals(30, effects.remaining(Effect.POISON));
    }

    @Test
    public void diseaseCountsDownToItsNextHit()
    {
        tick(1);
        disease(2, 50, -1);
        assertEquals(31, effects.remaining(Effect.DISEASE));
        // Poison has its own timer.
        poison(12, 20, true);
        assertEquals(21, effects.remaining(Effect.DISEASE));
        assertEquals(31, effects.remaining(Effect.POISON));
        disease(32, 49, -1);
        assertEquals(1, effects.remaining(Effect.DISEASE));
        disease(33, 49, HitsplatID.DISEASE);
        assertEquals(30, effects.remaining(Effect.DISEASE));
        assertEquals(10, effects.remaining(Effect.POISON));
        // An inoculation bracelet blocks the hit but not the disease.
        disease(62, 48, -1);
        disease(63, 48, HitsplatID.DISEASE_BLOCKED);
        assertEquals(30, effects.remaining(Effect.DISEASE));
        disease(70, 0, -1);
        assertFalse(effects.active(Effect.DISEASE));
    }

    private void disease(int tick, int value, int hitsplat)
    {
        when(client.getVarpValue(VarPlayerID.DISEASE)).thenReturn(value);
        if (hitsplat >= 0)
        {
            Hitsplat hit = mock(Hitsplat.class);
            when(hit.getHitsplatType()).thenReturn(hitsplat);
            effects.hit(hit);
        }
        tick(tick);
    }

    @Test
    public void onlyRealHitsRestartThePoisonTimer()
    {
        poison(1, 0, false);
        poison(2, 20, false);
        assertEquals(31, effects.remaining(Effect.POISON));
        // Other attacks share the hitsplat.
        poison(10, 20, true);
        assertEquals(23, effects.remaining(Effect.POISON));
        poison(12, 30, false);
        assertEquals(21, effects.remaining(Effect.POISON));
        poison(14, 1_000_000, false);
        assertEquals(19, effects.remaining(Effect.VENOM));
        assertFalse(effects.active(Effect.POISON));
        poison(32, 1_000_001, false);
        assertEquals(1, effects.remaining(Effect.VENOM));
        poison(33, 1_000_001, true);
        assertEquals(30, effects.remaining(Effect.VENOM));
        // An antipoison turns venom into poison.
        poison(43, 25, false);
        assertEquals(20, effects.remaining(Effect.POISON));
        // A late hit waits, and one without a hitsplat uses the usual delay.
        poison(66, 25, false);
        assertEquals(1, effects.remaining(Effect.POISON));
        poison(67, 24, false);
        poison(68, 24, false);
        assertEquals(1, effects.remaining(Effect.POISON));
        poison(69, 24, false);
        assertEquals(29, effects.remaining(Effect.POISON));
        poison(70, 24, false);
        assertEquals(28, effects.remaining(Effect.POISON));
        // Curing it ends the timer, and the next poison starts a new one.
        poison(75, -5, false);
        assertFalse(effects.active(Effect.POISON));
        poison(80, 20, false);
        assertEquals(31, effects.remaining(Effect.POISON));
    }

    @Test
    public void poisonTimerCatchesUpAfterLag()
    {
        long[] seconds = {0};
        effects.time = () -> seconds[0] * 1_000_000_000L;
        poison(1, 0, false);
        poison(2, 20, false);
        // Five ticks passed in the game, but the client only counted one.
        seconds[0] = 3;
        poison(3, 20, false);
        assertEquals(26, effects.remaining(Effect.POISON));
        // The late ones can still arrive together.
        poison(7, 20, false);
        assertEquals(26, effects.remaining(Effect.POISON));
        seconds[0] = 6;
        poison(12, 20, false);
        assertEquals(21, effects.remaining(Effect.POISON));
    }

    @Test
    public void corruptionLearnsItsDrainIntervalAndBurnStartsUntimed()
    {
        when(client.getVarbitValue(VarbitID.CORRUPTION_TARGET_ITERATIONS)).thenReturn(3);
        tick(1);
        assertEquals(StatusEffects.UNTIMED, effects.remaining(Effect.CORRUPTION));
        when(client.getVarbitValue(VarbitID.CORRUPTION_CURRENT_ITERATIONS)).thenReturn(3);
        tick(2);
        assertFalse(effects.active(Effect.CORRUPTION));

        when(client.getVarbitValue(VarbitID.CORRUPTION_CURRENT_ITERATIONS)).thenReturn(0);
        tick(10);
        assertEquals(30, effects.remaining(Effect.CORRUPTION));
        tick(14);
        assertEquals(26, effects.remaining(Effect.CORRUPTION));
        when(client.getVarbitValue(VarbitID.CORRUPTION_CURRENT_ITERATIONS)).thenReturn(1);
        tick(15);
        assertEquals(10, effects.remaining(Effect.CORRUPTION));

        when(client.getVarbitValue(VarbitID.CORRUPTION_TARGET_ITERATIONS)).thenReturn(0);
        when(client.getVarbitValue(VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL)).thenReturn(8);
        tick(16);
        assertFalse(effects.active(Effect.CORRUPTION));
        assertEquals(StatusEffects.UNTIMED, effects.remaining(Effect.BURN));
    }

    private void burn(int tick, int total, int burns)
    {
        when(client.getVarbitValue(VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL)).thenReturn(total);
        when(client.getVarbitValue(VarbitID.PLAYER_OWN_BURN_DAMAGE_HITSPLAT_SIZE)).thenReturn(burns);
        tick(tick);
    }

    @Test
    public void burnTimeFollowsTheLongestOfOverlappingBurns()
    {
        burn(1, 0, 0);
        burn(2, 10, 1);
        assertEquals(40, effects.remaining(Effect.BURN));
        burn(6, 9, 1);
        burn(8, 9, 1);
        assertEquals(34, effects.remaining(Effect.BURN));
        // A second burn of ten joins the nine left of the first.
        burn(9, 19, 2);
        assertEquals(37, effects.remaining(Effect.BURN));
        for (int hit = 1; hit <= 9; hit++) burn(6 + 4 * hit, 19 - 2 * hit, hit == 9 ? 1 : 2);
        assertEquals(4, effects.remaining(Effect.BURN));
        burn(46, 0, 0);
        assertFalse(effects.active(Effect.BURN));

        // After login, overlapping burns can share the damage in several ways.
        effects.reset();
        burn(50, 12, 2);
        assertEquals(StatusEffects.UNTIMED, effects.remaining(Effect.BURN));
        burn(54, 3, 1);
        assertEquals(12, effects.remaining(Effect.BURN));
    }

    private void frozenMessage(ChatMessageType type)
    {
        ChatMessage message = new ChatMessage();
        message.setType(type);
        message.setMessage("<col=ef1020>You have been frozen!</col>");
        effects.message(client, message);
    }

    @Test
    public void freezeNeedsTheMessageForIceSpellsAndEndsOnMovement()
    {
        when(player.getWorldLocation()).thenReturn(new WorldPoint(3200, 3200, 0));
        tick(1);
        when(player.hasSpotAnim(361)).thenReturn(true);
        effects.graphic(client, player);
        assertFalse(effects.active(Effect.FREEZE));
        frozenMessage(ChatMessageType.PUBLICCHAT);
        assertFalse(effects.active(Effect.FREEZE));
        frozenMessage(ChatMessageType.GAMEMESSAGE);
        assertEquals(8, effects.remaining(Effect.FREEZE));
        tick(4);
        assertEquals(5, effects.remaining(Effect.FREEZE));
        when(player.getWorldLocation()).thenReturn(new WorldPoint(3201, 3200, 0));
        tick(5);
        assertFalse(effects.active(Effect.FREEZE));

        when(player.hasSpotAnim(361)).thenReturn(false);
        when(client.getTickCount()).thenReturn(6);
        frozenMessage(ChatMessageType.GAMEMESSAGE);
        assertEquals(32, effects.remaining(Effect.FREEZE));
        when(player.hasSpotAnim(367)).thenReturn(true);
        effects.graphic(client, player);
        assertEquals(24, effects.remaining(Effect.FREEZE));
        tick(30);
        assertFalse(effects.active(Effect.FREEZE));

        when(player.hasSpotAnim(367)).thenReturn(false);
        when(player.hasSpotAnim(179)).thenReturn(true);
        effects.graphic(client, player);
        assertFalse(effects.active(Effect.FREEZE));
        tick(35);
        effects.graphic(client, player);
        tick(45);
        effects.graphic(client, player);
        assertEquals(14, effects.remaining(Effect.FREEZE));
        frozenMessage(ChatMessageType.GAMEMESSAGE);
        assertEquals(14, effects.remaining(Effect.FREEZE));
        effects.death();
        tick(46);
        assertFalse(effects.active(Effect.FREEZE));
    }

    @Test
    public void graspAndTentacleFreezesUseTheirOwnLengths()
    {
        int[][] hits = {{1857, 2, 2}, {1860, 3, 2}, {1863, 4, 2}, {341, 8, 5}};
        int now = 10;
        for (int[] hit : hits)
        {
            when(player.hasSpotAnim(hit[0])).thenReturn(true);
            tick(now);
            effects.graphic(client, player);
            assertFalse(effects.active(Effect.FREEZE));
            frozenMessage(ChatMessageType.GAMEMESSAGE);
            assertEquals(hit[1], effects.remaining(Effect.FREEZE));
            tick(now + hit[1]);
            assertFalse(effects.active(Effect.FREEZE));
            when(player.hasSpotAnim(hit[0])).thenReturn(false);
            // The next bind only works once the immunity is over.
            when(player.hasSpotAnim(179)).thenReturn(true);
            tick(now + hit[1] + hit[2] - 1);
            effects.graphic(client, player);
            assertFalse(effects.active(Effect.FREEZE));
            tick(now + hit[1] + hit[2]);
            effects.graphic(client, player);
            assertTrue(effects.active(Effect.FREEZE));
            when(player.hasSpotAnim(179)).thenReturn(false);
            effects.death();
            now += 20;
        }
    }
}
