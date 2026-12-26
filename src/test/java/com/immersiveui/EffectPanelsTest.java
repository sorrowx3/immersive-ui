package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.EffectTimer;
import com.immersiveui.ImmersiveUIConfig.PanelAnchor;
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

public class EffectPanelsTest
{
    private static final Color HARM = new Color(0xdd0000), HELP = new Color(0x00bb00), ENDING = new Color(0xffdd00),
        COOLDOWN = new Color(0xc8c8c8);
    private final Client client = mock(Client.class);
    private final Player player = mock(Player.class);
    private final StatusEffects effects = new StatusEffects();
    private final BuffTracker buffs = new BuffTracker();
    private final Settings config = new Settings();
    private final ImmersiveUIPlugin plugin = new ImmersiveUIPlugin();
    private GameHud hud;
    private CharacterBars bars;
    private EffectPanels panels;
    private BufferedImage image;

    private static final class Settings implements ImmersiveUIConfig
    {
        boolean buffs = true, debuffs = true, icons = true, preview, teleblock = true, background = true, include = true;
        PanelAnchor anchor = PanelAnchor.CHARACTER;
        PanelSide buffSide = PanelSide.LEFT, debuffSide = PanelSide.RIGHT;
        PanelVisibility visibility = PanelVisibility.ALWAYS;
        boolean bars, orbs;
        EffectTimer timer = EffectTimer.TICKS;
        int size = 14, distance, transparency = 60, inset = 3;
        OrbStyle style = OrbStyle.NATIVE;

        @Override public boolean buffPanel() { return buffs; }
        @Override public boolean debuffPanel() { return debuffs; }
        @Override public boolean panelBackground() { return background; }
        @Override public int panelTransparency() { return transparency; }
        @Override public boolean panelIcons() { return icons; }
        @Override public PanelVisibility panelVisibility() { return visibility; }
        @Override public boolean characterBars() { return bars; }
        @Override public Anchor anchor() { return orbs ? Anchor.SIDE_PANEL : Anchor.NATIVE; }
        @Override public boolean panelPreview() { return preview; }
        @Override public EffectTimer panelTimer() { return timer; }
        @Override public PanelAnchor buffAnchor() { return anchor; }
        @Override public PanelAnchor debuffAnchor() { return anchor; }
        @Override public PanelSide buffSide() { return buffSide; }
        @Override public PanelSide debuffSide() { return debuffSide; }
        @Override public int debuffDistance() { return distance; }
        @Override public int orbInset() { return inset; }
        @Override public OrbStyle orbStyle() { return style; }
        @Override public boolean includeBuffs() { return include; }
        @Override public int panelSize() { return size; }
        @Override public boolean effectTeleblock() { return teleblock; }
    }

    @Before
    public void setup()
    {
        CharacterBarsTest.scene(client, player);
        sprite(SpriteID.PvpwIcons._3, Color.BLUE);
        sprite(SpriteID.Hitmark.BURN_DAMAGE, Color.ORANGE);
        sprite(SpriteID.LunarMagicOn.VENGEANCE, Color.RED);
        sprite(SpriteID.LunarMagicOn.VENGEANCE_OTHER, Color.WHITE);
        sprite(SpriteID.MagicNecroOn.GREATER_CORRUPTION, new Color(200, 100, 50));
        hud = new GameHud(client, config);
        bars = new CharacterBars(plugin, client, config, hud, new MeterColours(client, config, effects, new GameSprites(client)));
        panels = new EffectPanels(plugin, client, config, hud, bars, effects, buffs, null, new GameSprites(client));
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
        effects.sample(client);
        buffs.sample(client);
    }

    private Rectangle draw()
    {
        image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        panels.render(g);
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

    private boolean contains(Color colour)
    {
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) if (image.getRGB(x, y) == colour.getRGB()) return true;
        return false;
    }

    @Test
    public void columnsSitOnEachSideOfTheCharacterAndIgnoreItsModel()
    {
        assertNull(draw());
        assertEquals(OverlayLayer.ABOVE_SCENE, panels.getLayer());
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        tick(2);
        Rectangle right = draw();
        assertTrue(right.x >= 440);
        assertEquals(16, right.height);
        assertTrue(contains(Color.BLUE) && contains(HARM));
        when(player.getLogicalHeight()).thenReturn(320);
        assertEquals(right, draw());
        config.distance = 15;
        assertEquals(right.x + 15, draw().x);
        config.distance = 0;
        bit(VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL, 8);
        tick(3);
        assertEquals(31, draw().height);
        config.debuffSide = PanelSide.LEFT;
        Rectangle left = draw();
        assertTrue(left.x + left.width <= 360);
        // Three rows are level with the middle of the character.
        assertEquals(350, left.y + 46 / 2, 1);
        config.size = 48;
        assertEquals(99, draw().height);
        config.debuffs = false;
        assertNull(draw());
    }

    @Test
    public void iconsAreEquallyFarFromTheCharacterOnBothSides()
    {
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        config.buffs = false;
        int middle = CharacterBars.project(client, player, player.getLocalLocation(), CharacterBars.HEAD).getX();
        for (boolean background : new boolean[]{true, false})
        {
            config.background = background;
            for (EffectTimer timer : EffectTimer.values())
            {
                config.timer = timer;
                tick(2);
                config.debuffSide = PanelSide.RIGHT;
                draw();
                Rectangle right = area(Color.BLUE);
                config.debuffSide = PanelSide.LEFT;
                draw();
                Rectangle left = area(Color.BLUE);
                assertEquals(right.x - middle, middle - left.x - left.width);
                if (timer == EffectTimer.OFF) continue;
                assertTrue(area(HARM).x + area(HARM).width < left.x);
                // The last digit stays put while the time runs.
                int end = area(HARM).x + area(HARM).width;
                bit(VarbitID.TELEBLOCK_CYCLES, 200);
                tick(3);
                draw();
                assertEquals(end, area(HARM).x + area(HARM).width);
                assertEquals(left, area(Color.BLUE));
                bit(VarbitID.TELEBLOCK_CYCLES, 220);
            }
        }
    }

    @Test
    public void panelsKeepCloseToTheCharacterAtEveryZoomAndCameraAngle()
    {
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        tick(2);
        int last = 0;
        for (int zoom : new int[]{100, 500, 1000, 1700})
        {
            when(client.getScale()).thenReturn(zoom);
            int gap = draw().x - 400;
            // 20 pixels from the edge of the tile, 64 units at a distance of 1,000.
            assertEquals(20 + 64 * zoom / 1000, gap, 2);
            assertTrue(gap >= last);
            last = gap;
        }
        when(client.getScale()).thenReturn(1000);
        Rectangle north = draw();
        // Look west from the east side of the player.
        when(client.getCameraX()).thenReturn(7464);
        when(client.getCameraY()).thenReturn(6464);
        when(client.getCameraFpX()).thenReturn(7464f);
        when(client.getCameraFpY()).thenReturn(6464f);
        when(client.getCameraYaw()).thenReturn(4096);
        when(client.getCameraFpYaw()).thenReturn((float) (Math.PI / 2));
        assertEquals(north.x, draw().x, 2);
    }

    @Test
    public void theGapIsSteadyWhileTheCameraTurns()
    {
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        tick(2);
        for (boolean gpu : new boolean[]{true, false})
        {
            when(client.isGpu()).thenReturn(gpu);
            for (PanelSide position : new PanelSide[]{PanelSide.LEFT, PanelSide.RIGHT})
            {
                config.debuffSide = position;
                Integer gap = null;
                for (int yaw = 0; yaw < 16384; yaw += 151)
                {
                    orbit(yaw);
                    // The same anchor as the hitpoints bar, so any other movement would show against it.
                    int middle = CharacterBars.project(client, player, player.getLocalLocation(), CharacterBars.HEAD).getX();
                    int now = draw().x - middle;
                    if (gap != null) assertEquals("yaw " + yaw, (int) gap, now);
                    gap = now;
                }
            }
        }
    }

    // Look down past the player's shoulder from 1,000 units away.
    private void orbit(int yaw)
    {
        double angle = yaw * Math.PI / 8192, pitch = 2000 * Math.PI / 8192, back = 1000 * Math.cos(pitch), side = 45;
        double x = 6464 + back * Math.sin(angle) + side * Math.cos(angle), y = 6464 - back * Math.cos(angle) + side * Math.sin(angle);
        double z = -100 - 1000 * Math.sin(pitch);
        when(client.getCameraZ()).thenReturn((int) Math.round(z));
        when(client.getCameraFpZ()).thenReturn((float) z);
        when(client.getCameraPitch()).thenReturn(2000);
        when(client.getCameraFpPitch()).thenReturn((float) pitch);
        when(client.getCameraX()).thenReturn((int) Math.round(x));
        when(client.getCameraY()).thenReturn((int) Math.round(y));
        when(client.getCameraFpX()).thenReturn((float) x);
        when(client.getCameraFpY()).thenReturn((float) y);
        when(client.getCameraYaw()).thenReturn(yaw);
        when(client.getCameraFpYaw()).thenReturn((float) angle);
    }

    @Test
    public void panelsStayOnScreenAndApartWhenZoomedIn()
    {
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        bit(VarbitID.VENGEANCE_REBOUND, 1);
        tick(2);
        when(client.getScale()).thenReturn(8000);
        config.debuffSide = PanelSide.LEFT;
        Rectangle both = draw();
        assertEquals(0, both.x);
        assertTrue(both.width > 16 + 16);
        assertEquals(0, image.getRGB((both.width - 3) / 2 + 1, both.y + 8));
        config.buffSide = config.debuffSide = PanelSide.RIGHT;
        both = draw();
        assertEquals(800, both.x + both.width);
        assertEquals(0, image.getRGB(800 - (both.width - 3) / 2 - 2, both.y + 8));
    }

    @Test
    public void theBackgroundIsOptionalAndNothingMovesWithoutIt()
    {
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        tick(2);
        Rectangle with = draw();
        BufferedImage before = image;
        config.transparency = 0;
        assertEquals(with, draw());
        assertEquals(255, image.getRGB(with.x + 1, with.y + 1) >>> 24);
        config.transparency = 100;
        Rectangle clear = draw();
        config.background = false;
        Rectangle without = draw();
        assertEquals(clear, without);
        assertTrue(with.contains(without) && !with.equals(without));
        assertTrue(contains(Color.BLUE) && contains(HARM));
        for (int y = 0; y < 600; y++)
            for (int x = 0; x < 800; x++)
                if (image.getRGB(x, y) >>> 24 == 255) assertEquals(before.getRGB(x, y), image.getRGB(x, y));
    }

    @Test
    public void immunityIsAGreenBuffWithTheIconOfItsDebuff()
    {
        bit(VarbitID.TELEBLOCK_CYCLES, 80);
        tick(2);
        assertTrue(draw().x < 360);
        assertTrue(contains(Color.BLUE) && contains(HELP));
        assertFalse(contains(HARM));
        config.buffs = false;
        assertNull(draw());
    }

    @Test
    public void vengeanceIsRedWithoutANumberThenWhiteWithAGreyCooldown()
    {
        bit(VarbitID.VENGEANCE_REBOUND, 1);
        bit(VarbitID.VENGEANCE_TIMELIMIT, 1);
        tick(2);
        Rectangle active = draw();
        assertEquals(16, active.height);
        assertTrue(contains(Color.RED));
        bit(VarbitID.VENGEANCE_REBOUND, 0);
        tick(3);
        assertEquals(active, draw());
        assertTrue(contains(Color.WHITE) && contains(COOLDOWN));
        assertFalse(contains(Color.RED));
        bit(VarbitID.VENGEANCE_TIMELIMIT, 0);
        tick(52);
        assertEquals(active, draw());
        assertTrue(contains(Color.WHITE));
        tick(52 + 17);
        assertNull(draw());
    }

    @Test
    public void cooldownDarkensTheIconAndTheEndTurnsYellow()
    {
        bit(VarbitID.ARCEUUS_CORRUPTION_COOLDOWN, 1);
        tick(2);
        draw();
        assertTrue(contains(new Color(80, 40, 20)) && contains(COOLDOWN));
        bit(VarbitID.ARCEUUS_CORRUPTION_COOLDOWN, 0);
        bit(VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE, 1);
        tick(3);
        draw();
        assertTrue(contains(new Color(200, 100, 50)) && contains(HELP));
        assertFalse(contains(ENDING));
        tick(95);
        draw();
        assertTrue(contains(ENDING));
        config.icons = false;
        assertEquals(12, draw().height);
        config.timer = EffectTimer.OFF;
        assertNull(draw());
    }

    @Test
    public void onlyAnEffectAboutToEndTurnsYellow()
    {
        // The immunity after a teleblock lasts 100 ticks.
        bit(VarbitID.TELEBLOCK_CYCLES, 60);
        tick(2);
        draw();
        assertTrue(contains(HELP));
        assertFalse(contains(ENDING));
        tick(2 + 55);
        draw();
        assertTrue(contains(ENDING));
        assertFalse(contains(HELP));
        bit(VarbitID.TELEBLOCK_CYCLES, 0);
        // Two hits of poison left, then one. Venom never ends by itself.
        for (int[] poison : new int[][]{{2, 0}, {1, 1}, {1_000_003, 0}})
        {
            when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(0);
            tick(100);
            when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(poison[0]);
            tick(101);
            draw();
            assertTrue(contains(HARM));
            assertFalse(contains(ENDING));
            tick(101 + 28);
            draw();
            assertEquals(poison[1] == 1, contains(ENDING));
            assertEquals(poison[1] == 0, contains(HARM));
        }
    }

    @Test
    public void theNextVenomHitIsWhiteOnItsIconOrInItsPlace()
    {
        sprite(SpriteID.Hitmark.HITSPLAT_DARK_GREEN_VENOM, Color.BLUE);
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(1_000_003);
        tick(2);
        Rectangle area = draw();
        assertEquals(16, area.height);
        assertTrue(contains(Color.BLUE) && contains(Color.WHITE) && contains(HARM));
        config.icons = false;
        assertEquals(12, draw().height);
        assertTrue(contains(StatusEffects.Effect.VENOM.colour) && contains(Color.WHITE));
        assertFalse(contains(Color.BLUE));
        config.icons = true;
        config.timer = EffectTimer.OFF;
        draw();
        assertTrue(contains(Color.BLUE));
        assertFalse(contains(Color.WHITE));
    }

    @Test
    public void previewPlaysEveryStageWithoutRealEffectsOrSwitches()
    {
        config.buffs = config.debuffs = false;
        config.visibility = PanelVisibility.IN_COMBAT;
        assertNull(draw());
        config.preview = true;
        Rectangle both = draw();
        assertTrue(both.x < 360 && both.x + both.width > 440);
        List<Color> missing = new ArrayList<>(List.of(Color.RED, Color.BLUE, HARM, HELP, ENDING, COOLDOWN));
        for (int i = 0; i < PanelPreview.LOOP; i++)
        {
            tick(2 + i);
            draw();
            missing.removeIf(this::contains);
        }
        assertTrue(missing.isEmpty());
        config.preview = false;
        assertNull(draw());
    }

    @Test
    public void panelsHideOutsideCombatAndWhileSuspended()
    {
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        tick(2);
        config.visibility = PanelVisibility.IN_COMBAT;
        assertNull(draw());
        config.visibility = PanelVisibility.ALWAYS;
        assertNotNull(draw());
        plugin.paused = true;
        assertNull(draw());
    }

    @Test
    public void theHudShortcutHidesThePanelsOnlyIfChosenAndKeepsTheBars()
    {
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        tick(2);
        config.bars = true;
        Rectangle shown = draw();
        assertNotNull(shown);
        Integer top = bars.top();
        assertNotNull(top);
        hud.toggleHud();
        assertTrue(hud.hidden);
        assertNull(draw());
        assertEquals(top, bars.top());
        config.include = false;
        assertEquals(shown, draw());
        config.include = true;
        hud.toggleHud();
        assertEquals(shown, draw());
    }

    @Test
    public void panelsAttachToTheSidePanelAndHideWithIt()
    {
        Widget side = mock(Widget.class);
        when(side.getRelativeX()).thenReturn(500);
        when(side.getRelativeY()).thenReturn(300);
        when(side.getWidth()).thenReturn(204);
        when(side.getHeight()).thenReturn(275);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(side);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_CONTAINER)).thenReturn(side);
        hud.modern = true;
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        bit(VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL, 8);
        tick(2);
        config.buffs = false;
        config.anchor = PanelAnchor.SIDE_PANEL;
        config.debuffSide = PanelSide.ABOVE;
        Rectangle above = draw();
        assertEquals(new Dimension(53, 27), above.getSize());
        // The same gap as the status orbs.
        assertEquals(297, above.y + above.height);
        config.debuffSide = PanelSide.LEFT;
        Rectangle left = draw();
        assertEquals(31, left.height);
        assertEquals(300, left.y);
        assertEquals(497, left.x + left.width);
        // Never underneath the side panel.
        config.distance = -10;
        assertEquals(left.x + 3, draw().x);
        config.distance = 0;
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        assertEquals(left, draw());
        config.visibility = PanelVisibility.WITH_PANEL;
        assertNull(draw());
        // The same choice works beside the character.
        config.anchor = PanelAnchor.CHARACTER;
        assertNull(draw());
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(3);
        assertNotNull(draw());
    }

    @Test
    public void nothingMovesWhileTheNumbersChange()
    {
        for (EffectTimer timer : new EffectTimer[]{EffectTimer.TICKS, EffectTimer.SECONDS})
        {
            config.timer = timer;
            for (PanelSide side : PanelSide.values())
            {
                config.debuffSide = side;
                Rectangle first = null;
                for (int left : new int[]{500, 211, 199, 120, 110, 109, 101})
                {
                    bit(VarbitID.TELEBLOCK_CYCLES, 100 + left);
                    tick(2);
                    Rectangle now = draw();
                    if (first == null) first = now;
                    assertEquals(timer + " " + side + " " + left, first, now);
                }
            }
        }
    }

    @Test
    public void columnsLineUpWithClassicsInventoryAndRowsWithItsTabs()
    {
        Widget menu = mock(Widget.class);
        when(menu.getRelativeX()).thenReturn(400);
        when(menu.getRelativeY()).thenReturn(200);
        when(menu.getWidth()).thenReturn(241);
        when(menu.getHeight()).thenReturn(334);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        when(client.getWidget(InterfaceID.ToplevelOsrsStretch.SIDE_MENU)).thenReturn(menu);
        config.buffs = false;
        config.anchor = PanelAnchor.SIDE_PANEL;
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        tick(2);
        Rectangle right = draw();
        assertEquals(641, right.x);
        assertEquals(237, right.y);
        config.debuffSide = PanelSide.LEFT;
        Rectangle left = draw();
        assertEquals(400, left.x + left.width);
        assertEquals(237, left.y);
        // The panels follow the inset of the orbs.
        config.inset = 9;
        assertEquals(left.x - 6, draw().x);
        config.inset = 3;
        config.debuffSide = PanelSide.BELOW;
        assertEquals(537, draw().y);
    }

    @Test
    public void panelsSitOutsideTheOrbsAndStayThereWhileTheOrbsAreHidden()
    {
        Widget side = mock(Widget.class), orb = mock(Widget.class);
        when(side.getRelativeX()).thenReturn(500);
        when(side.getRelativeY()).thenReturn(200);
        when(side.getWidth()).thenReturn(204);
        when(side.getHeight()).thenReturn(275);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(side);
        when(client.getWidget(InterfaceID.Orbs.ORB_HEALTH)).thenReturn(orb);
        // Below the first rows of a panel.
        when(orb.getBounds()).thenReturn(new Rectangle(461, 300, 36, 140));
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        tick(2);
        config.orbs = true;
        config.buffs = false;
        config.anchor = PanelAnchor.SIDE_PANEL;
        config.debuffSide = PanelSide.LEFT;
        Rectangle outside = draw();
        assertEquals(458, outside.x + outside.width);
        when(orb.isHidden()).thenReturn(true);
        assertEquals(outside, draw());
        when(side.getRelativeX()).thenReturn(490);
        assertEquals(outside.x - 10, draw().x);
        // Another setting can hide them for good.
        hud.orbs.forgetOrbs();
        Rectangle free = draw();
        assertEquals(487, free.x + free.width);
    }

    @Test
    public void panelsThatShareASideDoNotMoveEachOther()
    {
        Widget side = mock(Widget.class);
        when(side.getRelativeX()).thenReturn(300);
        when(side.getRelativeY()).thenReturn(200);
        when(side.getWidth()).thenReturn(204);
        when(side.getHeight()).thenReturn(275);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(side);
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        for (PanelAnchor anchor : PanelAnchor.values())
        {
            for (PanelSide place : PanelSide.values())
            {
                config.anchor = anchor;
                config.buffSide = config.debuffSide = place;
                bit(VarbitID.VENGEANCE_REBOUND, 0);
                tick(2);
                draw();
                Rectangle alone = area(Color.BLUE);
                bit(VarbitID.VENGEANCE_REBOUND, 1);
                tick(3);
                draw();
                assertEquals(anchor + " " + place, alone, area(Color.BLUE));
                // Nor does another entry in the same panel.
                bit(VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL, 8);
                tick(4);
                draw();
                assertTrue(contains(Color.ORANGE));
                assertEquals(anchor + " " + place, alone, area(Color.BLUE));
                bit(VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL, 0);
            }
        }
    }

    private Rectangle area(Color colour)
    {
        Rectangle area = null;
        for (int y = 0; y < image.getHeight(); y++)
        {
            for (int x = 0; x < image.getWidth(); x++)
            {
                if (image.getRGB(x, y) != colour.getRGB()) continue;
                if (area == null) area = new Rectangle(x, y, 1, 1);
                else area.add(new Rectangle(x, y, 1, 1));
            }
        }
        return area;
    }

    @Test
    public void rowsSitAboveAndBelowTheCharacterClearOfItsBars()
    {
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        tick(2);
        config.debuffSide = PanelSide.ABOVE;
        Rectangle above = draw();
        int head = CharacterBars.project(client, player, player.getLocalLocation(), CharacterBars.HEAD).getY();
        // Three entries of 18 pixels or more are centred.
        assertTrue(above.x < 400 - 18 && above.x + above.width < 400);
        assertTrue(above.y + above.height <= head);
        when(player.getLogicalHeight()).thenReturn(230);
        assertEquals(above, draw());
        config.bars = true;
        Rectangle clear = draw();
        assertEquals(bars.top() - 3, clear.y + clear.height);
        assertTrue(clear.y < above.y);
        // A prayer that goes on and off moves the row once.
        when(player.getOverheadIcon()).thenReturn(net.runelite.api.HeadIcon.MELEE);
        Rectangle raised = draw();
        assertTrue(raised.y < clear.y);
        when(player.getOverheadIcon()).thenReturn(null);
        tick(10);
        assertEquals(raised, draw());
        tick(30);
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        assertEquals(clear, draw());
        config.distance = 10;
        int near = draw().y;
        config.distance = 0;
        assertEquals(near + 10, draw().y);
        config.debuffSide = PanelSide.BELOW;
        Rectangle below = draw();
        int feet = CharacterBars.project(client, player, player.getLocalLocation(), 0).getY();
        assertTrue(below.y >= Math.min(feet + 64, 600 - below.height));
        // Two rows share a side without touching.
        config.debuffSide = config.buffSide = PanelSide.ABOVE;
        int one = draw().height;
        bit(VarbitID.VENGEANCE_REBOUND, 1);
        tick(3);
        assertEquals(one + 3 + one, draw().height);
    }

    @Test
    public void bothPanelsStartToTheRightOfTheSidePanel()
    {
        ImmersiveUIConfig fresh = new ImmersiveUIConfig() {};
        assertEquals(PanelAnchor.SIDE_PANEL, fresh.buffAnchor());
        assertEquals(PanelAnchor.SIDE_PANEL, fresh.debuffAnchor());
        assertEquals(PanelSide.RIGHT, fresh.buffSide());
        assertEquals(PanelSide.RIGHT, fresh.debuffSide());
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
        // Orbs that only a longer panel would reach still count.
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
        return EffectPanels.beside(side, size, position, 3, obstacles, 800, 600);
    }

    @Test
    public void timesStayShortAndItemIconsLoseTheirPadding()
    {
        assertEquals("1:12", EffectPanels.time(120, EffectTimer.SECONDS));
        assertEquals("6", EffectPanels.time(10, EffectTimer.SECONDS));
        assertEquals("10", EffectPanels.time(10, EffectTimer.TICKS));
        assertNull(EffectPanels.time(10, EffectTimer.OFF));
        BufferedImage padded = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
        assertNull(EffectPanels.trim(padded));
        padded.setRGB(5, 6, 0xffffffff);
        padded.setRGB(24, 26, 0xffffffff);
        BufferedImage trimmed = EffectPanels.trim(padded);
        assertEquals(20, trimmed.getWidth());
        assertEquals(21, trimmed.getHeight());
    }

    @Test
    public void iconsShrinkWithoutDarkEdgesAndGrowInWholeSteps()
    {
        BufferedImage icon = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
        for (int y = 2; y < 22; y++) for (int x = 2; x < 22; x++) if (x + y < 24) icon.setRGB(x, y, 0xff40c080);
        BufferedImage small = EffectPanels.fit(icon, 14);
        assertEquals(14, small.getWidth());
        assertEquals(14, small.getHeight());
        assertEquals(0xff40c080, small.getRGB(0, 0));
        assertEquals(0, small.getRGB(13, 13));
        for (int y = 0; y < 14; y++)
            for (int x = 0; x < 14; x++) if (small.getRGB(x, y) != 0) assertEquals(0x40c080, small.getRGB(x, y) & 0xffffff);
        assertEquals(20, EffectPanels.fit(icon, 30).getWidth());
        assertEquals(40, EffectPanels.fit(icon, 45).getWidth());
    }
}
