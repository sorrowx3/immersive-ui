package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.EffectTimer;
import com.immersiveui.ImmersiveUIConfig.IconAnchor;
import com.immersiveui.ImmersiveUIConfig.PanelSide;
import com.immersiveui.ImmersiveUIConfig.PanelVisibility;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.OverlayLayer;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class DebuffIconsTest
{
    private static final Color TIME = new Color(0xf2ece0), ENDING = new Color(0xffdd00);
    private final Client client = mock(Client.class);
    private final Player player = mock(Player.class);
    private final Widget side = mock(Widget.class);
    private final StatusEffects effects = new StatusEffects();
    private final Settings config = new Settings();
    private final ImmersiveUIPlugin plugin = new ImmersiveUIPlugin();
    private GameHud hud;
    private CharacterBars bars;
    private DebuffIcons icons;
    private BufferedImage image;

    private static final class Settings implements ImmersiveUIConfig
    {
        boolean show = true, bars, prayer = true, run, orbs, preview, fixed;
        IconAnchor anchor = IconAnchor.SIDE_PANEL;
        PanelSide place = PanelSide.ABOVE;
        PanelVisibility visibility = PanelVisibility.ALWAYS;
        EffectTimer timer = EffectTimer.TICKS;
        int tall = CharacterBars.OWN_HEIGHT, inset = 3, gap;

        @Override public boolean debuffIcons() { return show; }
        @Override public IconAnchor iconAnchor() { return anchor; }
        @Override public PanelVisibility iconVisibility() { return visibility; }
        @Override public boolean characterFixed() { return fixed; }
        @Override public boolean panelPreview() { return preview; }
        @Override public PanelSide iconSide() { return place; }
        @Override public EffectTimer panelTimer() { return timer; }
        @Override public boolean characterBars() { return bars; }
        @Override public boolean characterPrayer() { return prayer; }
        @Override public int characterBarHeight() { return tall; }
        @Override public boolean characterRun() { return run; }
        @Override public int characterGap() { return gap; }
        @Override public Anchor anchor() { return orbs ? Anchor.SIDE_PANEL : Anchor.NATIVE; }
        @Override public int orbInset() { return inset; }
    }

    @Before
    public void setup()
    {
        CharacterBarsTest.scene(client, player);
        for (Skill skill : new Skill[]{Skill.HITPOINTS, Skill.PRAYER})
        {
            when(client.getRealSkillLevel(skill)).thenReturn(60);
            when(client.getBoostedSkillLevel(skill)).thenReturn(60);
        }
        sprite(SpriteID.PvpwIcons._3, Color.BLUE);
        sprite(SpriteID.Hitmark.BURN_DAMAGE, Color.ORANGE);
        sprite(SpriteID.Hitmark.HITSPLAT_GREEN_POISON, Color.GREEN);
        sprite(SpriteID.Hitmark.HITSPLAT_DARK_GREEN_VENOM, Color.CYAN);
        sprite(SpriteID.Hitmark._3, Color.PINK);
        when(side.getRelativeX()).thenReturn(300);
        when(side.getRelativeY()).thenReturn(200);
        when(side.getWidth()).thenReturn(204);
        when(side.getHeight()).thenReturn(275);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(side);
        hud = new GameHud(client, config);
        GameSprites sprites = new GameSprites(client);
        icons = new DebuffIcons(plugin, client, config, hud, effects, sprites);
        bars = new CharacterBars(plugin, client, config, hud, new MeterColours(client, config, effects, sprites), icons);
        tick(1);
    }

    private void sprite(int id, Color colour)
    {
        BufferedImage picture = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = picture.createGraphics();
        g.setColor(colour);
        g.fillRect(0, 0, 24, 24);
        g.dispose();
        SpritePixels pixels = mock(SpritePixels.class);
        when(pixels.toBufferedImage()).thenReturn(picture);
        when(client.getSprites(any(), eq(id), eq(0))).thenReturn(new SpritePixels[]{pixels});
    }

    private void bit(int varbit, int value)
    {
        when(client.getVarbitValue(varbit)).thenReturn(value);
    }

    private void tick(int tick)
    {
        when(client.getTickCount()).thenReturn(tick);
        effects.sample(client, config.preview);
    }

    // The icons around the side panel, or the bars with those beside them.
    private Rectangle draw()
    {
        image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        if (config.bars) bars.render(g);
        else icons.render(g);
        g.dispose();
        return area(null);
    }

    private boolean contains(Color colour)
    {
        return area(colour) != null;
    }

    // Everything drawn, or only what has this colour.
    private Rectangle area(Color colour)
    {
        Rectangle area = null;
        for (int y = 0; y < image.getHeight(); y++)
        {
            for (int x = 0; x < image.getWidth(); x++)
            {
                if (colour == null ? image.getRGB(x, y) == 0 : image.getRGB(x, y) != colour.getRGB()) continue;
                if (area == null) area = new Rectangle(x, y, 1, 1);
                else area.add(new Rectangle(x, y, 1, 1));
            }
        }
        return area;
    }

    private void teleblock(int left)
    {
        bit(VarbitID.TELEBLOCK_CYCLES, left == 0 ? 0 : 100 + left);
    }

    private void burn(int damage)
    {
        bit(VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL, damage);
        bit(VarbitID.PLAYER_OWN_BURN_DAMAGE_HITSPLAT_SIZE, damage > 0 ? 1 : 0);
    }

    @Test
    public void everythingStartsOffAndAboveTheSidePanel()
    {
        ImmersiveUIConfig fresh = new ImmersiveUIConfig() {};
        assertFalse(fresh.debuffIcons() || fresh.panelPreview());
        assertEquals(IconAnchor.SIDE_PANEL, fresh.iconAnchor());
        assertEquals(PanelVisibility.ALWAYS, fresh.iconVisibility());
        assertEquals(PanelSide.ABOVE, fresh.iconSide());
        assertEquals(EffectTimer.SECONDS, fresh.panelTimer());
    }

    @Test
    public void rowsSitAboveAndBelowTheSidePanelWithTheTimesUnderneath()
    {
        assertNull(draw());
        assertEquals(OverlayLayer.ABOVE_SCENE, icons.getLayer());
        teleblock(120);
        burn(8);
        tick(2);
        draw();
        Rectangle first = area(Color.BLUE), second = area(Color.ORANGE);
        assertEquals(new Dimension(12, 12), first.getSize());
        assertEquals(first.y, second.y);
        assertTrue(second.x > first.x + first.width);
        assertTrue(first.x >= 300);
        // The icons and their times end as far from the panel as the status orbs.
        assertEquals(200 - 3 - 12, first.y + first.height);
        Rectangle time = area(TIME);
        assertTrue(time.y > first.y + first.height && time.y + time.height <= 197);
        config.timer = EffectTimer.OFF;
        draw();
        assertEquals(197, area(Color.BLUE).y + 12);
        assertFalse(contains(TIME));
        config.place = PanelSide.BELOW;
        draw();
        assertEquals(478, area(Color.BLUE).y);
        config.inset = 9;
        draw();
        assertEquals(484, area(Color.BLUE).y);
    }

    @Test
    public void columnsSitOnTheLeftAndRightWithTheTimesOutside()
    {
        teleblock(120);
        burn(8);
        tick(2);
        config.place = PanelSide.LEFT;
        draw();
        Rectangle first = area(Color.BLUE), second = area(Color.ORANGE);
        assertEquals(297, first.x + first.width);
        assertEquals(200, first.y);
        assertEquals(first.x, second.x);
        assertEquals(first.y + 15, second.y);
        assertTrue(area(TIME).x + area(TIME).width <= first.x);
        config.place = PanelSide.RIGHT;
        draw();
        first = area(Color.BLUE);
        assertEquals(507, first.x);
        assertTrue(area(TIME).x >= first.x + first.width);
        // No room on the right.
        when(side.getRelativeX()).thenReturn(596);
        draw();
        assertEquals(593, area(Color.BLUE).x + 12);
        assertTrue(area(TIME).x < area(Color.BLUE).x);
    }

    @Test
    public void iconsStayWhileThePanelIsClosedAndHideWhileSuspended()
    {
        teleblock(120);
        tick(2);
        Rectangle open = draw();
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        assertEquals(open, draw());
        plugin.paused = true;
        assertNull(draw());
        plugin.paused = false;
        config.show = false;
        assertNull(draw());
    }

    @Test
    public void visibilityAndAttachToApplyToTheIconsAndTheirExample()
    {
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_CONTAINER)).thenReturn(side);
        hud.modern = true;
        for (boolean preview : new boolean[]{false, true})
        {
            config.preview = preview;
            config.visibility = PanelVisibility.ALWAYS;
            when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(3);
            teleblock(120);
            tick(2);
            // The teleblock of the example.
            tick(2 + 24);
            for (boolean overhead : new boolean[]{false, true})
            {
                config.bars = overhead;
                config.anchor = overhead ? IconAnchor.OVERHEAD_BARS : IconAnchor.SIDE_PANEL;
                assertShown(true);
                config.anchor = overhead ? IconAnchor.SIDE_PANEL : IconAnchor.OVERHEAD_BARS;
                assertShown(false);
                config.anchor = overhead ? IconAnchor.OVERHEAD_BARS : IconAnchor.SIDE_PANEL;
                config.visibility = PanelVisibility.WITH_PANEL;
                assertShown(true);
                when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
                assertShown(false);
                when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(3);
                // Only the example shows without a fight.
                config.visibility = PanelVisibility.IN_COMBAT;
                assertShown(preview);
                config.visibility = PanelVisibility.ALWAYS;
                config.show = false;
                assertShown(false);
                config.show = true;
            }
        }
    }

    private void assertShown(boolean shown)
    {
        draw();
        assertEquals(shown, contains(Color.BLUE));
    }

    @Test
    public void overheadIconsSitOnEverySideAndClearOfTheGamesOwnIcons()
    {
        config.bars = true;
        config.anchor = IconAnchor.OVERHEAD_BARS;
        teleblock(120);
        burn(8);
        tick(2);
        for (boolean fixed : new boolean[]{false, true})
        {
            config.fixed = fixed;
            for (boolean prayer : new boolean[]{false, true})
            {
                when(player.getOverheadIcon()).thenReturn(prayer ? net.runelite.api.HeadIcon.MELEE : null);
                config.show = false;
                draw();
                Rectangle alone = draw();
                config.show = true;
                int game = CharacterBars.overhead(client, player, player.getLocalLocation()).getY() - 6;
                Rectangle head = new Rectangle(388, game - 25, 24, 25);
                for (PanelSide place : PanelSide.values())
                {
                    config.place = place;
                    draw();
                    Rectangle first = area(Color.BLUE), second = area(Color.ORANGE), time = area(TIME);
                    Rectangle row = first.union(second).union(time);
                    String at = place + " " + fixed + " " + prayer;
                    assertFalse(at, row.intersects(alone));
                    if (prayer) assertFalse(at, row.intersects(head));
                    // They share a column. The first is at the top bar, or else closest to the bars.
                    assertEquals(at, first.x, second.x);
                    if (place == PanelSide.ABOVE) assertEquals(at, first.y - 13, second.y);
                    else assertEquals(at, first.y + (place == PanelSide.BELOW ? 13 : 11), second.y);
                    // Each time follows its icon.
                    assertTrue(at, time.x > first.x + 11);
                    if (place == PanelSide.LEFT) assertTrue(at, row.getMaxX() <= alone.x);
                    if (place == PanelSide.RIGHT) assertTrue(at, row.x >= alone.getMaxX());
                    if (place == PanelSide.ABOVE) assertTrue(at, row.getMaxY() <= alone.y);
                    if (place == PanelSide.BELOW) assertTrue(at, row.y >= alone.getMaxY());
                    if (place == PanelSide.ABOVE || place == PanelSide.BELOW)
                        assertEquals(at, alone.getCenterX(), row.getCenterX(), 6);
                }
            }
        }
    }

    @Test
    public void iconsSitOutsideTheOrbsAndStayThereWhileTheOrbsAreHidden()
    {
        Widget orb = mock(Widget.class);
        when(client.getWidget(InterfaceID.Orbs.ORB_HEALTH)).thenReturn(orb);
        when(orb.getBounds()).thenReturn(new Rectangle(300, 161, 140, 36));
        config.orbs = true;
        config.timer = EffectTimer.OFF;
        teleblock(120);
        tick(2);
        Rectangle outside = draw();
        assertEquals(158, outside.y + outside.height);
        when(orb.isHidden()).thenReturn(true);
        assertEquals(outside, draw());
        // Another setting can hide them for good.
        hud.orbs.forgetOrbs();
        Rectangle free = draw();
        assertEquals(197, free.y + free.height);
        // Below the first icon of the column, but still in its way.
        when(orb.isHidden()).thenReturn(false);
        when(orb.getBounds()).thenReturn(new Rectangle(261, 300, 36, 140));
        config.place = PanelSide.LEFT;
        Rectangle left = draw();
        assertEquals(258, left.x + left.width);
    }

    @Test
    public void iconsLineUpWithClassicsInventoryAndTabs()
    {
        Widget menu = mock(Widget.class);
        when(menu.getRelativeX()).thenReturn(300);
        when(menu.getRelativeY()).thenReturn(200);
        when(menu.getWidth()).thenReturn(241);
        when(menu.getHeight()).thenReturn(334);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        when(client.getWidget(InterfaceID.ToplevelOsrsStretch.SIDE_MENU)).thenReturn(menu);
        config.timer = EffectTimer.OFF;
        teleblock(120);
        tick(2);
        config.place = PanelSide.RIGHT;
        draw();
        assertEquals(new Rectangle(541, 237, 12, 12), area(Color.BLUE));
        config.place = PanelSide.LEFT;
        draw();
        assertEquals(new Rectangle(288, 237, 12, 12), area(Color.BLUE));
        config.place = PanelSide.BELOW;
        draw();
        assertEquals(537, area(Color.BLUE).y);
    }

    @Test
    public void nothingMovesWhileTheNumbersChangeOrAnotherDebuffStarts()
    {
        for (EffectTimer timer : new EffectTimer[]{EffectTimer.TICKS, EffectTimer.SECONDS})
        {
            config.timer = timer;
            for (boolean overhead : new boolean[]{false, true})
            {
                attach(overhead);
                for (PanelSide place : PanelSide.values())
                {
                    config.place = place;
                    Rectangle first = null;
                    // At the bars, a time under a minute takes up less room.
                    for (int left : overhead ? new int[]{98, 20, 10, 9, 1} : new int[]{500, 211, 120, 99, 20, 10, 9, 1})
                    {
                        for (int damage : new int[]{0, 8})
                        {
                            teleblock(left);
                            burn(damage);
                            tick(2);
                            draw();
                            Rectangle now = area(Color.BLUE);
                            // The icon below covers the line that they share.
                            if (first == null) first = now;
                            assertEquals(timer + " " + place + " " + left, first.getLocation(), now.getLocation());
                            assertEquals(first.width, now.width);
                            assertEquals(damage > 0, contains(Color.ORANGE));
                        }
                    }
                }
            }
        }
    }

    @Test
    public void iconsLineUpWithTheOverheadBarsAndNeverMoveThem()
    {
        attach(true);
        // The larger numbers start at 18.
        for (int tall : new int[]{8, 10, 12, 17, 18, 30})
        {
            config.tall = tall;
            config.show = false;
            Rectangle alone = draw();
            assertEquals(2 * tall - 1, alone.height);
            BufferedImage without = image;
            config.show = true;
            teleblock(120);
            burn(8);
            tick(2);
            Rectangle all = draw();
            Rectangle first = area(Color.BLUE), second = area(Color.ORANGE);
            // One beside each bar. They share a line, like the bars, and the second one covers it.
            assertEquals(new Rectangle(alone.x + alone.width + 3, alone.y, tall, tall - 1), first);
            assertEquals(new Rectangle(first.x, alone.y + tall - 1, tall, tall), second);
            if (tall >= 10)
            {
                assertEquals(alone.y, all.y);
                assertEquals(alone.height, all.height);
            }
            Rectangle time = area(TIME);
            assertTrue(time.x >= first.x + first.width);
            for (int y = alone.y; y < alone.y + alone.height; y++)
                for (int x = alone.x; x < alone.x + alone.width; x++) assertEquals(without.getRGB(x, y), image.getRGB(x, y));
        }
        config.tall = 12;
        // The icons keep their size when the camera zooms, like the bars.
        for (int zoom : new int[]{200, 512, 1400})
        {
            when(client.getScale()).thenReturn(zoom);
            draw();
            assertEquals(new Dimension(12, 12), area(Color.ORANGE).getSize());
        }
        // A single bar has them in one row. Without timers they close up.
        config.prayer = false;
        config.show = false;
        Rectangle single = draw();
        config.show = true;
        draw();
        assertEquals(single.y, area(Color.BLUE).y);
        assertEquals(single.y, area(Color.ORANGE).y);
        int apart = area(Color.ORANGE).x;
        config.timer = EffectTimer.OFF;
        draw();
        assertFalse(contains(TIME));
        assertTrue(area(Color.ORANGE).x < apart);
        assertEquals(area(Color.BLUE).x + 15, area(Color.ORANGE).x);
        config.timer = EffectTimer.TICKS;
        // Without bars there is nothing beside them.
        config.bars = false;
        Graphics2D g = image.createGraphics();
        bars.render(g);
        g.dispose();
        config.show = false;
        assertNull(draw());
    }

    @Test
    public void theDebuffsKeepTheirOrder()
    {
        config.timer = EffectTimer.OFF;
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(3);
        when(client.getVarpValue(VarPlayerID.DISEASE)).thenReturn(5);
        teleblock(300);
        burn(8);
        tick(2);
        for (boolean overhead : new boolean[]{false, true})
        {
            attach(overhead);
            // One bar, so one row.
            config.prayer = false;
            assertOrder(Color.BLUE, Color.ORANGE, Color.GREEN, Color.PINK);
        }
        // The time left does not change the order.
        teleblock(3);
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(1);
        tick(3);
        assertOrder(Color.BLUE, Color.ORANGE, Color.GREEN, Color.PINK);
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(1_000_000);
        tick(4);
        assertOrder(Color.BLUE, Color.ORANGE, Color.CYAN, Color.PINK);
    }

    @Test
    public void iconsStackBesideTheirBarsAndThenStartAnotherColumn()
    {
        attach(true);
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(3);
        when(client.getVarpValue(VarPlayerID.DISEASE)).thenReturn(5);
        teleblock(300);
        burn(8);
        tick(2);
        for (EffectTimer timer : EffectTimer.values())
        {
            config.timer = timer;
            for (PanelSide place : PanelSide.values())
            {
                config.place = place;
                draw();
                Rectangle one = area(Color.BLUE), two = area(Color.ORANGE), three = area(Color.GREEN), four = area(Color.PINK);
                String at = timer + " " + place;
                assertTrue(at, one.x == two.x && three.x == four.x && one.y == three.y && two.y == four.y && one.y != two.y);
                assertTrue(at, place == PanelSide.LEFT ? three.x + 12 < one.x : one.x + 12 < three.x);
            }
        }
        // Three bars, set apart, fit three in the first column. Above them there are still two rows.
        config.run = true;
        config.gap = 4;
        config.place = PanelSide.RIGHT;
        draw();
        Rectangle one = area(Color.BLUE), two = area(Color.ORANGE), three = area(Color.GREEN), four = area(Color.PINK);
        assertTrue(one.x == two.x && two.x == three.x && one.x < four.x && one.y == four.y);
        assertEquals(one.y + 15, two.y);
        assertEquals(two.y + 15, three.y);
        config.place = PanelSide.ABOVE;
        draw();
        assertEquals(area(Color.BLUE).y, area(Color.GREEN).y);
        assertEquals(area(Color.BLUE).y - 13, area(Color.PINK).y);
    }

    private void attach(boolean overhead)
    {
        config.bars = overhead;
        config.anchor = overhead ? IconAnchor.OVERHEAD_BARS : IconAnchor.SIDE_PANEL;
        config.place = overhead ? PanelSide.RIGHT : PanelSide.ABOVE;
    }

    private void assertOrder(Color... order)
    {
        draw();
        for (int i = 1; i < order.length; i++)
            assertTrue(i + "", contains(order[i]) && area(order[i - 1]).x + area(order[i - 1]).width <= area(order[i]).x);
    }

    @Test
    public void onlyAnEffectAboutToEndTurnsYellow()
    {
        teleblock(10);
        tick(2);
        draw();
        assertTrue(contains(TIME));
        assertFalse(contains(ENDING));
        tick(3);
        draw();
        assertTrue(contains(ENDING));
        assertFalse(contains(TIME));
        teleblock(0);
        // Two hits of poison left, then one. Venom never ends by itself.
        for (int[] poison : new int[][]{{2, 0}, {1, 1}, {1_000_003, 0}})
        {
            when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(0);
            tick(100);
            when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(poison[0]);
            tick(101);
            draw();
            assertTrue(contains(poison[0] < 1_000_000 ? Color.GREEN : Color.CYAN));
            assertTrue(contains(TIME));
            assertFalse(contains(ENDING));
            tick(101 + 28);
            draw();
            assertEquals(poison[1] == 1, contains(ENDING));
            assertEquals(poison[1] == 0, contains(TIME));
        }
    }

    @Test
    public void diseaseHasATime()
    {
        tick(1);
        for (int[] disease : new int[][]{{2, 0}, {1, 1}})
        {
            when(client.getVarpValue(VarPlayerID.DISEASE)).thenReturn(0);
            tick(100 * disease[0]);
            when(client.getVarpValue(VarPlayerID.DISEASE)).thenReturn(disease[0]);
            tick(100 * disease[0] + 1);
            draw();
            assertTrue(contains(Color.PINK) && contains(TIME));
            tick(100 * disease[0] + 28);
            draw();
            assertEquals(disease[1] == 1, contains(ENDING));
        }
    }

    @Test
    public void immunityAndStaminaHaveNoIcon()
    {
        // Teleblock immunity, poison immunity and a stamina potion.
        bit(VarbitID.TELEBLOCK_CYCLES, 80);
        bit(VarbitID.STAMINA_ACTIVE, 1);
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(-40);
        tick(3);
        assertNull(draw());
    }

    @Test
    public void previewPlaysEveryDebuffInTheChosenPlace()
    {
        teleblock(500);
        config.preview = true;
        MeterColours colours = new MeterColours(client, config, effects, new GameSprites(client));
        for (boolean overhead : new boolean[]{false, true})
        {
            attach(overhead);
            List<StatusEffects.Effect> effectsLeft = new ArrayList<>(List.of(StatusEffects.Effect.values()));
            java.util.Set<Color> hitpoints = new java.util.HashSet<>(), run = new java.util.HashSet<>();
            boolean ended = false;
            for (int i = 0; i < EffectPreview.LOOP; i++)
            {
                tick(2 + i);
                effectsLeft.removeIf(effects::active);
                hitpoints.add(colours.of(ImmersiveUIConfig.Meter.HITPOINTS));
                run.add(colours.of(ImmersiveUIConfig.Meter.RUN));
                draw();
                ended |= effects.ending(StatusEffects.Effect.POISON, 9);
                assertEquals(effects.active(StatusEffects.Effect.TELEBLOCK), contains(Color.BLUE));
                assertEquals(effects.active(StatusEffects.Effect.VENOM), contains(Color.CYAN));
            }
            assertTrue(effectsLeft.isEmpty() && ended);
            // Poison, venom, disease and none, then with and without stamina.
            assertEquals(4, hitpoints.size());
            assertEquals(2, run.size());
        }
        // The real teleblock was tracked all along.
        config.preview = false;
        attach(false);
        tick(150);
        draw();
        assertTrue(contains(Color.BLUE));
        assertEquals(500 - 148, effects.remaining(StatusEffects.Effect.TELEBLOCK));
    }

    @Test
    public void theExampleIsMarkedOutsideTheIconsOnEverySide()
    {
        config.preview = true;
        config.timer = EffectTimer.OFF;
        // Only disease at first, which has no time either way.
        for (PanelSide place : PanelSide.values())
        {
            config.place = place;
            tick(2);
            draw();
            Rectangle icon = area(Color.PINK), mark = area(ENDING);
            assertTrue(place + "", mark.width > icon.width && !mark.intersects(icon));
            assertFalse(mark.intersects(new Rectangle(300, 200, 204, 275)));
            assertEquals(place == PanelSide.BELOW, mark.y > icon.y);
            assertEquals(place == PanelSide.LEFT, mark.x < icon.x);
        }
        attach(true);
        for (PanelSide place : PanelSide.values())
        {
            config.place = place;
            draw();
            Rectangle icon = area(Color.PINK), mark = area(ENDING);
            assertFalse(place + "", mark.intersects(icon));
            assertEquals(place == PanelSide.BELOW, mark.y > icon.y);
        }
    }

    @Test
    public void placesStepOverObstaclesAndUseTheOtherSideWithoutRoom()
    {
        Rectangle side = new Rectangle(500, 300, 200, 250);
        Dimension column = new Dimension(40, 100), row = new Dimension(100, 38);
        List<Rectangle> none = new ArrayList<>();
        assertEquals(new Rectangle(457, 300, 40, 100), beside(side, column, PanelSide.LEFT, none));
        assertEquals(new Rectangle(703, 300, 40, 100), beside(side, column, PanelSide.RIGHT, none));
        assertEquals(new Rectangle(500, 259, 100, 38), beside(side, row, PanelSide.ABOVE, none));
        assertEquals(new Rectangle(500, 553, 100, 38), beside(side, row, PanelSide.BELOW, none));
        // Orbs that only a longer column would reach still count.
        Rectangle far = new Rectangle(450, 480, 50, 60);
        assertEquals(new Rectangle(407, 300, 40, 100), beside(side, column, PanelSide.LEFT, List.of(far)));
        // In either order, tabs next to the panel and orbs beyond them.
        Rectangle tabs = new Rectangle(500, 264, 200, 36), orbs = new Rectangle(500, 221, 200, 40);
        for (List<Rectangle> both : List.of(List.of(tabs, orbs), List.of(orbs, tabs)))
            assertEquals(new Rectangle(500, 180, 100, 38), beside(side, row, PanelSide.ABOVE, both));
        Rectangle corner = new Rectangle(600, 350, 200, 250);
        assertEquals(new Rectangle(557, 350, 40, 100), beside(corner, column, PanelSide.RIGHT, none));
        assertEquals(new Rectangle(600, 309, 100, 38), beside(corner, row, PanelSide.BELOW, none));
        for (PanelSide position : PanelSide.values()) assertEquals(position, position.opposite().opposite());
    }

    private static Rectangle beside(Rectangle side, Dimension size, PanelSide position, List<Rectangle> obstacles)
    {
        return HudMath.beside(side, size, position, 3, obstacles, 800, 600);
    }

    @Test
    public void timesStayShortAndIconsLoseTheirPadding()
    {
        assertEquals("1:12", DebuffIcons.time(120, EffectTimer.SECONDS));
        assertEquals("6", DebuffIcons.time(10, EffectTimer.SECONDS));
        assertEquals("10", DebuffIcons.time(10, EffectTimer.TICKS));
        assertEquals("1:05", DebuffIcons.time(108, EffectTimer.SECONDS));
        assertEquals("?", DebuffIcons.time(StatusEffects.UNTIMED, EffectTimer.SECONDS));
        assertNull(DebuffIcons.time(10, EffectTimer.OFF));
        BufferedImage padded = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
        assertNull(DebuffIcons.trim(padded));
        padded.setRGB(5, 6, 0xffffffff);
        padded.setRGB(24, 26, 0xffffffff);
        BufferedImage trimmed = DebuffIcons.trim(padded);
        assertEquals(20, trimmed.getWidth());
        assertEquals(21, trimmed.getHeight());
    }

    @Test
    public void iconsShrinkWithoutDarkEdgesAndGrowToTheGivenSize()
    {
        BufferedImage icon = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
        for (int y = 2; y < 22; y++) for (int x = 2; x < 22; x++) if (x + y < 24) icon.setRGB(x, y, 0xff40c080);
        BufferedImage small = DebuffIcons.fit(icon, 14);
        assertEquals(14, small.getWidth());
        assertEquals(14, small.getHeight());
        assertEquals(0xff40c080, small.getRGB(0, 0));
        assertEquals(0, small.getRGB(13, 13));
        for (int y = 0; y < 14; y++)
            for (int x = 0; x < 14; x++) if (small.getRGB(x, y) != 0) assertEquals(0x40c080, small.getRGB(x, y) & 0xffffff);
        assertEquals(30, DebuffIcons.fit(icon, 30).getWidth());
        assertEquals(45, DebuffIcons.fit(icon, 45).getWidth());
    }
}
