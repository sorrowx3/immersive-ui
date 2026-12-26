package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.EffectTimer;
import com.immersiveui.ImmersiveUIConfig.PanelPosition;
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
    private EffectPanels panels;
    private BufferedImage image;

    private static final class Settings implements ImmersiveUIConfig
    {
        boolean buffs = true, debuffs = true, icons = true, hide = true, combat, preview, teleblock = true, background = true;
        PanelPosition buffPosition = PanelPosition.CHARACTER_LEFT, debuffPosition = PanelPosition.CHARACTER_RIGHT;
        EffectTimer timer = EffectTimer.TICKS;
        int size = 14, distance;

        @Override public boolean buffPanel() { return buffs; }
        @Override public boolean debuffPanel() { return debuffs; }
        @Override public boolean panelBackground() { return background; }
        @Override public boolean panelIcons() { return icons; }
        @Override public boolean panelHide() { return hide; }
        @Override public boolean panelPreview() { return preview; }
        @Override public boolean panelCombat() { return combat; }
        @Override public EffectTimer panelTimer() { return timer; }
        @Override public PanelPosition buffPosition() { return buffPosition; }
        @Override public PanelPosition debuffPosition() { return debuffPosition; }
        @Override public int debuffDistance() { return distance; }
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
        panels = new EffectPanels(plugin, client, config, hud, effects, buffs, null, new GameSprites(client));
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
        config.debuffPosition = PanelPosition.CHARACTER_LEFT;
        Rectangle left = draw();
        assertTrue(left.x + left.width <= 360);
        // Level with the middle of the character.
        assertEquals(350, left.y + left.height / 2, 1);
        config.size = 48;
        assertEquals(99, draw().height);
        config.debuffs = false;
        assertNull(draw());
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
            for (PanelPosition position : new PanelPosition[]{PanelPosition.CHARACTER_LEFT, PanelPosition.CHARACTER_RIGHT})
            {
                config.debuffPosition = position;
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
        config.debuffPosition = PanelPosition.CHARACTER_LEFT;
        Rectangle both = draw();
        assertEquals(0, both.x);
        assertTrue(both.width > 16 + 16);
        assertEquals(0, image.getRGB(17, both.y + 8));
        config.buffPosition = config.debuffPosition = PanelPosition.CHARACTER_RIGHT;
        both = draw();
        assertEquals(800, both.x + both.width);
        assertEquals(0, image.getRGB(800 - 18, both.y + 8));
    }

    @Test
    public void theBackgroundIsOptionalAndNothingMovesWithoutIt()
    {
        bit(VarbitID.TELEBLOCK_CYCLES, 220);
        tick(2);
        Rectangle with = draw();
        BufferedImage before = image;
        config.background = false;
        Rectangle without = draw();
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
        assertEquals(new Dimension(16, 16), draw().getSize());
        assertTrue(contains(Color.RED));
        bit(VarbitID.VENGEANCE_REBOUND, 0);
        tick(3);
        assertTrue(draw().width > 24);
        assertTrue(contains(Color.WHITE) && contains(COOLDOWN));
        assertFalse(contains(Color.RED));
        bit(VarbitID.VENGEANCE_TIMELIMIT, 0);
        tick(52);
        assertEquals(new Dimension(16, 16), draw().getSize());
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
        config.combat = true;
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
        config.combat = true;
        assertNull(draw());
        config.combat = false;
        assertNotNull(draw());
        plugin.paused = true;
        assertNull(draw());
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
        config.debuffPosition = PanelPosition.ABOVE;
        Rectangle above = draw();
        assertEquals(new Dimension(39, 27), above.getSize());
        assertEquals(297, above.y + above.height);
        config.debuffPosition = PanelPosition.LEFT;
        Rectangle left = draw();
        assertEquals(31, left.height);
        assertEquals(300, left.y);
        assertTrue(left.x + left.width <= 497);
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        assertNull(draw());
        config.hide = false;
        assertEquals(left, draw());
    }

    @Test
    public void placesStepOverObstaclesAndUseTheOtherSideWithoutRoom()
    {
        Rectangle side = new Rectangle(500, 300, 200, 250);
        Dimension column = new Dimension(40, 100), row = new Dimension(100, 38);
        List<Rectangle> none = new ArrayList<>();
        assertEquals(new Rectangle(457, 300, 40, 100), beside(side, column, PanelPosition.LEFT, none));
        assertEquals(new Rectangle(703, 300, 40, 100), beside(side, column, PanelPosition.RIGHT, none));
        assertEquals(new Rectangle(550, 259, 100, 38), beside(side, row, PanelPosition.ABOVE, none));
        assertEquals(new Rectangle(550, 553, 100, 38), beside(side, row, PanelPosition.BELOW, none));
        // In either order, tabs next to the panel and orbs beyond them.
        Rectangle tabs = new Rectangle(500, 264, 200, 36), orbs = new Rectangle(500, 221, 200, 40);
        for (List<Rectangle> both : List.of(List.of(tabs, orbs), List.of(orbs, tabs)))
            assertEquals(new Rectangle(550, 180, 100, 38), beside(side, row, PanelPosition.ABOVE, both));
        Rectangle corner = new Rectangle(600, 350, 200, 250);
        assertEquals(new Rectangle(557, 350, 40, 100), beside(corner, column, PanelPosition.RIGHT, none));
        assertEquals(new Rectangle(650, 309, 100, 38), beside(corner, row, PanelPosition.BELOW, none));
        for (PanelPosition position : PanelPosition.values()) assertEquals(position, position.opposite().opposite());
    }

    private static Rectangle beside(Rectangle side, Dimension size, PanelPosition position, List<Rectangle> obstacles)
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
