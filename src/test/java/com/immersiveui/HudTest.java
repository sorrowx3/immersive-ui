package com.immersiveui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.immersiveui.ImmersiveUIConfig.Anchor;
import com.immersiveui.ImmersiveUIConfig.FrameStyle;
import com.immersiveui.ImmersiveUIConfig.OrbSide;
import com.immersiveui.ImmersiveUIConfig.Visibility;
import com.immersiveui.ImmersiveUIConfig.TabLayout;
import com.immersiveui.ImmersiveUIConfig.TabPreset;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.gameval.InterfaceID.ToplevelOsrsStretch;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.Client;
import net.runelite.api.Menu;
import net.runelite.api.MenuEntry;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InterfaceID.Chatbox;
import net.runelite.api.gameval.InterfaceID.Orbs;
import net.runelite.api.gameval.InterfaceID.ToplevelPreEoc;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.overlay.OverlayPosition;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class HudTest
{
    private Client client;
    private Menu menu;
    private final Map<Integer, Widget> widgets = new HashMap<>();
    private boolean mouse = true;
    private GameHud hud;

    @Before
    public void setup()
    {
        client = mock(Client.class);
        menu = mock(Menu.class);
        when(client.getMenu()).thenReturn(menu);
        when(menu.getMenuEntries()).thenReturn(new MenuEntry[0]);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_PRE_EOC);
        when(client.isResized()).thenReturn(true);
        when(client.getCanvasWidth()).thenReturn(900);
        when(client.getCanvasHeight()).thenReturn(600);
        when(client.getWidget(anyInt())).thenAnswer(i -> widgets.get((int) i.getArgument(0)));
        when(client.isMouseoverTextEnabled()).thenAnswer(i -> mouse);
        doAnswer(i -> { mouse = i.getArgument(0); return null; }).when(client).setMouseoverTextEnabled(anyBoolean());
        hud = new GameHud(client, new ImmersiveUIConfig() {});
    }

    @SuppressWarnings("deprecation")
    private Widget widget(int id, Widget parent, int x, int y, int width, int height)
    {
        Widget w = mock(Widget.class);
        widgets.put(id, w);
        Rectangle r = new Rectangle(x, y, width, height);
        boolean[] flags = {false, false};
        when(w.getParent()).thenReturn(parent);
        when(w.getId()).thenReturn(id);
        when(w.isSelfHidden()).thenAnswer(i -> flags[0]);
        when(w.isHidden()).thenAnswer(i -> flags[0] || parent != null && parent.isHidden());
        when(w.getNoClickThrough()).thenAnswer(i -> flags[1]);
        when(w.getRelativeX()).thenAnswer(i -> r.x);
        when(w.getRelativeY()).thenAnswer(i -> r.y);
        when(w.getWidth()).thenAnswer(i -> r.width);
        when(w.getHeight()).thenAnswer(i -> r.height);
        when(w.getStaticChildren()).thenReturn(new Widget[0]);
        when(w.getDynamicChildren()).thenReturn(new Widget[0]);
        when(w.getNestedChildren()).thenReturn(new Widget[0]);
        doAnswer(i -> { flags[0] = i.getArgument(0); return w; }).when(w).setHidden(anyBoolean());
        doAnswer(i -> { flags[1] = i.getArgument(0); return null; }).when(w).setNoClickThrough(anyBoolean());
        doAnswer(i -> { r.x = i.getArgument(0); return null; }).when(w).setRelativeX(anyInt());
        doAnswer(i -> { r.y = i.getArgument(0); return null; }).when(w).setRelativeY(anyInt());
        doAnswer(i -> { r.width = i.getArgument(0); return null; }).when(w).setWidth(anyInt());
        doAnswer(i -> { r.height = i.getArgument(0); return null; }).when(w).setHeight(anyInt());
        return w;
    }

    // Check actual geometry independently of the plugin's mask bookkeeping.
    private static boolean hidden(Widget widget)
    {
        return widget.isHidden() || OrbLayout.origin(widget).x + widget.getWidth() < 0;
    }

    @Test
    public void nativeHideDuringMinimapOverrideSurvivesEveryRelease()
    {
        for (int release = 0; release < 4; ++release)
        {
            hud = new GameHud(client, new ImmersiveUIConfig()
            {
                public boolean includeOrbs() { return true; }
            });
            Widget map = widget(ToplevelPreEoc.MINIMAP, null, 702, 10, 150, 150);
            Widget spec = widget(Orbs.ORB_SPECENERGY, null, 682, 100, 57, 34);
            hud.update();
            hud.toggleMinimap();
            hud.update();
            assertTrue(hidden(map) && hidden(spec));
            assertFalse(map.isSelfHidden() || spec.isSelfHidden());
            map.setHidden(true);
            spec.setHidden(true);
            hud.update();
            switch (release)
            {
                case 0: hud.toggleMinimap(); hud.update(); break;
                case 1: hud.suspend(); break;
                case 2: hud.reset(); break;
                default:
                    when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
                    hud.update();
                    when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_PRE_EOC);
            }
            assertEquals(702, map.getRelativeX());
            assertEquals(682, spec.getRelativeX());
            assertTrue(map.isSelfHidden() && spec.isSelfHidden());
            verify(map, never()).setHidden(false);
            verify(spec, never()).setHidden(false);
        }
    }

    @Test
    @SuppressWarnings("deprecation")
    public void maskingRespectsFreshCoordinatesFromGameOrNativeDrag()
    {
        Widget map = widget(ToplevelPreEoc.MINIMAP, null, 50, 10, 150, 150);
        hud.update();
        hud.toggleMinimap();
        hud.update();
        map.setRelativeX(72);
        new MapBoundsPass(new ImmersiveUIPlugin(), hud, false).render(null);
        assertTrue(hidden(map));
        hud.toggleMinimap();
        hud.update();
        assertEquals(72, map.getRelativeX());
        hud.toggleMinimap();
        hud.update();
        map.setRelativeX(88);
        hud.suspend();
        assertEquals(88, map.getRelativeX());
        verify(map, never()).setHidden(anyBoolean());
    }

    @Test
    public void classicBlockingPanelNeverExpandsOrLosesClickProtection()
    {
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        Widget menu = widget(ToplevelOsrsStretch.SIDE_MENU, null, 659, 265, 241, 335);
        Widget top = widget(ToplevelOsrsStretch.SIDE_TOP, menu, 0, 0, 241, 37);
        Widget stone = widget(ToplevelOsrsStretch.STONE0, top, 0, 0, 33, 36);
        Widget content = widget(ToplevelOsrsStretch.SIDE_CONTAINER, menu, 25, 37, 190, 261);
        when(menu.getStaticChildren()).thenReturn(new Widget[]{top, content});
        menu.setNoClickThrough(true);
        for (TabLayout mode : TabLayout.values())
        {
            hud = new GameHud(client, new ImmersiveUIConfig()
            {
                public TabLayout tabLayout() { return mode; }
            });
            hud.update();
            hud.update();
            assertFalse(hud.menuTabs.vertical.active());
            assertEquals(241, menu.getWidth());
            assertEquals(335, menu.getHeight());
            assertEquals(new Point(659, 265), OrbLayout.origin(stone));
            assertEquals(new Point(684, 302), OrbLayout.origin(content));
            assertTrue(menu.getNoClickThrough());
            hud.reset();
            verify(menu, never()).setNoClickThrough(false);
        }
    }

    private static final int[][] ORB_PARTS = {
        {Orbs.ORB_HEALTH, Orbs.HEALTH_BACKING, Orbs.HEALTHBUTTON, Orbs.HEALTH_TEXT,
            Orbs.HEALTH_INDICATOR, Orbs.ORB_HEALTH_HEART_ICON},
        {Orbs.ORB_PRAYER, Orbs.PRAYER_BACKING, Orbs.PRAYERBUTTON, Orbs.PRAYER_TEXT,
            Orbs.PRAYER_INDICATOR, Orbs.PRAYER_ICON},
        {Orbs.ORB_RUNENERGY, Orbs.RUNENERGY_BACKING, Orbs.RUNBUTTON, Orbs.RUNENERGY_TEXT,
            Orbs.RUNENERGY_INDICATOR, Orbs.RUNENERGY_ICON},
        {Orbs.ORB_SPECENERGY, Orbs.SPECENERGY_BACKING, Orbs.SPECBUTTON, Orbs.SPECENERGY_TEXT,
            Orbs.SPECENERGY_INDICATOR, Orbs.SPECENERGY_ICON}
    };

    private void useBlackCells()
    {
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public OrbStyle orbStyle() { return OrbStyle.BLACK_CELLS; }
        });
    }

    private void prepareTestOrb(int[] ids)
    {
        hud.reset();
        widgets.clear();
        useBlackCells();
        SpritePixels graphic = mock(SpritePixels.class);
        BufferedImage sprite = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        sprite.setRGB(0, 0, 0xffff00ff);
        when(graphic.toBufferedImage()).thenReturn(sprite);
        when(client.getSprites(any(), anyInt(), eq(0))).thenReturn(new SpritePixels[]{graphic});
        widget(Orbs.UNIVERSE, widget(ToplevelPreEoc.MAP_CONTAINER, null, 0, 0, 211, 207), 0, 0, 207, 197);
        Widget root = widget(ids[0], null, 0, 0, 57, 34);
        when(root.getBounds()).thenReturn(new Rectangle(0, 0, 50, 32));
        for (int i = 1; i < ids.length; ++i) widget(ids[i], root, 0, 0, 26, 26);
        when(widgets.get(ids[3]).getText()).thenReturn("50");
    }

    @Test
    public void cellsRejectMissingOrChangedSpritesBetweenLayoutAndDraw()
    {
        for (int[] ids : ORB_PARTS)
        {
            prepareTestOrb(ids);
            for (int id : new int[]{ids[5], ids[4]})
            {
                Widget part = widgets.get(id);
                when(part.getSpriteId()).thenReturn(101);
                hud.update();
                assertEquals(0xffff00ff, orbCentre());
                when(part.getSpriteId()).thenReturn(-1);
                assertEquals(0, orbCentre());
                hud.update();
                assertFalse(hud.orbs.cells.active(ids[0]));
                when(part.getSpriteId()).thenReturn(102);
                hud.update();
                assertEquals(0xffff00ff, orbCentre());
                when(part.getSpriteId()).thenReturn(103);
                assertEquals(0, orbCentre());
                hud.update();
                assertEquals(0xffff00ff, orbCentre());
            }
        }
    }

    @Test
    public void healthOrbRevalidatesOptionalPoisonArtwork()
    {
        prepareTestOrb(ORB_PARTS[0]);
        Widget extra = widget(Orbs.HEALTH_EXTRAPOISONHALF_CONTENTS, widgets.get(Orbs.ORB_HEALTH), 0, 0, 13, 26);
        hud.update();
        assertEquals(0xffff00ff, orbCentre());
        when(extra.getSpriteId()).thenReturn(-1);
        assertEquals(0, orbCentre());
        hud.update();
        assertFalse(hud.orbs.cells.active(Orbs.ORB_HEALTH));
        extra.setHidden(true);
        hud.update();
        assertEquals(0xffff00ff, orbCentre());
        extra.setHidden(false);
        assertEquals(0, orbCentre());
    }

    @Test
    public void cellsRejectReplacedWidgetsEvenWithTheSameSprite()
    {
        for (int[] ids : ORB_PARTS)
        {
            for (int id : ids)
            {
                prepareTestOrb(ids);
                hud.update();
                assertEquals(0xffff00ff, orbCentre());
                widget(id, id == ids[0] ? null : widgets.get(ids[0]), 0, 0, 26, 26);
                assertEquals(0, orbCentre());
            }
        }
    }

    @Test
    public void cellsRespectHiddenArtworkDuringLayoutAndDrawing()
    {
        for (int[] ids : ORB_PARTS)
        {
            prepareTestOrb(ids);
            Widget root = widgets.get(ids[0]);
            for (int id : ids)
            {
                // These buttons can be hidden independently of the visible orb.
                if (id == Orbs.HEALTHBUTTON || id == Orbs.SPECBUTTON) continue;
                hud.update();
                assertTrue(hud.orbs.cells.active(ids[0]));
                assertEquals(0xffff00ff, orbCentre());
                Widget part = widgets.get(id);
                part.setHidden(true);
                assertEquals(0, orbCentre());
                hud.update();
                assertFalse(hud.orbs.cells.active(ids[0]));
                assertEquals(57, root.getWidth());
                assertTrue(part.isSelfHidden());
                part.setHidden(false);
            }
        }
    }

    @Test
    public void allFourCellsRenderWhenCureAndSpecialAttackAreUnavailable()
    {
        for (boolean modern : new boolean[]{true, false})
        {
            cellFixture(modern, ImmersiveUIConfig.OrbSide.LEFT, ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
            Widget cure = widgets.get(Orbs.HEALTHBUTTON), special = widgets.get(Orbs.SPECBUTTON);
            cure.setHidden(true);
            special.setHidden(true);
            hud.update();
            BufferedImage canvas = new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            hud.orbs.cells.draw(g, colours());
            g.dispose();
            for (int[] ids : ORB_PARTS)
            {
                Rectangle cell = widgets.get(ids[0]).getBounds();
                assertEquals(new java.awt.Dimension(36, 34), cell.getSize());
                assertEquals(Color.CYAN.getRGB(), canvas.getRGB(cell.x + 18, cell.y + 11));
            }
            for (Widget button : new Widget[]{cure, special})
            {
                assertTrue(button.isSelfHidden());
                assertEquals(50, button.getWidth());
                button.setHidden(false);
            }
            hud.update();
            assertEquals(36, cure.getWidth());
            assertEquals(36, special.getWidth());
            cure.setHidden(true);
            hud.suspend();
            assertEquals(50, cure.getWidth());
            assertEquals(57, widgets.get(Orbs.ORB_SPECENERGY).getWidth());
            assertTrue(cure.isSelfHidden());
        }
    }

    private void stripFixture(boolean modern, ImmersiveUIConfig.OrbSide layout)
    {
        cellFixture(modern, layout, ImmersiveUIConfig.OrbStyle.STRIP);
    }

    private void cellFixture(boolean modern, ImmersiveUIConfig.OrbSide layout, ImmersiveUIConfig.OrbStyle style)
    {
        hud.reset();
        widgets.clear();
        when(client.getTopLevelInterfaceId()).thenReturn(modern
            ? InterfaceID.TOPLEVEL_PRE_EOC : InterfaceID.TOPLEVEL_OSRS_STRETCH);
        BufferedImage fill = new BufferedImage(26, 26, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = fill.createGraphics();
        g.setColor(Color.CYAN);
        g.fillRect(0, 0, 26, 26);
        g.dispose();
        SpritePixels graphic = mock(SpritePixels.class);
        when(graphic.toBufferedImage()).thenReturn(fill);
        when(client.getSprites(any(), anyInt(), eq(0))).thenReturn(new SpritePixels[]{graphic});
        Widget map = widget(modern ? ToplevelPreEoc.MAP_CONTAINER : ToplevelOsrsStretch.MAP_CONTAINER, null, 689, 0, 211, 207);
        Widget base = widget(Orbs.UNIVERSE, map, 0, 10, 207, 197);
        for (int i = 0; i < ORB_PARTS.length; i++)
        {
            int[] ids = ORB_PARTS[i];
            Widget root = widget(ids[0], base, 0, 37 + i * 34, 57, 34);
            when(root.getBounds()).thenAnswer(inv -> new Rectangle(OrbLayout.origin(root),
                new java.awt.Dimension(root.getWidth(), root.getHeight())));
            widget(ids[1], root, 0, 0, 57, 34);
            widget(ids[2], root, 3, 5, 50, 26);
            when(widget(ids[3], root, 4, 16, 23, 13).getText()).thenReturn("50");
            widget(ids[4], root, 27, 4, 26, 26);
            widget(ids[5], root, 27, 4, 26, 26);
        }
        if (modern)
        {
            Widget frame = widget(ToplevelPreEoc.SIDE_CONTAINER, null, 600, 300, 204, 275);
            Widget side = widget(ToplevelPreEoc.SIDE_BACKGROUND, frame, 1, 1, 202, 273);
            when(side.getSpriteTiling()).thenReturn(true);
        }
        else widget(ToplevelOsrsStretch.SIDE_MENU, null, 600, 250, 241, 335);
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public OrbStyle orbStyle() { return style; }
            public Anchor anchor() { return Anchor.SIDE_PANEL; }
            public int orbInset() { return style == OrbStyle.NATIVE ? 12 : 3; }
            public OrbSide orbSide() { return layout; }
        });
        hud.update();
    }

    @Test
    public void panelsFindTheSidePanelItsOrbsAndWhetherItIsClosed()
    {
        cellFixture(true, ImmersiveUIConfig.OrbSide.ABOVE, ImmersiveUIConfig.OrbStyle.STRIP);
        assertEquals(new Rectangle(600, 300, 204, 275), hud.orbs.sidePanel());
        assertEquals(List.of(hud.orbs.groupBounds()), hud.besidePanel());
        assertFalse(hud.sidePanelClosed());
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        assertTrue(hud.sidePanelClosed());
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(3);
        widgets.get(ToplevelPreEoc.SIDE_CONTAINER).setHidden(true);
        assertTrue(hud.sidePanelClosed());
        // A closed panel still marks its place.
        assertEquals(new Rectangle(600, 300, 204, 275), hud.orbs.sidePanel());

        cellFixture(false, ImmersiveUIConfig.OrbSide.LEFT, ImmersiveUIConfig.OrbStyle.STRIP);
        assertEquals(new Rectangle(600, 250, 241, 335), hud.orbs.sidePanel());
        Widget content = widget(ToplevelOsrsStretch.SIDE_CONTAINER, null, 625, 287, 190, 261);
        assertFalse(hud.sidePanelClosed());
        content.setHidden(true);
        assertTrue(hud.sidePanelClosed());
    }

    @Test
    public void stripSitsBesideThePanelWithIdenticalCellsInBothLayouts()
    {
        for (boolean modern : new boolean[]{true, false})
        {
            for (ImmersiveUIConfig.OrbSide layout : new ImmersiveUIConfig.OrbSide[]{ImmersiveUIConfig.OrbSide.NATIVE,
                ImmersiveUIConfig.OrbSide.ABOVE, ImmersiveUIConfig.OrbSide.LEFT})
            {
                boolean column = layout == ImmersiveUIConfig.OrbSide.LEFT;
                stripFixture(modern, layout);
                Rectangle expected = column ? new Rectangle(modern ? 549 : 552, modern ? 300 : 287, 48, 148)
                    : new Rectangle(modern ? 600 : 618, modern ? 257 : 207, 204, 40);
                assertEquals(expected, hud.orbs.groupBounds());
                for (int i = 0; i < ORB_PARTS.length; i++)
                {
                    Widget root = widgets.get(ORB_PARTS[i][0]);
                    Rectangle cell = column ? new Rectangle(expected.x + 6, expected.y + 6 + i * 34, 36, 34)
                        : new Rectangle(expected.x + 6 + i * 48, expected.y + 6, 48, 28);
                    assertEquals(cell, root.getBounds());
                    // The game's own button fills its cell and nothing else.
                    Widget button = widgets.get(ORB_PARTS[i][2]);
                    assertEquals(cell, new Rectangle(OrbLayout.origin(button),
                        new java.awt.Dimension(button.getWidth(), button.getHeight())));
                    assertTrue(cell.width <= 57 && cell.height <= 34);
                }
                hud.suspend();
                assertEquals(57, widgets.get(Orbs.ORB_HEALTH).getWidth());
                assertEquals(new Point(689, 47), OrbLayout.origin(widgets.get(Orbs.ORB_HEALTH)));
            }
        }
    }

    @Test
    public void blackCellsKeepTheSameSizeAndSpacingInBothLayouts()
    {
        for (boolean modern : new boolean[]{true, false})
        {
            for (ImmersiveUIConfig.OrbSide layout : new ImmersiveUIConfig.OrbSide[]{ImmersiveUIConfig.OrbSide.NATIVE,
                ImmersiveUIConfig.OrbSide.ABOVE, ImmersiveUIConfig.OrbSide.LEFT})
            {
                boolean column = layout == ImmersiveUIConfig.OrbSide.LEFT;
                cellFixture(modern, layout, ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
                Rectangle expected = column ? new Rectangle(modern ? 561 : 564, modern ? 300 : 287, 36, 139)
                    : new Rectangle(modern ? 600 : 619, modern ? 265 : 215, 203, 32);
                assertEquals(expected, hud.orbs.groupBounds());
                for (int i = 0; i < ORB_PARTS.length; i++)
                {
                    Rectangle cell = column ? new Rectangle(expected.x, expected.y + i * 35, 36, 34)
                        : new Rectangle(expected.x + i * 51, expected.y, 50, 32);
                    assertEquals(cell, widgets.get(ORB_PARTS[i][0]).getBounds());
                    Widget button = widgets.get(ORB_PARTS[i][2]);
                    assertEquals(cell, new Rectangle(OrbLayout.origin(button),
                        new java.awt.Dimension(button.getWidth(), button.getHeight())));
                }
                hud.suspend();
                assertEquals(57, widgets.get(Orbs.ORB_HEALTH).getWidth());
            }
        }
    }

    @Test
    public void blackCellsFillWithColourWithoutAFrame()
    {
        cellFixture(true, ImmersiveUIConfig.OrbSide.ABOVE, ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
        when(client.getEnergy()).thenReturn(5000);
        BufferedImage canvas = new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        try
        {
            hud.orbs.cells.draw(g, colours());
            Rectangle run = widgets.get(Orbs.ORB_RUNENERGY).getBounds();
            int fill = MeterColours.RUN.getRGB();
            assertEquals(fill, canvas.getRGB(run.x + 1, run.y + 1));
            assertEquals(fill, canvas.getRGB(run.x + 24, run.y + 1));
            assertEquals(backdrop(), canvas.getRGB(run.x + 25, run.y + 1));
            assertEquals(0, canvas.getRGB(run.x - 1, run.y + 1));
        }
        finally
        {
            g.dispose();
        }
    }

    @Test
    public void stripColumnMovesToTheOtherSideWhenThePanelIsAtTheLeftEdge()
    {
        stripFixture(true, ImmersiveUIConfig.OrbSide.LEFT);
        widgets.get(ToplevelPreEoc.SIDE_CONTAINER).setRelativeX(10);
        hud.update();
        assertEquals(new Rectangle(217, 300, 48, 148), hud.orbs.groupBounds());
    }

    @Test
    public void insetSpacesTheOrbsFromThePanel()
    {
        stripFixture(true, ImmersiveUIConfig.OrbSide.ABOVE);
        for (int space : new int[]{0, 3, 10})
        for (ImmersiveUIConfig.OrbSide layout : new ImmersiveUIConfig.OrbSide[]{ImmersiveUIConfig.OrbSide.ABOVE, ImmersiveUIConfig.OrbSide.LEFT})
        {
            hud.suspend();
            hud = new GameHud(client, new ImmersiveUIConfig()
            {
                public OrbStyle orbStyle() { return OrbStyle.STRIP; }
                public Anchor anchor() { return Anchor.SIDE_PANEL; }
                public OrbSide orbSide() { return layout; }
                public int orbInset() { return space; }
            });
            hud.update();
            assertEquals(layout == ImmersiveUIConfig.OrbSide.ABOVE ? new Rectangle(600, 260 - space, 204, 40)
                : new Rectangle(552 - space, 300, 48, 148), hud.orbs.groupBounds());
        }
    }

    @Test
    public void orbsOfferTheSameSidesAsThePanels()
    {
        // The orbs name the four sides like the panels do, in the same order.
        List<String> sides = new java.util.ArrayList<>();
        for (ImmersiveUIConfig.OrbSide side : ImmersiveUIConfig.OrbSide.values())
            if (side.or(null) != null) sides.add(side.name());
        List<String> panels = new java.util.ArrayList<>();
        for (ImmersiveUIConfig.PanelSide side : ImmersiveUIConfig.PanelSide.values()) panels.add(side.name());
        assertEquals(panels, sides);

        for (boolean modern : new boolean[]{true, false})
        {
            Rectangle frame = modern ? new Rectangle(300, 100, 204, 275) : new Rectangle(300, 100, 241, 335);
            for (ImmersiveUIConfig.OrbSide side : ImmersiveUIConfig.OrbSide.values())
            {
                cellFixture(modern, side, ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
                Widget panel = widgets.get(modern ? ToplevelPreEoc.SIDE_CONTAINER : ToplevelOsrsStretch.SIDE_MENU);
                panel.setRelativeX(frame.x);
                panel.setRelativeY(frame.y);
                hud.update();
                Rectangle orbs = hud.orbs.groupBounds(), inner = hud.orbs.columnBorder();
                if (side == ImmersiveUIConfig.OrbSide.LEFT) assertEquals(new Point(inner.x - 39, inner.y), orbs.getLocation());
                else if (side == ImmersiveUIConfig.OrbSide.RIGHT)
                    assertEquals(new Point(inner.x + inner.width + 3, inner.y), orbs.getLocation());
                else
                {
                    assertEquals(frame.getCenterX(), orbs.getCenterX(), 1);
                    assertEquals(side == ImmersiveUIConfig.OrbSide.BELOW ? frame.y + frame.height + 3
                        : frame.y - 3 - orbs.height, orbs.y);
                }
                assertEquals(side.column(), orbs.height > orbs.width);
            }
        }
    }

    @Test
    public void orbsUseTheOppositeSideWithoutRoomOrPastTheTabs()
    {
        cellFixture(true, ImmersiveUIConfig.OrbSide.RIGHT, ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
        Widget panel = widgets.get(ToplevelPreEoc.SIDE_CONTAINER);
        panel.setRelativeX(client.getCanvasWidth() - 204);
        hud.update();
        assertEquals(client.getCanvasWidth() - 204 - 39, hud.orbs.groupBounds().x);

        cellFixture(true, ImmersiveUIConfig.OrbSide.BELOW, ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
        panel = widgets.get(ToplevelPreEoc.SIDE_CONTAINER);
        panel.setRelativeY(100);
        Widget tab = widget(ToplevelPreEoc.STONE0, null, 600, 375, 33, 36);
        when(tab.getBounds()).thenReturn(new Rectangle(600, 375, 33, 36));
        hud.update();
        assertEquals(375 + 36 + 3, hud.orbs.groupBounds().y);
        // The tabs are at the bottom of the screen in the default layout.
        int bottom = client.getCanvasHeight() - 36;
        panel.setRelativeY(bottom - 275);
        when(tab.getBounds()).thenReturn(new Rectangle(600, bottom, 33, 36));
        hud.update();
        assertEquals(bottom - 275 - 3 - 32, hud.orbs.groupBounds().y);
    }

    @Test
    public void orbsAtTheMinimapUseItsSides()
    {
        for (ImmersiveUIConfig.OrbSide side : ImmersiveUIConfig.OrbSide.values())
        {
            cellFixture(true, side, ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
            hud.suspend();
            hud = new GameHud(client, new ImmersiveUIConfig()
            {
                public OrbStyle orbStyle() { return OrbStyle.BLACK_CELLS; }
                public OrbSide orbSide() { return side; }
            });
            hud.update();
            Rectangle orbs = hud.orbs.groupBounds(), map = new Rectangle(689, 0, 211, 207);
            assertFalse(side.name(), orbs.intersects(map));
            // The map is in the top right corner, so there is no room to the right or above.
            if (side.column()) assertEquals(new Point(689 - 12 - 36, 0), orbs.getLocation());
            else assertEquals(219, orbs.y);
        }
    }

    @Test
    public void stripClosesUpAroundHiddenOrbs()
    {
        stripFixture(true, ImmersiveUIConfig.OrbSide.ABOVE);
        widgets.get(Orbs.ORB_PRAYER).setHidden(true);
        hud.update();
        assertEquals(new Rectangle(624, 257, 156, 40), hud.orbs.groupBounds());
        assertEquals(new Point(678, 263), OrbLayout.origin(widgets.get(Orbs.ORB_RUNENERGY)));
    }

    @Test
    public void nativeOrbsReturnWhileTheMapBlocksMovement()
    {
        stripFixture(true, ImmersiveUIConfig.OrbSide.ABOVE);
        assertEquals(ImmersiveUIConfig.OrbStyle.STRIP, hud.orbs.cells.style());
        Widget map = widgets.get(ToplevelPreEoc.MAP_CONTAINER);
        map.setNoClickThrough(true);
        hud.update();
        assertNull(hud.orbs.cells.style());
        assertNull(hud.orbs.groupBounds());
        assertEquals(new Rectangle(689, 47, 57, 34), widgets.get(Orbs.ORB_HEALTH).getBounds());
        map.setNoClickThrough(false);
        hud.update();
        assertEquals(new Rectangle(600, 257, 204, 40), hud.orbs.groupBounds());
    }

    @Test
    public void stripDrawsMetersAndMarksSwitchedOnResources()
    {
        stripFixture(true, ImmersiveUIConfig.OrbSide.ABOVE);
        when(client.getEnergy()).thenReturn(5000);
        BufferedImage canvas = new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        try
        {
            Rectangle run = widgets.get(Orbs.ORB_RUNENERGY).getBounds();
            int meter = run.y + run.height - 4;
            hud.orbs.cells.draw(g, colours());
            assertEquals(0xff000001, canvas.getRGB(600, 266));
            assertEquals(MeterColours.RUN.getRGB(), canvas.getRGB(run.x + 3, meter));
            assertEquals(MeterColours.RUN.getRGB(), canvas.getRGB(run.x + 23, meter));
            assertNotEquals(MeterColours.RUN.getRGB(), canvas.getRGB(run.x + 24, meter));
            int off = canvas.getRGB(run.x, run.y);
            when(client.getVarpValue(VarPlayerID.OPTION_RUN)).thenReturn(1);
            hud.orbs.cells.draw(g, colours());
            assertNotEquals(off, canvas.getRGB(run.x, run.y));
            // Leave the opaque frame out if the game has taken one control back.
            widgets.get(ORB_PARTS[0][5]).setHidden(true);
            g.setBackground(new Color(0, true));
            g.clearRect(0, 0, 900, 600);
            hud.orbs.cells.draw(g, colours());
            assertEquals(0, canvas.getRGB(600, 266));
            assertNotEquals(0, canvas.getRGB(run.x + 3, meter));
        }
        finally
        {
            g.dispose();
        }
    }

    @Test
    public void nativeOrbColumnSitsBesideThePanel()
    {
        cellFixture(true, ImmersiveUIConfig.OrbSide.LEFT, ImmersiveUIConfig.OrbStyle.NATIVE);
        assertEquals(new Rectangle(532, 301, 57, 145), hud.orbs.groupBounds());
    }

    private MeterColours colours()
    {
        return new MeterColours(client, new ImmersiveUIConfig() {}, new StatusEffects(), new GameSprites(client));
    }

    private int orbCentre()
    {
        BufferedImage canvas = new BufferedImage(50, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try
        {
            hud.orbs.cells.draw(graphics, colours());
            return canvas.getRGB(13, 16);
        }
        finally
        {
            graphics.dispose();
        }
    }

    // Blending rounds the colour, so read it back from a blank canvas.
    private static int backdrop()
    {
        BufferedImage pixel = new BufferedImage(3, 3, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel.createGraphics();
        StatusCells.drawBackdrop(g, 0, 0, 3, 3, false, StatusCells.alpha(new ImmersiveUIConfig() {}.orbTransparency()));
        g.dispose();
        return pixel.getRGB(1, 1);
    }

    @Test
    public void nativeOrbsDoNotShowThroughBlackCells()
    {
        cellFixture(true, ImmersiveUIConfig.OrbSide.ABOVE, ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
        hud.reset();
        Widget root = widgets.get(Orbs.ORB_RUNENERGY);
        Widget empty = widget(Orbs.ORB_RUNENERGY_EMPTY, root, 27, 4, 26, 26);
        Widget mask = widget(Orbs.ORB_RUNENERGY_EMPTY_GRAPHIC0, empty, 0, 0, 26, 26);
        when(empty.getStaticChildren()).thenReturn(new Widget[]{mask});
        Widget[] layers = {widgets.get(Orbs.RUNENERGY_INDICATOR), widgets.get(Orbs.RUNENERGY_ICON), empty, mask};
        int[] opacity = {10, 20, 30, 40};
        for (int i = 0; i < layers.length; i++)
        {
            int index = i;
            when(layers[i].getOpacity()).thenAnswer(call -> opacity[index]);
            doAnswer(call -> { opacity[index] = call.getArgument(0); return null; }).when(layers[i]).setOpacity(anyInt());
        }
        ImmersiveUIConfig.OrbStyle[] style = {ImmersiveUIConfig.OrbStyle.BLACK_CELLS};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public OrbStyle orbStyle() { return style[0]; }
        });
        hud.update();
        hud.update();
        assertArrayEquals(new int[]{255, 255, 255, 255}, opacity);
        style[0] = ImmersiveUIConfig.OrbStyle.STRIP;
        hud.update();
        assertArrayEquals(new int[]{10, 20, 30, 40}, opacity);
        style[0] = ImmersiveUIConfig.OrbStyle.BLACK_CELLS;
        hud.update();
        hud.suspend();
        assertArrayEquals(new int[]{10, 20, 30, 40}, opacity);
    }

    @Test
    public void cellsFollowBrightnessAndRestoreNativeControls()
    {
        for (boolean modern : new boolean[]{true, false})
        {
            cellFixture(modern, ImmersiveUIConfig.OrbSide.ABOVE, ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
            hud.reset();
            Widget hp = widgets.get(Orbs.ORB_HEALTH), frame = widgets.get(Orbs.HEALTH_BACKING);
            Widget button = widgets.get(Orbs.HEALTHBUTTON);
            int[] opacity = {10}, brightness = {100};
            when(frame.getOpacity()).thenAnswer(i -> opacity[0]);
            doAnswer(i -> { opacity[0] = i.getArgument(0); return null; }).when(frame).setOpacity(anyInt());
            when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(100);
            when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(50);
            ImmersiveUIConfig.OrbStyle[] style = {ImmersiveUIConfig.OrbStyle.BLACK_CELLS};
            hud = new GameHud(client, new ImmersiveUIConfig()
            {
                public OrbStyle orbStyle() { return style[0]; }
                public int orbBrightness() { return brightness[0]; }
            });
            for (int percent : new int[]{100, 50})
            {
                BufferedImage canvas = new BufferedImage(900, 600, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = canvas.createGraphics();
                brightness[0] = percent;
                for (int i = 0; i < 3; i++) hud.update();
                Rectangle cell = hp.getBounds();
                assertEquals(new java.awt.Dimension(50, 32), cell.getSize());
                assertEquals(50, button.getWidth());
                assertEquals(0, button.getRelativeX());
                assertEquals(255, opacity[0]);
                assertFalse(hidden(button));
                hud.orbs.cells.draw(g, colours());
                Color usual = MeterColours.HITPOINTS;
                assertEquals(new Color(usual.getRed() * percent / 100, usual.getGreen() * percent / 100,
                    usual.getBlue() * percent / 100).getRGB(), canvas.getRGB(cell.x + 1, cell.y + 1));
                assertEquals(Color.CYAN.getRGB(), canvas.getRGB(cell.x + 13, cell.y + 16)); // icon keeps its colour
                assertEquals(backdrop(), canvas.getRGB(cell.x + 40, cell.y + 1));
                g.dispose();
            }
            style[0] = ImmersiveUIConfig.OrbStyle.NATIVE;
            hud.update();
            assertEquals(57, hp.getWidth());
            assertEquals(10, opacity[0]);
            style[0] = ImmersiveUIConfig.OrbStyle.BLACK_CELLS;
            hud.update();
            assertEquals(50, hp.getWidth());
            when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL);
            hud.update();
            assertEquals(57, hp.getWidth());
            assertEquals(10, opacity[0]);
            assertEquals(3, button.getRelativeX());
            assertFalse(hud.orbs.cells.active(Orbs.ORB_HEALTH));
        }
    }

    @Test
    public void detachedCellsRecoverAfterToggles()
    {
        Widget map = widget(ToplevelPreEoc.MAP_CONTAINER, null, 689, 0, 211, 207);
        Widget base = widget(Orbs.UNIVERSE, map, 0, 10, 207, 197);
        Widget hp = widget(Orbs.ORB_HEALTH, base, 8, 37, 57, 34);
        Widget prayer = widget(Orbs.ORB_PRAYER, base, 0, 71, 57, 34);
        for (Widget parent : new Widget[]{hp, prayer})
        {
            boolean first = parent == hp;
            widget(first ? Orbs.HEALTH_BACKING : Orbs.PRAYER_BACKING, parent, 0, 0, 57, 34);
            widget(first ? Orbs.HEALTHBUTTON : Orbs.PRAYERBUTTON, parent, 3, 5, 50, 26);
            widget(first ? Orbs.HEALTH_INDICATOR : Orbs.PRAYER_INDICATOR, parent, 27, 4, 26, 26);
            widget(first ? Orbs.ORB_HEALTH_HEART_ICON : Orbs.PRAYER_ICON, parent, 27, 4, 26, 26);
            Widget text = widget(first ? Orbs.HEALTH_TEXT : Orbs.PRAYER_TEXT, parent, 4, 16, 23, 13);
            when(text.getText()).thenReturn("99");
        }
        SpritePixels graphic = mock(SpritePixels.class);
        when(graphic.toBufferedImage()).thenReturn(new BufferedImage(26, 26, BufferedImage.TYPE_INT_ARGB));
        when(client.getSprites(any(), eq(0), eq(0))).thenReturn(new SpritePixels[]{graphic});
        ImmersiveUIConfig.OrbStyle[] style = {ImmersiveUIConfig.OrbStyle.BLACK_CELLS};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public Anchor anchor() { return Anchor.SIDE_PANEL; }
            public OrbSide orbSide() { return OrbSide.ABOVE; }
            public OrbStyle orbStyle() { return style[0]; }
            public boolean includeOrbs() { return true; }
        });
        hud.orbs.setManualLocation(new Point(30, 100));
        for (int i = 0; i < 3; ++i)
        {
            hud.update();
            assertEquals(new Rectangle(30, 100, 101, 32), hud.orbs.groupBounds());
            assertEquals(new Point(30, 100), OrbLayout.origin(hp));
            assertEquals(new Point(81, 100), OrbLayout.origin(prayer));
        }
        hud.toggleMinimap();
        hud.update();
        assertNull(hud.orbs.groupBounds());
        assertFalse(hud.orbs.cells.active(Orbs.ORB_PRAYER));
        hud.toggleMinimap();
        hud.update();
        assertEquals(new Rectangle(30, 100, 101, 32), hud.orbs.groupBounds());
        style[0] = ImmersiveUIConfig.OrbStyle.NATIVE;
        hud.update();
        assertEquals(new Rectangle(30, 100, 117, 34), hud.orbs.groupBounds());
        assertEquals(new Point(90, 100), OrbLayout.origin(prayer));
        hud.suspend();
        assertEquals(new Point(697, 47), OrbLayout.origin(hp));
    }

    @Test
    public void metersReserveEmptyAndFullForTrueEndpoints()
    {
        assertEquals(0, StatusCells.level(0, 32));
        assertEquals(1, StatusCells.level(.001, 32));
        assertEquals(16, StatusCells.level(.5, 32));
        assertEquals(31, StatusCells.level(.999, 32));
        assertEquals(32, StatusCells.level(1, 32));
        assertEquals(32, StatusCells.level(1.25, 32));
    }

    @Test
    public void minimapShortcutIncludesCompassButLeavesOrbsAndXpVisibleByDefault()
    {
        Widget minimap = widget(ToplevelPreEoc.MINIMAP, null, 0, 0, 150, 150);
        Widget frame = widget(ToplevelPreEoc.MAP_MINIMAP_GRAPHIC9, null, 0, 0, 170, 170);
        Widget blocker = widget(ToplevelPreEoc.MAP_NOCLICK_1, null, 0, 0, 15, 15);
        Widget compass = widget(ToplevelPreEoc.COMPASSCLICK, null, 0, 0, 30, 30);
        Widget xp = widget(Orbs.XP_DROPS, null, 0, 0, 30, 30);
        for (int id : OrbLayout.IDS.values()) widget(id, null, 0, 0, 57, 34);
        hud.toggleMinimap();
        hud.update();
        assertTrue(hidden(minimap));
        assertTrue(hidden(frame));
        assertTrue(hidden(blocker));
        assertTrue(hidden(compass));
        assertFalse(hidden(xp));
        for (int id : OrbLayout.IDS.values()) assertFalse(hidden(widgets.get(id)));
        hud.toggleMinimap();
        hud.update();
        assertFalse(hidden(minimap));
        assertFalse(hidden(frame));
        assertFalse(hidden(compass));
        assertFalse(hidden(blocker));
    }

    @Test
    public void minimapButtonsRestoreTheirOwnVisibilityIndependentlyOfCompassAndOrbs()
    {
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public boolean includeMinimapButtons() { return true; }
            public boolean includeCompass() { return false; }
            public Visibility store() { return Visibility.HIDDEN; }
            public Visibility logoutX() { return Visibility.WITH_PANEL; }
        });
        int[] buttons = {Orbs.XP_DROPS, Orbs.ORB_WORLDMAP, Orbs.TOOLTIP, Orbs.WORLDMAP_TOOLTIP,
            Orbs.ORB_STORE, Orbs.ORB_CONTENTRECOM, Orbs.WIKI, Orbs.WIKI_ICON,
            ToplevelPreEoc.STONE10, ToplevelPreEoc.ICON10};
        for (int id : buttons) widget(id, null, 0, 0, 20, 20);
        Widget compass = widget(ToplevelPreEoc.COMPASSCLICK, null, 0, 0, 30, 30);
        Widget hp = widget(Orbs.ORB_HEALTH, null, 0, 0, 57, 34);
        Widget tracker = widget(InterfaceID.XpDrops.CONTAINER, null, 0, 0, 120, 40);
        hud.toggleMinimap();
        hud.update();
        for (int id : buttons) assertTrue(hidden(widgets.get(id)));
        assertFalse(hidden(compass) || hidden(hp) || hidden(tracker));

        hud.toggleMinimap();
        hud.update();
        for (int id : buttons) assertEquals(id == Orbs.ORB_STORE, hidden(widgets.get(id)));
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        hud.update();
        assertTrue(hidden(widgets.get(ToplevelPreEoc.STONE10)));
        assertTrue(hidden(widgets.get(ToplevelPreEoc.ICON10)));
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(3);
        hud.update();
        assertFalse(hidden(widgets.get(ToplevelPreEoc.STONE10)));
        assertFalse(hidden(widgets.get(ToplevelPreEoc.ICON10)));
    }

    @Test
    public void modernLogoutControlSurvivesMapToggleAndLeavesClassicTabAlone()
    {
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public Visibility logoutX() { return Visibility.HIDDEN; }
            public boolean includeMinimapButtons() { return true; }
        });
        Widget x = widget(ToplevelPreEoc.STONE10, null, 0, 0, 22, 22);
        Widget icon = widget(ToplevelPreEoc.ICON10, null, 0, 0, 20, 20);
        hud.update();
        assertTrue(hidden(x) && hidden(icon));
        hud.toggleMinimap();
        hud.update();
        hud.toggleMinimap();
        hud.update();
        assertTrue(hidden(x) && hidden(icon));
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        Widget tab = widget(ToplevelOsrsStretch.STONE10, null, 90, 0, 30, 30);
        Widget tabIcon = widget(ToplevelOsrsStretch.ICON10, null, 95, 5, 20, 20);
        Widget settings = widget(ToplevelOsrsStretch.STONE11, null, 120, 0, 30, 30);
        hud.update();
        assertFalse(hidden(x) || hidden(icon) || hidden(tab) || hidden(tabIcon));
        hud.toggleMinimap();
        hud.update();
        assertFalse(hidden(tab) || hidden(tabIcon));
        assertEquals(90, tab.getRelativeX());
        assertEquals(95, tabIcon.getRelativeX());
        assertEquals(120, settings.getRelativeX());
        hud.toggleMinimap();
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_PRE_EOC);
        hud.update();
        assertTrue(hidden(x) && hidden(icon));
        assertFalse(hidden(tab) || hidden(tabIcon));
    }

    @Test
    public void compassShortcutHidesBothPartsAndRestoresVisibilityInAllLayouts()
    {
        boolean[] include = {true}, normallyHidden = {false};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public boolean includeCompass() { return include[0]; }
            public Visibility compass() { return normallyHidden[0] ? Visibility.HIDDEN : Visibility.NATIVE; }
        });
        int[][] layouts = {
            {InterfaceID.TOPLEVEL_PRE_EOC, ToplevelPreEoc.MAP_MINIMAP_GRAPHIC6, ToplevelPreEoc.COMPASSCLICK},
            {InterfaceID.TOPLEVEL_OSRS_STRETCH, InterfaceID.ToplevelOsrsStretch.MAP_MINIMAP_GRAPHIC6,
                InterfaceID.ToplevelOsrsStretch.COMPASSCLICK}
        };
        Widget hp = widget(Orbs.ORB_HEALTH, null, 0, 0, 57, 34);
        for (int[] layout : layouts)
        {
            when(client.getTopLevelInterfaceId()).thenReturn(layout[0]);
            Widget art = widget(layout[1], null, 0, 0, 30, 30);
            Widget click = widget(layout[2], null, 0, 0, 30, 30);
            hud.toggleMinimap();
            hud.update();
            assertTrue(hidden(art));
            assertTrue(hidden(click));
            assertFalse(hidden(hp));
            include[0] = false;
            hud.update();
            assertFalse(hidden(art));
            assertFalse(hidden(click));
            include[0] = true;
            hud.update();
            hud.toggleMinimap();
            hud.update();
            assertFalse(hidden(art));
            assertFalse(hidden(click));
            normallyHidden[0] = true;
            hud.toggleMinimap();
            hud.update();
            hud.toggleMinimap();
            hud.update();
            assertTrue(hidden(art));
            assertTrue(hidden(click));
            normallyHidden[0] = false;
        }
    }

    @Test
    public void frameStyleOnlyChangesArtworkAndRestoresNativeOnReset()
    {
        FrameStyle[] style = {FrameStyle.NATIVE};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public FrameStyle frame() { return style[0]; }
        });
        for (int top : new int[]{InterfaceID.TOPLEVEL_PRE_EOC, InterfaceID.TOPLEVEL_OSRS_STRETCH})
        {
            when(client.getTopLevelInterfaceId()).thenReturn(top);
            MapWidgets ids = MapWidgets.forLayout(top);
            Widget frame = widget(ids.frame, null, 0, 0, 182, 166);
            Widget map = widget(ids.minimap, null, 24, 8, 152, 152);
            Widget compass = widget(ids.compass, null, 5, 5, 35, 35);
            Widget click = widget(ids.compassClick, null, 3, 3, 36, 36);
            for (FrameStyle value : new FrameStyle[]{FrameStyle.MINIMAL, FrameStyle.HIDDEN, FrameStyle.NATIVE, FrameStyle.MINIMAL})
            {
                style[0] = value;
                hud.update();
                assertEquals(value != FrameStyle.NATIVE, hidden(frame));
                assertFalse(hidden(map) || hidden(compass) || hidden(click));
            }
            hud.suspend();
            assertFalse(hidden(frame));
        }
    }

    @Test
    public void idleUsesBothInputsAndCombatOnlyOverridesGroupRules()
    {
        TabPreset[] preset = {TabPreset.NATIVE};
        boolean[] show = {true};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public int idleDelay() { return 5; }
            public boolean hideTabsIdle() { return true; }
            public boolean showTabsCombat() { return show[0]; }
            public int combatSeconds() { return 10; }
            public TabPreset tabPreset() { return preset[0]; }
            public Visibility prayerTab() { return Visibility.HIDDEN; }
        });
        Widget top = widget(ToplevelPreEoc.SIDE_MOVABLE_LAYER, null, 0, 0, 231, 36);
        Widget bottom = widget(ToplevelPreEoc.SIDE_STATIC_LAYER, null, 0, 36, 231, 36);
        Widget prayer = widget(ToplevelPreEoc.STONE5, top, 165, 0, 33, 36);
        Widget inventory = widget(ToplevelPreEoc.SIDE3, null, 0, 0, 190, 261);
        when(client.getMouseIdleTicks()).thenReturn(250);
        when(client.getKeyboardIdleTicks()).thenReturn(249);
        hud.update();
        assertFalse(hidden(top) || hidden(bottom));
        when(client.getKeyboardIdleTicks()).thenReturn(250);
        hud.update();
        assertTrue(hidden(top) && hidden(bottom));
        assertFalse(hidden(inventory));
        when(client.getMouseIdleTicks()).thenReturn(0);
        hud.update();
        assertFalse(hidden(top) || hidden(bottom));
        when(client.getMouseIdleTicks()).thenReturn(300);
        Player player = mock(Player.class);
        when(client.getLocalPlayer()).thenReturn(player);
        when(player.getInteracting()).thenReturn(mock(Player.class));
        when(client.getVarbitValue(VarbitID.PVP_AREA_CLIENT)).thenReturn(1);
        when(client.getTickCount()).thenReturn(5);
        hud.combat.sample(client);
        hud.update();
        assertFalse(hidden(top) || hidden(bottom));
        assertTrue(hidden(prayer));
        preset[0] = TabPreset.HIDE_ALL;
        when(client.getKeyboardIdleTicks()).thenReturn(0);
        hud.update();
        assertFalse(hidden(top) || hidden(bottom));
        show[0] = false;
        hud.update();
        assertTrue(hidden(top) && hidden(bottom));
        show[0] = true;
        when(player.getInteracting()).thenReturn(null);
        when(client.getTickCount()).thenReturn(23);
        hud.combat.sample(client);
        hud.update();
        assertTrue(hidden(top) && hidden(bottom));
    }

    private void mockRenderedOrbs(Widget... orbs)
    {
        for (Widget orb : orbs)
            when(orb.getBounds()).thenAnswer(i -> new Rectangle(OrbLayout.origin(orb),
                new java.awt.Dimension(orb.getWidth(), orb.getHeight())));
    }

    @Test
    public void freeOrbOutlineMatchesRenderedWidgetsWhileDraggingAndSnapping()
    {
        for (boolean modern : new boolean[]{true, false})
        {
            widgets.clear();
            when(client.getTopLevelInterfaceId()).thenReturn(modern
                ? InterfaceID.TOPLEVEL_PRE_EOC : InterfaceID.TOPLEVEL_OSRS_STRETCH);
            Widget map = widget(modern ? ToplevelPreEoc.MAP_CONTAINER : ToplevelOsrsStretch.MAP_CONTAINER,
                null, 689, 0, 211, 207);
            Widget base = widget(Orbs.UNIVERSE, map, 0, 10, 207, 197);
            Widget hp = widget(Orbs.ORB_HEALTH, base, 8, 37, 36, 36);
            Widget prayer = widget(Orbs.ORB_PRAYER, base, 0, 72, 36, 36);
            mockRenderedOrbs(hp, prayer);
            Anchor[] anchor = {Anchor.NATIVE};
            hud = new GameHud(client, new ImmersiveUIConfig()
            {
                public Anchor anchor() { return anchor[0]; }
                public OrbSide orbSide() { return OrbSide.ABOVE; }
                public int gap() { return 18; }
            });
            FreeGroupOverlay handle = new FreeGroupOverlay(new ImmersiveUIPlugin(), "orbs", hud.orbs.freeGroup);
            hud.update();
            assertNull(handle.render(null));
            Rectangle nativeBox = hp.getBounds().union(prayer.getBounds());
            assertEquals(new Rectangle(749, 219, 90, 36), nativeBox);
            anchor[0] = Anchor.FREE_MOVEMENT;
            hud.update();
            handle.getBounds().setLocation(405, 12);
            handle.render(null);
            assertEquals(nativeBox, handle.getBounds());
            handle.setPreferredLocation(new Point(400, 350));
            handle.getBounds().setLocation(400, 350);
            handle.render(null);
            assertEquals(nativeBox, handle.getBounds());
            hud.update();
            assertEquals(new Point(400, 350), OrbLayout.origin(hp));
            handle.setPreferredLocation(null);
            handle.setPreferredPosition(OverlayPosition.TOP_LEFT);
            handle.getBounds().setLocation(12, 65);
            handle.render(null);
            assertEquals(hp.getBounds().union(prayer.getBounds()), handle.getBounds());
            hud.update();
            assertEquals(new Point(12, 65), OrbLayout.origin(hp));
            prayer.setHidden(true);
            hud.update();
            handle.getBounds().setLocation(12, 65);
            handle.render(null);
            assertEquals(hp.getBounds(), handle.getBounds());
            hp.setHidden(true);
            assertNull(handle.render(null));
            hud.reset();
        }
    }

    @Test
    public void freeOrbsKeepNativeShapeIgnoreAnchorsAndResetSeparately()
    {
        OrbSide[] shape = {OrbSide.NATIVE};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public Anchor anchor() { return Anchor.FREE_MOVEMENT; }
            public OrbSide orbSide() { return shape[0]; }
            public boolean includeOrbs() { return true; }
        });
        Widget map = widget(ToplevelPreEoc.MAP_CONTAINER, null, 689, 0, 211, 207);
        Widget base = widget(Orbs.UNIVERSE, map, 0, 10, 207, 197);
        Widget hp = widget(Orbs.ORB_HEALTH, base, 8, 37, 57, 34);
        Widget prayer = widget(Orbs.ORB_PRAYER, base, 0, 72, 57, 34);
        mockRenderedOrbs(hp, prayer);
        FreeGroupOverlay handle = new FreeGroupOverlay(new ImmersiveUIPlugin(), "orbs", hud.orbs.freeGroup);
        assertTrue(handle.isMovable());
        assertTrue(handle.isSnappable());
        hud.orbs.setManualLocation(new Point(123, 456));
        hud.update();
        assertNull(hud.orbs.groupBounds());
        assertEquals(new java.awt.Dimension(65, 69), handle.render(null));
        assertEquals(new Point(689, 47), handle.getBounds().getLocation());
        handle.setPreferredPosition(OverlayPosition.TOP_LEFT);
        handle.revalidate();
        for (int y : new int[]{12, 84})
        {
            handle.getBounds().setLocation(10, y);
            handle.render(null);
            hud.update();
            assertEquals(new Point(18, y), OrbLayout.origin(hp));
            assertEquals(new Point(10, y + 35), OrbLayout.origin(prayer));
        }
        handle.setPreferredPosition(null);
        handle.setPreferredLocation(new Point(2, 3));
        handle.getBounds().setLocation(2, 3);
        handle.render(null);
        for (int i = 0; i < 3; i++)
        {
            hud.update();
            assertEquals(new Point(10, 3), OrbLayout.origin(hp));
            assertEquals(new Point(2, 38), OrbLayout.origin(prayer));
        }
        hud.toggleMinimap();
        hud.update();
        assertNull(handle.render(null));
        hud.toggleMinimap();
        shape[0] = OrbSide.ABOVE;
        hud.update();
        assertEquals(new Point(2, 3), OrbLayout.origin(hp));
        assertEquals(new Point(62, 3), OrbLayout.origin(prayer));
        prayer.setHidden(true);
        hud.update();
        assertEquals(new Point(2, 3), OrbLayout.origin(hp));
        prayer.setHidden(false);
        handle.setPreferredLocation(null);
        handle.render(null);
        hud.update();
        assertEquals(new Point(736, 219), OrbLayout.origin(hp));
        hud.reset();
        assertEquals(new Point(697, 47), OrbLayout.origin(hp));
        assertNull(handle.render(null));
    }

    @Test
    public void freeTabGroupsDragClampHideAndResetIndependently()
    {
        TabPreset[] preset = {TabPreset.NATIVE};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public TabLayout tabLayout() { return TabLayout.FREE_MOVEMENT; }
            public TabPreset tabPreset() { return preset[0]; }
        });
        Widget top = widget(ToplevelPreEoc.SIDE_MOVABLE_LAYER, null, 471, 564, 231, 36);
        Widget bottom = widget(ToplevelPreEoc.SIDE_STATIC_LAYER, null, 669, 564, 231, 36);
        Widget combat = widget(ToplevelPreEoc.STONE0, top, 0, 0, 33, 36);
        Widget clan = widget(ToplevelPreEoc.STONE7, bottom, 99, 0, 33, 36);
        Widget icon = widget(ToplevelPreEoc.ICON7, bottom, 101, 3, 28, 30);
        ImmersiveUIPlugin plugin = new ImmersiveUIPlugin();
        FreeGroupOverlay a = new FreeGroupOverlay(plugin, "combat", hud.menuTabs.vertical.combatTabs);
        FreeGroupOverlay b = new FreeGroupOverlay(plugin, "social", hud.menuTabs.vertical.socialTabs);
        hud.update();
        a.setPreferredLocation(new Point(880, 580));
        a.getBounds().setLocation(880, 580);
        b.setPreferredLocation(new Point(20, 40));
        b.getBounds().setLocation(20, 40);
        assertFalse(a.isSnappable() || b.isSnappable());
        assertEquals(new java.awt.Dimension(33, 36), a.render(null));
        b.render(null);
        hud.update();
        assertEquals(new Point(867, 564), OrbLayout.origin(combat));
        assertEquals(new Point(20, 40), OrbLayout.origin(clan));
        assertEquals(new Point(22, 43), OrbLayout.origin(icon));
        preset[0] = TabPreset.HIDE_COMBAT;
        hud.update();
        assertNull(a.render(null));
        assertNotNull(b.render(null));
        b.setPreferredLocation(null);
        b.render(null);
        preset[0] = TabPreset.NATIVE;
        hud.update();
        assertEquals(new Point(867, 564), OrbLayout.origin(combat));
        assertEquals(new Point(33, 0), OrbLayout.origin(clan));
        hud.suspend();
        assertEquals(new Point(471, 564), OrbLayout.origin(combat));
        assertEquals(new Point(768, 564), OrbLayout.origin(clan));
        assertNull(a.render(null));
        assertNull(b.render(null));
    }

    @Test
    public void verticalModernMovesClickTargetsAndIconsAndRestoresNativeRows()
    {
        TabLayout[] layout = {TabLayout.VERTICAL_LEFT};
        boolean[] compact = {true};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public TabLayout tabLayout() { return layout[0]; }
            public Visibility skillsTab() { return Visibility.HIDDEN; }
            public boolean closeTabGaps() { return compact[0]; }
        });
        Widget top = widget(ToplevelPreEoc.SIDE_MOVABLE_LAYER, null, 471, 564, 231, 36);
        Widget buttons = widget(ToplevelPreEoc.SIDE_MOVABLE, top, 0, 0, 231, 36);
        Widget background = widget(ToplevelPreEoc.SIDE_MOVABLE_BACKGROUND, top, 0, 0, 231, 36);
        Widget bottom = widget(ToplevelPreEoc.SIDE_STATIC_LAYER, null, 669, 564, 231, 36);
        Widget lower = widget(ToplevelPreEoc.SIDE_STATIC, bottom, 33, 0, 198, 36);
        Widget logout = widget(ToplevelPreEoc.STONE10, null, 872, 2, 26, 23);
        for (int i = 0; i < 7; i++)
        {
            widget(ToplevelPreEoc.STONE0 + i, buttons, i * 33, 0, 33, 36);
            widget(ToplevelPreEoc.ICON0 + i, buttons, i * 33 + 3, 2, 27, 30);
            if (i < 6) widget(ToplevelPreEoc.STONE7 + i, lower, i * 33, 0, 33, 36);
        }
        for (int i = 0; i < 3; i++)
        {
            hud.update();
            assertTrue(hidden(background));
            assertTrue(hidden(widgets.get(ToplevelPreEoc.ICON1)));
            assertEquals(new Point(0, 36), OrbLayout.origin(widgets.get(ToplevelPreEoc.STONE2)));
            assertEquals(new Point(3, 38), OrbLayout.origin(widgets.get(ToplevelPreEoc.ICON2)));
            assertEquals(new Point(0, 216), OrbLayout.origin(widgets.get(ToplevelPreEoc.STONE7)));
            assertEquals(new Point(0, 396), OrbLayout.origin(widgets.get(ToplevelPreEoc.STONE13)));
            assertEquals(new Point(872, 2), OrbLayout.origin(logout));
            assertEquals(216, buttons.getHeight());
            hud.menuTabs.vertical.overlayBounds(true);
            assertEquals(new Point(471, 564), OrbLayout.origin(top));
            hud.menuTabs.vertical.overlayBounds(false);
            assertEquals(new Point(0, 0), OrbLayout.origin(top));
        }
        compact[0] = false;
        layout[0] = TabLayout.VERTICAL_RIGHT;
        when(client.getCanvasWidth()).thenReturn(800);
        hud.update();
        assertEquals(new Point(767, 72), OrbLayout.origin(widgets.get(ToplevelPreEoc.STONE2)));
        widget(ToplevelPreEoc.SIDE_CONTAINER, null, 596, 289, 204, 275);
        hud.update();
        assertEquals(new Point(563, 0), OrbLayout.origin(top));
        hud.menuTabs.vertical.overlayBounds(true);
        top.setRelativeX(420);
        hud.menuTabs.vertical.overlayBounds(false);
        assertEquals(new Point(563, 0), OrbLayout.origin(top));
        layout[0] = TabLayout.NATIVE;
        hud.update();
        assertEquals(new Point(486, 564), OrbLayout.origin(widgets.get(ToplevelPreEoc.STONE2)));
        assertEquals(new Point(702, 564), OrbLayout.origin(lower));
        assertEquals(36, buttons.getHeight());
        hud.reset();
        assertFalse(hidden(background));
    }

    @Test
    public void classicFreeTabsAdaptToChangingPanelProtection()
    {
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public TabLayout tabLayout() { return TabLayout.FREE_MOVEMENT; }
        });
        Widget menu = widget(ToplevelOsrsStretch.SIDE_MENU, null, 659, 265, 241, 335);
        Widget top = widget(ToplevelOsrsStretch.SIDE_TOP, menu, 0, 0, 241, 37);
        widget(ToplevelOsrsStretch.STONE0, top, 0, 0, 33, 36);
        when(menu.getStaticChildren()).thenReturn(new Widget[]{top});
        hud.update();
        assertFalse(hud.menuTabs.vertical.active());
        Widget content = widget(ToplevelOsrsStretch.SIDE_CONTAINER, menu, 25, 37, 190, 261);
        when(menu.getStaticChildren()).thenReturn(new Widget[]{top, content});
        hud.update();
        assertFalse(hud.menuTabs.vertical.active());
        verify(content, never()).setNoClickThrough(anyBoolean());
        content.setNoClickThrough(true);
        hud.update();
        assertTrue(hud.menuTabs.vertical.active());
        menu.setNoClickThrough(true);
        hud.update();
        assertFalse(hud.menuTabs.vertical.active());
        assertEquals(241, menu.getWidth());
        assertEquals(new Point(684, 302), OrbLayout.origin(content));
        hud.reset();
        assertTrue(menu.getNoClickThrough() && content.getNoClickThrough());
        verify(menu, never()).setNoClickThrough(false);
        verify(content, never()).setNoClickThrough(false);
    }

    @Test
    @SuppressWarnings("deprecation")
    public void classicInventoryStaysInPlaceThroughoutOverlayLayoutAndFollowsNativeDrags()
    {
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        for (TabLayout layout : new TabLayout[]{TabLayout.VERTICAL_LEFT, TabLayout.VERTICAL_RIGHT, TabLayout.FREE_MOVEMENT})
        {
            hud = new GameHud(client, new ImmersiveUIConfig()
            {
                public TabLayout tabLayout() { return layout; }
            });
            Widget menu = widget(ToplevelOsrsStretch.SIDE_MENU, null, 659, 265, 241, 335);
            Widget row = widget(ToplevelOsrsStretch.SIDE_TOP, menu, 0, 0, 241, 37);
            Widget tab = widget(ToplevelOsrsStretch.STONE0, row, 0, 0, 33, 36);
            Widget content = widget(ToplevelOsrsStretch.SIDE_CONTAINER, menu, 25, 37, 190, 261);
            Widget item = widget(12345, content, 10, 7, 28, 28);
            Widget filler = widget(ToplevelOsrsStretch.SIDE_MENU_GRAPHIC1, menu, 2, 37, 26, 261);
            content.setNoClickThrough(true);
            when(menu.getStaticChildren()).thenReturn(new Widget[]{row, content, filler});
            ImmersiveUIPlugin plugin = new ImmersiveUIPlugin();
            MapBoundsPass before = new MapBoundsPass(plugin, hud, true);
            MapBoundsPass after = new MapBoundsPass(plugin, hud, false);
            hud.update();
            assertTrue(hud.menuTabs.vertical.active());
            Point tabPosition = OrbLayout.origin(tab);
            for (int i = 0; i < 3; i++)
            {
                assertEquals(new Point(694, 309), OrbLayout.origin(item));
                before.render(null);
                assertEquals(new Point(684, 302), OrbLayout.origin(content));
                assertEquals(new Point(694, 309), OrbLayout.origin(item));
                assertEquals(new Point(661, 302), OrbLayout.origin(filler));
                after.render(null);
                assertEquals(new Point(694, 309), OrbLayout.origin(item));
                assertEquals(tabPosition, OrbLayout.origin(tab));
            }
            before.render(null);
            menu.setRelativeX(400);
            menu.setRelativeY(100);
            assertEquals(new Point(435, 144), OrbLayout.origin(item));
            after.render(null);
            assertEquals(new Point(435, 144), OrbLayout.origin(item));
            assertEquals(tabPosition, OrbLayout.origin(tab));
            assertEquals(new Rectangle(400, 100, 241, 335), hud.menuTabs.vertical.classicPanel());
            hud.suspend();
            assertEquals(new Point(435, 144), OrbLayout.origin(item));
            assertTrue(content.getNoClickThrough());
        }
    }

    @Test
    public void classicFallsBackIfClickProtectionChangesDuringOverlayLayout()
    {
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public TabLayout tabLayout() { return TabLayout.FREE_MOVEMENT; }
        });
        Widget menu = widget(ToplevelOsrsStretch.SIDE_MENU, null, 659, 265, 241, 335);
        Widget row = widget(ToplevelOsrsStretch.SIDE_TOP, menu, 0, 0, 241, 37);
        widget(ToplevelOsrsStretch.STONE0, row, 0, 0, 33, 36);
        Widget content = widget(ToplevelOsrsStretch.SIDE_CONTAINER, menu, 25, 37, 190, 261);
        content.setNoClickThrough(true);
        when(menu.getStaticChildren()).thenReturn(new Widget[]{row, content});
        hud.update();
        assertTrue(hud.menuTabs.vertical.active());
        hud.menuTabs.vertical.overlayBounds(true);
        menu.setNoClickThrough(true);
        hud.menuTabs.vertical.overlayBounds(false);
        assertFalse(hud.menuTabs.vertical.active());
        assertEquals(241, menu.getWidth());
        assertEquals(new Point(684, 302), OrbLayout.origin(content));
        assertTrue(menu.getNoClickThrough());
        menu.setNoClickThrough(false);
        hud.update();
        assertTrue(hud.menuTabs.vertical.active());
    }

    @Test
    public void classicVerticalPreservesPanelAndFillerAndWrapsAboveChat()
    {
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public TabLayout tabLayout() { return TabLayout.VERTICAL_LEFT; }
        });
        Widget menu = widget(ToplevelOsrsStretch.SIDE_MENU, null, 659, 265, 241, 335);
        Widget top = widget(ToplevelOsrsStretch.SIDE_TOP, menu, 0, 0, 241, 37);
        Widget bottom = widget(ToplevelOsrsStretch.SIDE_BOTTOM, menu, 0, 298, 241, 37);
        Widget content = widget(ToplevelOsrsStretch.SIDE_CONTAINER, menu, 25, 37, 190, 261);
        Widget filler = widget(ToplevelOsrsStretch.SIDE_MENU_GRAPHIC1, menu, 2, 37, 26, 261);
        content.setNoClickThrough(true);
        when(menu.getStaticChildren()).thenReturn(new Widget[]{top, bottom, content, filler});
        Widget chat = widget(Chatbox.CHATAREA, null, 0, 435, 519, 165);
        for (int i = 0; i < 7; i++)
        {
            widget(ToplevelOsrsStretch.STONE0 + i, top, 33 * i, 0, 33, 36);
            widget(ToplevelOsrsStretch.STONE7 + i, bottom, 33 * i, 0, 33, 36);
        }
        for (int i = 0; i < 2; i++)
        {
            hud.update();
            assertEquals(new Point(0, 0), OrbLayout.origin(top));
            assertEquals(new Point(33, 0), OrbLayout.origin(bottom));
            assertEquals(new Point(684, 302), OrbLayout.origin(content));
            assertTrue(content.getNoClickThrough());
            verify(menu, never()).setNoClickThrough(anyBoolean());
            assertEquals(new Point(661, 302), OrbLayout.origin(filler));
            assertEquals(new Rectangle(659, 265, 241, 335), hud.menuTabs.vertical.classicPanel());
            hud.menuTabs.vertical.overlayBounds(true);
            assertEquals(new Point(659, 265), OrbLayout.origin(menu));
            hud.menuTabs.vertical.overlayBounds(false);
            assertEquals(new Point(684, 302), OrbLayout.origin(content));
        }
        chat.setHidden(true);
        hud.update();
        assertEquals(new Point(0, 252), OrbLayout.origin(bottom));
        hud.suspend();
        assertEquals(new Point(659, 265), OrbLayout.origin(menu));
        assertEquals(241, menu.getWidth());
        assertTrue(content.getNoClickThrough());
        verify(content, never()).setNoClickThrough(false);
        assertEquals(new Point(659, 563), OrbLayout.origin(bottom));
        assertEquals(new Point(684, 302), OrbLayout.origin(content));
    }

    @Test
    public void fixedAndUnknownLayoutsRestoreHudAndIgnoreConfiguredChanges()
    {
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public TabLayout tabLayout() { return TabLayout.VERTICAL_RIGHT; }
            public Visibility minimap() { return Visibility.HIDDEN; }
            public Visibility chatMode() { return Visibility.HIDDEN; }
            public Visibility orbVisibility() { return Visibility.HIDDEN; }
            public MouseText mouseText() { return MouseText.HIDE_ALL; }
        });
        Widget hp = widget(Orbs.ORB_HEALTH, null, 300, 0, 57, 34);
        Widget chat = widget(Chatbox.CHATAREA, null, 0, 400, 500, 120);
        Widget map = widget(ToplevelPreEoc.MINIMAP, null, 600, 0, 150, 150);
        Widget stone = widget(InterfaceID.Toplevel.STONE0, null, 516, 167, 33, 36);
        hud.update();
        assertTrue(hidden(map) && hidden(chat) && hidden(hp));
        assertFalse(mouse);
        for (int top : new int[]{InterfaceID.TOPLEVEL, -1, InterfaceID.TOPLEVEL_PRE_EOC})
        {
            when(client.getTopLevelInterfaceId()).thenReturn(top);
            when(client.isResized()).thenReturn(top != InterfaceID.TOPLEVEL_PRE_EOC);
            hud.toggleHud();
            hud.update();
            assertTrue(mouse);
            assertFalse(hidden(map) || hidden(chat) || hidden(hp) || hud.hidden);
            assertFalse(hud.menuTabs.vertical.active());
            assertEquals(516, stone.getRelativeX());
        }
        when(client.isResized()).thenReturn(true);
        hud.update();
        assertTrue(hidden(map) && hidden(chat) && hidden(hp));
    }

    @Test
    public void individualTabsCompactAndRestoreButtonsAndKeepPanelContents()
    {
        boolean[] compact = {true};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public Visibility inventoryTab() { return Visibility.HIDDEN; }
            public Visibility settingsTab() { return Visibility.HIDDEN; }
            public boolean closeTabGaps() { return compact[0]; }
        });
        Widget inventory = widget(ToplevelPreEoc.STONE3, null, 90, 0, 30, 32);
        Widget icon = widget(ToplevelPreEoc.ICON3, null, 95, 5, 20, 20);
        Widget quests = widget(ToplevelPreEoc.STONE2, null, 60, 0, 30, 32);
        Widget questIcon = widget(ToplevelPreEoc.ICON2, null, 65, 5, 20, 20);
        Widget contents = widget(ToplevelPreEoc.SIDE3, null, 0, 0, 190, 260);
        Widget settings = widget(ToplevelPreEoc.STONE11, null, 90, 0, 30, 32);
        Widget settingsIcon = widget(ToplevelPreEoc.ICON11, null, 95, 5, 20, 20);
        Widget logout = widget(ToplevelPreEoc.STONE10, null, 800, 0, 22, 22);
        Widget music = widget(ToplevelPreEoc.STONE13, null, 150, 0, 30, 32);
        Widget strip = widget(ToplevelPreEoc.SIDE_MOVABLE_BACKGROUND, null, 0, 0, 210, 32);
        for (int i = 0; i < 3; i++)
        {
            hud.update();
            assertTrue(hidden(inventory) && hidden(icon) && hidden(strip));
            assertTrue(hidden(settings) && hidden(settingsIcon));
            assertFalse(hidden(logout) || hidden(music) || hidden(contents));
            assertEquals(90, quests.getRelativeX());
            assertEquals(95, questIcon.getRelativeX());
        }
        compact[0] = false;
        hud.update();
        assertEquals(60, quests.getRelativeX());
        assertEquals(65, questIcon.getRelativeX());
        assertTrue(hidden(icon));
        hud.suspend();
        assertFalse(hidden(icon) || hidden(inventory) || hidden(strip) || hidden(settingsIcon));
    }

    @Test
    public void tabPresetsPreserveIndividualChoicesWhenPanelReopens()
    {
        TabPreset[] preset = {TabPreset.HIDE_ALL};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public TabPreset tabPreset() { return preset[0]; }
            public Visibility skillsTab() { return Visibility.WITH_PANEL; }
            public Visibility prayerTab() { return Visibility.HIDDEN; }
        });
        Widget top = widget(ToplevelPreEoc.SIDE_MOVABLE_LAYER, null, 0, 0, 210, 32);
        Widget bottom = widget(ToplevelPreEoc.SIDE_STATIC_LAYER, null, 0, 35, 180, 32);
        Widget skills = widget(ToplevelPreEoc.STONE1, top, 30, 0, 30, 32);
        Widget prayer = widget(ToplevelPreEoc.STONE5, top, 150, 0, 30, 32);
        Widget logout = widget(ToplevelPreEoc.ICON10, null, 800, 0, 20, 20);
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        hud.update();
        assertTrue(hidden(top) && hidden(bottom));
        assertFalse(hidden(logout));
        preset[0] = TabPreset.NATIVE;
        hud.update();
        assertTrue(hidden(skills));
        assertFalse(hidden(top) || hidden(bottom) || hidden(logout));
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(3);
        hud.update();
        assertFalse(hidden(top) || hidden(bottom) || hidden(logout));
        assertTrue(hidden(prayer));
        assertFalse(hidden(skills));
        preset[0] = TabPreset.HIDE_COMBAT;
        hud.update();
        assertTrue(hidden(top));
        assertFalse(hidden(bottom) || hidden(logout));
        preset[0] = TabPreset.HIDE_SOCIAL;
        hud.update();
        assertTrue(hidden(bottom));
        assertFalse(hidden(logout));
        assertFalse(hidden(top));
        hud.reset();
        assertFalse(hidden(bottom) || hidden(logout) || hidden(prayer));
    }

    @Test
    public void hidingCombatTrimsOnlyTheSpareSocialTileAndRestoresItOnReset()
    {
        TabPreset[] preset = {TabPreset.HIDE_COMBAT};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public TabPreset tabPreset() { return preset[0]; }
        });
        Widget combat = widget(ToplevelPreEoc.SIDE_MOVABLE_LAYER, null, 471, 564, 231, 36);
        Widget social = widget(ToplevelPreEoc.SIDE_STATIC_LAYER, null, 669, 564, 231, 36);
        Widget strip = widget(ToplevelPreEoc.SIDE_STATIC_BACKGROUND, social, 0, 0, 231, 36);
        Widget buttons = widget(ToplevelPreEoc.SIDE_STATIC, social, 33, 0, 198, 36);
        Widget first = widget(ToplevelPreEoc.STONE9, buttons, 0, 0, 33, 36);
        for (int i = 0; i < 3; i++)
        {
            hud.update();
            assertTrue(hidden(combat));
            assertFalse(hidden(strip) || hidden(first));
            assertEquals(33, strip.getRelativeX());
            assertEquals(198, strip.getWidth());
            assertEquals(36, strip.getHeight());
            assertEquals(0, first.getRelativeX());
        }
        preset[0] = TabPreset.NATIVE;
        hud.update();
        assertEquals(0, strip.getRelativeX());
        assertEquals(231, strip.getWidth());
        preset[0] = TabPreset.HIDE_COMBAT;
        hud.update();
        hud.suspend();
        assertEquals(0, strip.getRelativeX());
        assertEquals(231, strip.getWidth());
        assertFalse(hidden(combat));
    }

    @Test
    public void classicGroupAndIndividualRulesUseTheirOwnSlots()
    {
        TabPreset[] preset = {TabPreset.HIDE_COMBAT};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public TabPreset tabPreset() { return preset[0]; }
            public Visibility settingsTab() { return Visibility.HIDDEN; }
            public Visibility logoutX() { return Visibility.HIDDEN; }
        });
        int[][] layouts = {
            {InterfaceID.TOPLEVEL_OSRS_STRETCH, InterfaceID.ToplevelOsrsStretch.SIDE_TOP,
                InterfaceID.ToplevelOsrsStretch.STONE10, InterfaceID.ToplevelOsrsStretch.ICON10,
                InterfaceID.ToplevelOsrsStretch.STONE11, InterfaceID.ToplevelOsrsStretch.SIDE_BOTTOM}
        };
        for (int[] layout : layouts)
        {
            when(client.getTopLevelInterfaceId()).thenReturn(layout[0]);
            Widget row = widget(layout[1], null, 0, 0, 210, 32);
            Widget bottom = widget(layout[5], null, 0, 300, 210, 32);
            Widget logout = widget(layout[2], bottom, 90, 0, 30, 32);
            Widget icon = widget(layout[3], bottom, 95, 5, 20, 20);
            Widget settings = widget(layout[4], bottom, 120, 0, 30, 32);
            preset[0] = TabPreset.HIDE_COMBAT;
            hud.update();
            assertTrue(hidden(row) && hidden(settings));
            assertFalse(hidden(logout) || hidden(icon));
            preset[0] = TabPreset.HIDE_SOCIAL;
            hud.update();
            assertFalse(hidden(row));
            assertTrue(hidden(bottom) && hidden(logout) && hidden(icon));
            hud.suspend();
            assertEquals(120, settings.getRelativeX());
            assertFalse(hidden(row) || hidden(logout) || hidden(icon));
        }
    }

    @Test
    public void includedOrbsReturnToTheirSavedPositionAndVisibilityImmediately()
    {
        Widget map = widget(ToplevelPreEoc.MAP_CONTAINER, null, 689, 0, 211, 207);
        Widget base = widget(Orbs.UNIVERSE, map, 0, 10, 207, 197);
        Widget minimap = widget(ToplevelPreEoc.MINIMAP, map, 0, 0, 150, 150);
        for (int id : OrbLayout.IDS.values()) widget(id, base, 0, 0, 57, 34);
        widgets.get(Orbs.ORB_PRAYER).setHidden(true);
        widgets.get(Orbs.ORB_SPECENERGY).setHidden(true);
        boolean[] include = {true};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public Anchor anchor() { return Anchor.SIDE_PANEL; }
            public OrbSide orbSide() { return OrbSide.ABOVE; }
            public boolean includeOrbs() { return include[0]; }
        });
        hud.orbs.setManualLocation(new Point(95, 128));
        hud.update();
        Rectangle saved = hud.orbs.groupBounds();
        assertEquals(new Point(95, 128), saved.getLocation());
        hud.toggleMinimap();
        hud.update();
        assertTrue(hidden(minimap));
        assertNull(hud.orbs.groupBounds());
        for (int id : OrbLayout.IDS.values()) assertTrue(hidden(widgets.get(id)));
        include[0] = false;
        hud.update();
        assertTrue(hidden(minimap));
        assertEquals(saved, hud.orbs.groupBounds());
        include[0] = true;
        hud.update();
        hud.toggleMinimap();
        hud.update();
        assertFalse(hidden(minimap));
        assertFalse(hidden(widgets.get(Orbs.ORB_HEALTH)));
        assertFalse(hidden(widgets.get(Orbs.ORB_RUNENERGY)));
        assertTrue(hidden(widgets.get(Orbs.ORB_PRAYER)));
        assertTrue(hidden(widgets.get(Orbs.ORB_SPECENERGY)));
        assertEquals(saved, hud.orbs.groupBounds());
    }

    @Test
    public void minimapCanBeShownFromHiddenAndResetsToPanelRules()
    {
        Widget map = widget(ToplevelPreEoc.MINIMAP, null, 0, 0, 150, 150);
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public Visibility minimap() { return Visibility.WITH_PANEL; }
        });
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        hud.update();
        assertTrue(hidden(map));
        hud.toggleMinimap();
        hud.update();
        assertFalse(hidden(map));
        hud.toggleMinimap();
        hud.update();
        assertTrue(hidden(map));
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(3);
        hud.update();
        assertFalse(hidden(map));
        hud.toggleMinimap();
        hud.update();
        assertTrue(hidden(map));
        hud.reset();
        hud.update();
        assertFalse(hidden(map));
    }

    @Test
    public void minimapHotkeyOnlyActsInResizableClassicAndKeepsParent()
    {
        for (int mode : new int[]{InterfaceID.TOPLEVEL_OSRS_STRETCH, InterfaceID.TOPLEVEL})
        {
            boolean fixed = mode == InterfaceID.TOPLEVEL;
            when(client.getTopLevelInterfaceId()).thenReturn(mode);
            when(client.isResized()).thenReturn(!fixed);
            Widget parent = widget(fixed ? InterfaceID.Toplevel.MAPCONTAINER :
                InterfaceID.ToplevelOsrsStretch.MAP_CONTAINER, null, 0, 0, 211, 207);
            Widget map = widget(fixed ? InterfaceID.Toplevel.MINIMAP :
                InterfaceID.ToplevelOsrsStretch.MINIMAP, parent, 0, 0, 150, 150);
            hud.toggleMinimap();
            hud.update();
            assertEquals(!fixed, hidden(map));
            assertFalse(hidden(parent));
            hud.toggleMinimap();
            hud.update();
            assertFalse(hidden(map));
        }
    }

    @Test
    public void panelFollowsOnlyRequestedWidgetsAndRespectsNativeHiddenState()
    {
        Widget hp = widget(Orbs.ORB_HEALTH, null, 0, 0, 57, 34);
        Widget prayer = widget(Orbs.ORB_PRAYER, null, 0, 0, 57, 34);
        Widget xp = widget(Orbs.XP_DROPS, null, 0, 0, 30, 30);
        Widget world = widget(Orbs.ORB_WORLDMAP, null, 0, 0, 34, 34);
        world.setHidden(true);
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public Visibility orbVisibility() { return Visibility.WITH_PANEL; }
            public Visibility world() { return Visibility.HIDDEN; }
        });
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        hud.update();
        assertTrue(hidden(hp) && hidden(prayer));
        assertFalse(hidden(xp));
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(3);
        hud.update();
        assertFalse(hidden(hp) || hidden(prayer));
        hud.reset();
        assertTrue(hidden(world));
    }

    @Test
    public void chatShortcutLeavesChatCollapsedByTheGameToItsTabs()
    {
        for (Visibility mode : new Visibility[]{Visibility.NATIVE, Visibility.HIDDEN})
        {
            clearInvocations(client);
            hud = new GameHud(client, new ImmersiveUIConfig()
            {
                public Visibility chatMode() { return mode; }
            });
            Widget chat = widget(Chatbox.CHATAREA, null, 0, 0, 500, 130);
            Widget tabs = widget(Chatbox.CONTROLS, null, 0, 130, 500, 20);
            when(client.getVarcIntValue(VarClientID.CHAT_VIEW)).thenReturn(1337);
            hud.update();
            boolean masked = mode == Visibility.HIDDEN;
            assertEquals(masked, hidden(tabs));
            // Every press flips the tabs. Only the player can open one.
            for (int press = 0; press < 3; press++)
            {
                hud.toggleChat();
                hud.update();
                masked = !masked;
                assertEquals(masked, hidden(tabs));
                assertTrue(hud.chatHidden);
            }
            if (masked) hud.toggleChat();
            when(client.getVarcIntValue(VarClientID.CHAT_VIEW)).thenReturn(2);
            hud.update();
            assertFalse(hud.chatHidden || hidden(chat) || hidden(tabs));
            verify(client, never()).runScript(any(Object[].class));
            verify(client, never()).setVarcIntValue(anyInt(), anyInt());
        }
    }

    @Test
    public void draftKeepsChatHiddenButPromptsStillOpen()
    {
        Widget chat = widget(Chatbox.CHATAREA, null, 0, 0, 500, 130);
        hud.toggleChat();
        hud.update();
        assertTrue(hidden(chat));
        when(client.getVarcStrValue(VarClientID.CHATINPUT)).thenReturn("hello");
        hud.update();
        assertTrue(hidden(chat));
        assertEquals("hello", hud.typingLine());
        when(client.getVarcIntValue(VarClientID.MESLAYERMODE)).thenReturn(1);
        hud.update();
        assertFalse(hidden(chat));
        assertNull(hud.typingLine());
        when(client.getVarcIntValue(VarClientID.MESLAYERMODE)).thenReturn(0);
        hud.update();
        assertTrue(hidden(chat));
        hud.toggleChat();
        hud.update();
        assertFalse(hidden(chat));
    }

    @Test
    public void hudShortcutLeavesPanelsInventoryModalAndSceneAtNativePositions()
    {
        for (boolean modern : new boolean[]{true, false})
        {
            when(client.getTopLevelInterfaceId()).thenReturn(modern
                ? InterfaceID.TOPLEVEL_PRE_EOC : InterfaceID.TOPLEVEL_OSRS_STRETCH);
            Widget root = widget(100, null, 0, 0, 900, 600);
            Widget scene = widget(modern ? ToplevelPreEoc.VIEWPORT : ToplevelOsrsStretch.VIEWPORT, root, 0, 0, 900, 600);
            Widget panel = widget(modern ? ToplevelPreEoc.SIDE_CONTAINER : ToplevelOsrsStretch.SIDE_MENU, root, 700, 300, 200, 300);
            Widget item = widget(12345, panel, 10, 10, 28, 28);
            Widget logout = widget(modern ? ToplevelPreEoc.STONE10 : ToplevelOsrsStretch.STONE10,
                modern ? root : panel, 140, 0, 25, 25);
            Widget modal = widget(modern ? ToplevelPreEoc.MAINMODAL : ToplevelOsrsStretch.MAINMODAL, root, 150, 90, 400, 310);
            Widget map = widget(modern ? ToplevelPreEoc.MAP_CONTAINER : ToplevelOsrsStretch.MAP_CONTAINER, root, 689, 0, 211, 207);
            Widget box = widget(modern ? ToplevelPreEoc.CHAT_CONTAINER : ToplevelOsrsStretch.CHAT_CONTAINER, root, 0, 400, 500, 200);
            Widget chat = widget(Chatbox.CHATAREA, box, 0, 0, 500, 130);
            when(root.getStaticChildren()).thenReturn(new Widget[]{scene, panel, modal, map, box});
            when(client.getWidgetRoots()).thenReturn(new Widget[]{root});
            hud.update();
            hud.toggleHud();
            hud.update();
            assertTrue(hidden(chat) && hidden(map));
            assertEquals(modern, hidden(logout));
            assertFalse(hidden(panel) || hidden(scene) || hidden(modal) || mouse);
            assertEquals(new Point(710, 310), OrbLayout.origin(item));
            when(client.getVarcIntValue(VarClientID.MESLAYERMODE)).thenReturn(1);
            hud.update();
            assertFalse(hidden(chat));
            when(client.getVarcIntValue(VarClientID.MESLAYERMODE)).thenReturn(0);
            map.setHidden(true);
            hud.toggleHud();
            hud.update();
            assertTrue(map.isSelfHidden() && mouse);
            assertFalse(hidden(logout));
            assertEquals(689, map.getRelativeX());
            assertEquals(new Point(710, 310), OrbLayout.origin(item));
            verify(panel, never()).setNoClickThrough(anyBoolean());
            verify(map, never()).setHidden(false);
        }
    }

    @Test
    public void hudShortcutKeepsModernPanelAndConfiguredTabsThroughSharedParents()
    {
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public Visibility prayerTab() { return Visibility.HIDDEN; }
        });
        Widget root = widget(100, null, 0, 0, 900, 600);
        Widget scene = widget(ToplevelPreEoc.VIEWPORT, root, 0, 0, 900, 600);
        Widget shared = widget(ToplevelPreEoc.OVERLAY_HUD, root, 0, 0, 900, 600);
        Widget panel = widget(ToplevelPreEoc.SIDE_CONTAINER, shared, 700, 250, 200, 300);
        Widget top = widget(ToplevelPreEoc.SIDE_MOVABLE_LAYER, root, 500, 550, 190, 30);
        Widget bottom = widget(ToplevelPreEoc.SIDE_STATIC_LAYER, shared, 700, 550, 190, 30);
        Widget prayer = widget(ToplevelPreEoc.ICON5, top, 140, 0, 24, 24);
        Widget inventory = widget(ToplevelPreEoc.STONE3, top, 90, 0, 30, 30);
        Widget map = widget(ToplevelPreEoc.MAP_CONTAINER, shared, 700, 0, 200, 180);
        Widget box = widget(ToplevelPreEoc.CHAT_CONTAINER, root, 0, 400, 500, 200);
        Widget chat = widget(Chatbox.CHATAREA, box, 0, 0, 500, 130);
        when(client.getWidgetRoots()).thenReturn(new Widget[]{root});
        when(root.getStaticChildren()).thenReturn(new Widget[]{scene, shared, top, box});
        when(shared.getStaticChildren()).thenReturn(new Widget[]{panel, bottom, map});
        hud.update();
        hud.toggleHud();
        hud.update();
        assertTrue(hud.hidden && hidden(chat) && hidden(map) && hidden(prayer));
        assertFalse(hidden(panel) || hidden(inventory) || hidden(bottom) || hidden(scene));
        hud.update();
        assertFalse(hidden(panel) || hidden(inventory) || hidden(bottom));
        assertTrue(hidden(map) && hidden(prayer));
        hud.toggleHud();
        hud.update();
        assertFalse(hidden(chat) || hidden(map));
        assertTrue(hidden(prayer));
    }

    @Test
    public void hudShortcutPreservesClassicMenuAndNativeHiddenState()
    {
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        Widget scene = widget(InterfaceID.ToplevelOsrsStretch.VIEWPORT, null, 0, 0, 900, 600);
        Widget panel = widget(InterfaceID.ToplevelOsrsStretch.SIDE_MENU, null, 700, 300, 200, 300);
        Widget map = widget(InterfaceID.ToplevelOsrsStretch.MAP_CONTAINER, null, 700, 0, 200, 180);
        when(client.getWidgetRoots()).thenReturn(new Widget[]{scene, panel, map});
        hud.update();
        hud.toggleHud();
        hud.update();
        assertFalse(hidden(panel) || hidden(scene));
        assertTrue(hidden(map));
        panel.setHidden(true);
        hud.update();
        hud.suspend();
        assertTrue(hidden(panel));
        assertFalse(hidden(map));
    }

    @Test
    public void filtersOnlyTheTopActionAndRespectsExistingMouseSetting()
    {
        MenuEntry walk = mock(MenuEntry.class), use = mock(MenuEntry.class);
        when(walk.getOption()).thenReturn("<col=ffffff>WALK HERE</col>");
        when(use.getOption()).thenReturn("Use");
        when(menu.getMenuEntries()).thenReturn(new MenuEntry[]{use, walk});
        hud.update();
        assertTrue(mouse);
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public MouseText mouseText() { return MouseText.HIDE_LISTED; }
        });
        when(menu.getMenuEntries()).thenReturn(new MenuEntry[]{use, walk});
        hud.update();
        assertFalse(mouse);
        when(menu.getMenuEntries()).thenReturn(new MenuEntry[]{walk, use});
        hud.update();
        assertTrue(mouse);
        mouse = false;
        hud.update();
        hud.reset();
        assertFalse(mouse);
    }

    @Test
    public void detachedOrbsNeverOverwriteNativeClickChanges()
    {
        for (boolean modern : new boolean[]{true, false})
        {
            when(client.getTopLevelInterfaceId()).thenReturn(modern
                ? InterfaceID.TOPLEVEL_PRE_EOC : InterfaceID.TOPLEVEL_OSRS_STRETCH);
            Widget map = widget(modern ? ToplevelPreEoc.MAP_CONTAINER : ToplevelOsrsStretch.MAP_CONTAINER,
                null, 689, 0, 211, 207);
            Widget base = widget(Orbs.UNIVERSE, map, 0, 0, 207, 197);
            Widget hp = widget(Orbs.ORB_HEALTH, base, 0, 37, 57, 34);
            hud = new GameHud(client, new ImmersiveUIConfig()
            {
                public OrbSide orbSide() { return OrbSide.ABOVE; }
            });
            map.setNoClickThrough(true);
            hud.update();
            map.setNoClickThrough(false);
            hp.setNoClickThrough(true);
            clearInvocations(map, base, hp);
            hud.suspend();
            assertFalse(map.getNoClickThrough());
            assertTrue(hp.getNoClickThrough());
            hud.update();
            assertNotNull(hud.orbs.groupBounds());
            hud.reset();
            for (Widget w : new Widget[]{map, base, hp}) verify(w, never()).setNoClickThrough(anyBoolean());
        }
    }

    @Test
    public void detachedOrbsCannotExpandAClickBlockingAncestor()
    {
        Widget map = widget(ToplevelPreEoc.MAP_CONTAINER, null, 689, 0, 211, 207);
        Widget base = widget(Orbs.UNIVERSE, map, 0, 0, 207, 197);
        Widget hp = widget(Orbs.ORB_HEALTH, base, 0, 37, 57, 34);
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public OrbSide orbSide() { return OrbSide.ABOVE; }
        });
        for (Widget blocker : new Widget[]{base, map})
        {
            hud.update();
            assertNotNull(hud.orbs.groupBounds());
            assertFalse(hp.getNoClickThrough());
            blocker.setNoClickThrough(true);
            hud.update();
            assertTrue(blocker.getNoClickThrough());
            assertNull(hud.orbs.groupBounds());
            assertEquals(211, map.getWidth());
            assertEquals(207, base.getWidth());
            assertEquals(new Point(689, 37), OrbLayout.origin(hp));
            blocker.setNoClickThrough(false);
            hud.update();
            assertNotNull(hud.orbs.groupBounds());
        }
    }

    @Test
    @SuppressWarnings("deprecation")
    public void rowExpandsAncestorsPreservesOtherButtonsAndRestores()
    {
        Widget map = widget(ToplevelPreEoc.MAP_CONTAINER, null, 689, 0, 211, 207);
        Widget frame = widget(ToplevelPreEoc.MAP_MINIMAP, map, 0, 0, 211, 179);
        Widget container = widget(ToplevelPreEoc.ORBS, map, 0, 10, 207, 197);
        Widget base = widget(Orbs.UNIVERSE, container, 0, 0, 207, 197);
        Widget xp = widget(Orbs.XP_DROPS, base, 12, 5, 35, 35);
        Widget hp = widget(Orbs.ORB_HEALTH, base, 0, 37, 57, 34);
        Widget prayer = widget(Orbs.ORB_PRAYER, base, 0, 71, 57, 34);
        mockRenderedOrbs(hp, prayer);
        when(map.getStaticChildren()).thenReturn(new Widget[]{frame, container});
        when(container.getNestedChildren()).thenReturn(new Widget[]{base});
        when(base.getStaticChildren()).thenReturn(new Widget[]{xp, hp, prayer});
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public Anchor anchor() { return Anchor.FREE_MOVEMENT; }
            public OrbSide orbSide() { return OrbSide.ABOVE; }
            public String order() { return "prayer, hp"; }
        });
        for (int i = 0; i < 3; i++)
        {
            hud.update();
            assertEquals(new Point(736, 219), OrbLayout.origin(prayer));
            assertEquals(new Point(796, 219), OrbLayout.origin(hp));
            assertEquals(new Point(701, 15), OrbLayout.origin(xp));
            assertEquals(new Point(689, 0), OrbLayout.origin(frame));
            assertFalse(hp.getNoClickThrough());
        }
        ImmersiveUIPlugin plugin = new ImmersiveUIPlugin();
        FreeGroupOverlay handle = new FreeGroupOverlay(plugin, "orbs", hud.orbs.freeGroup);
        MapBoundsPass before = new MapBoundsPass(plugin, hud, true);
        MapBoundsPass after = new MapBoundsPass(plugin, hud, false);
        assertEquals(new java.awt.Dimension(117, 34), handle.render(null));
        assertEquals(new Point(736, 219), handle.getBounds().getLocation());
        handle.setPreferredLocation(new Point(20, 400));
        handle.getBounds().setLocation(20, 400);
        handle.render(null);
        hud.update();
        assertEquals(new Point(20, 400), OrbLayout.origin(prayer));
        assertEquals(new Point(80, 400), OrbLayout.origin(hp));
        assertEquals(new Point(689, 0), OrbLayout.origin(frame));
        before.render(null);
        assertEquals(211, map.getWidth());
        assertEquals(207, map.getHeight());
        assertEquals(689, map.getRelativeX());
        map.setRelativeX(600);
        map.setRelativeY(60);
        after.render(null);
        assertEquals(new Point(600, 60), OrbLayout.origin(frame));
        assertEquals(new Point(612, 75), OrbLayout.origin(xp));
        assertEquals(new Point(20, 400), OrbLayout.origin(prayer));
        assertEquals(new Point(80, 400), OrbLayout.origin(hp));
        handle.setPreferredLocation(null);
        handle.render(null);
        hud.update();
        assertEquals(new Point(647, 279), OrbLayout.origin(prayer));
        assertEquals(new Point(600, 60), OrbLayout.origin(frame));
        hud.reset();
        assertEquals(new Point(600, 107), OrbLayout.origin(hp));
        assertEquals(211, map.getWidth());
        assertFalse(hp.getNoClickThrough());
        assertEquals(new Point(612, 75), OrbLayout.origin(xp));
    }

    @Test
    public void runeLiteSnapBoundsWinOverConfiguredAnchorAndFollowStack()
    {
        Widget map = widget(ToplevelPreEoc.MAP_CONTAINER, null, 689, 0, 211, 207);
        Widget base = widget(Orbs.UNIVERSE, map, 0, 10, 207, 197);
        Widget hp = widget(Orbs.ORB_HEALTH, base, 0, 37, 57, 34);
        widget(ToplevelPreEoc.SIDE_BACKGROUND, null, 600, 320, 201, 270);
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public OrbSide orbSide() { return OrbSide.ABOVE; }
            public Anchor anchor() { return Anchor.SIDE_PANEL; }
            public int orbInset() { return 12; }
        });
        hud.update();
        OrbGroupOverlay handle = new OrbGroupOverlay(new ImmersiveUIPlugin(), hud.orbs, mock(ConfigManager.class));
        assertTrue(handle.isSnappable());
        handle.setPreferredPosition(OverlayPosition.TOP_LEFT);
        handle.setPreferredLocation(null);
        for (int y : new int[]{15, 62})
        {
            handle.getBounds().setLocation(12, y);
            handle.render(null);
            hud.update();
            assertEquals(new Point(12, y), OrbLayout.origin(hp));
            assertEquals(new Point(12, y), handle.getBounds().getLocation());
        }
        handle.setPreferredPosition(null);
        handle.revalidate();
        handle.render(null);
        hud.update();
        assertEquals(new Point(672, 274), OrbLayout.origin(hp));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void dragKeepsPanelOffsetThroughMovementClampingAndReload()
    {
        Widget map = widget(ToplevelPreEoc.MAP_CONTAINER, null, 689, 0, 211, 207);
        Widget base = widget(Orbs.UNIVERSE, map, 0, 10, 207, 197);
        Widget hp = widget(Orbs.ORB_HEALTH, base, 0, 37, 57, 34);
        Widget side = widget(ToplevelPreEoc.SIDE_BACKGROUND, null, 600, 320, 201, 270);
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public OrbSide orbSide() { return OrbSide.ABOVE; }
            public Anchor anchor() { return Anchor.SIDE_PANEL; }
            public int orbInset() { return 12; }
        };
        hud = new GameHud(client, config);
        hud.update();
        ConfigManager settings = mock(ConfigManager.class);
        OrbGroupOverlay handle = new OrbGroupOverlay(new ImmersiveUIPlugin(), hud.orbs, settings);
        handle.render(null);
        Point raw = new Point(-198, -36);
        handle.setPreferredLocation(raw);
        handle.getBounds().setLocation(702, 264);
        handle.render(null);
        hud.update();
        assertEquals(new Point(702, 264), OrbLayout.origin(hp));
        handle.saveOffset();
        verify(settings).setConfiguration(ImmersiveUIConfig.GROUP, OrbGroupOverlay.OFFSET_KEY, new Point(30, -10));
        for (int x : new int[]{790, 490})
        {
            side.setRelativeX(x);
            side.setRelativeY(280);
            hud.update();
            // Simulate the resolved, absolute preference being supplied again.
            handle.getBounds().setLocation(702, 264);
            handle.render(null);
            hud.update();
            assertEquals(new Point(Math.min(x + 102, 843), 224), OrbLayout.origin(hp));
            assertEquals(OrbLayout.origin(hp), handle.getBounds().getLocation());
        }
        hud.reset();
        hud = new GameHud(client, config);
        hud.update();
        when(settings.getConfiguration(ImmersiveUIConfig.GROUP, OrbGroupOverlay.OFFSET_KEY, Point.class))
            .thenReturn(new Point(30, -10));
        handle = new OrbGroupOverlay(new ImmersiveUIPlugin(), hud.orbs, settings);
        handle.setPreferredLocation(raw);
        handle.getBounds().setLocation(702, 264);
        handle.render(null);
        hud.update();
        assertEquals(new Point(592, 224), OrbLayout.origin(hp));
        handle.setPreferredLocation(null);
        handle.revalidate();
        handle.render(null);
        hud.update();
        handle.saveOffset();
        verify(settings).unsetConfiguration(ImmersiveUIConfig.GROUP, OrbGroupOverlay.OFFSET_KEY);
        assertEquals(new Point(562, 234), OrbLayout.origin(hp));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void repeatedPlacementAdoptsGameLayoutChanges()
    {
        Widget w = widget(50, null, 75, 12, 120, 25);
        WidgetChanges changes = new WidgetChanges();
        for (int i = 0; i < 5; i++)
        {
            changes.begin();
            Rectangle r = changes.original(w);
            r.translate(2, 2);
            changes.place(w, r);
            changes.finish();
            assertEquals(77, w.getRelativeX());
        }
        w.setRelativeX(190);
        changes.restore();
        assertEquals(190, w.getRelativeX());
        assertEquals(12, w.getRelativeY());
    }

    @Test
    @SuppressWarnings("deprecation")
    public void groupTracksSidePanelAndClampsAsOneBlock()
    {
        Widget map = widget(ToplevelPreEoc.MAP_CONTAINER, null, 689, 0, 211, 207);
        Widget base = widget(Orbs.UNIVERSE, map, 0, 10, 207, 197);
        Widget hp = widget(Orbs.ORB_HEALTH, base, 0, 37, 57, 34);
        Widget prayer = widget(Orbs.ORB_PRAYER, base, 0, 71, 57, 34);
        Widget side = widget(ToplevelPreEoc.SIDE_BACKGROUND, null, 600, 320, 201, 270);
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public OrbSide orbSide() { return OrbSide.ABOVE; }
            public Anchor anchor() { return Anchor.SIDE_PANEL; }
            public int orbInset() { return 12; }
        });
        hud.update();
        assertEquals(new Point(642, 274), OrbLayout.origin(hp));
        assertEquals(new Point(702, 274), OrbLayout.origin(prayer));
        side.setRelativeX(780);
        side.setRelativeY(220);
        hud.update();
        assertEquals(new Point(783, 174), OrbLayout.origin(hp));
        assertEquals(new Point(843, 174), OrbLayout.origin(prayer));
    }

    @Test
    public void draftDisabledUsesNativeChatAndFocusedInputsAreExcluded()
    {
        Widget chat = widget(Chatbox.CHATAREA, null, 0, 0, 500, 130);
        when(client.getVarcStrValue(VarClientID.CHATINPUT)).thenReturn("draft");
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public boolean showTypingInput() { return false; }
        });
        hud.toggleChat();
        hud.update();
        assertFalse(hidden(chat));
        assertNull(hud.typingLine());
        hud.reset();
        hud = new GameHud(client, new ImmersiveUIConfig() {});
        hud.toggleChat();
        hud.update();
        when(client.getFocusedInputFieldWidget()).thenReturn(chat);
        assertNull(hud.typingLine());
    }

    @Test
    public void draftShowsWhileTheHudIsHidden()
    {
        boolean[] typing = {true};
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public boolean showTypingInput() { return typing[0]; }
        });
        Widget box = widget(ToplevelPreEoc.CHAT_CONTAINER, null, 0, 400, 500, 200);
        Widget chat = widget(Chatbox.CHATAREA, box, 0, 0, 500, 130);
        when(client.getVarcStrValue(VarClientID.CHATINPUT)).thenReturn("draft");
        hud.update();
        assertNull(hud.typingLine());
        hud.toggleHud();
        hud.update();
        // The container keeps the key listener for typing.
        assertTrue(hud.chatHidden && hidden(chat));
        assertFalse(hidden(box));
        assertEquals("draft", hud.typingLine());
        when(client.getVarcIntValue(VarClientID.MESLAYERMODE)).thenReturn(1);
        hud.update();
        assertFalse(hud.chatHidden || hidden(chat));
        assertNull(hud.typingLine());
        when(client.getVarcIntValue(VarClientID.MESLAYERMODE)).thenReturn(0);
        typing[0] = false;
        hud.update();
        assertTrue(hud.chatHidden && hidden(box));
        assertNull(hud.typingLine());
        hud.toggleHud();
        hud.update();
        assertFalse(hud.chatHidden || hidden(chat));
    }

    @Test
    public void draftShowsWithFadingMessagesOff()
    {
        Widget chat = widget(Chatbox.CHATAREA, null, 0, 0, 500, 130);
        when(client.getVarcStrValue(VarClientID.CHATINPUT)).thenReturn("draft");
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public boolean fadeChat() { return false; }
        });
        hud.toggleChat();
        hud.update();
        assertTrue(hidden(chat));
        assertEquals("draft", hud.typingLine());
    }

    @Test
    public void orderAndBoundsAreDeterministic()
    {
        assertEquals(List.of("spec", "hp", "prayer", "run"), HudMath.order("SPEC, hp, spec, nope"));
        assertEquals(new Point(180, 0), HudMath.slot(OrbSide.ABOVE, 3, 4, 57, 34, 3));
        assertEquals(new Point(0, 111), HudMath.slot(OrbSide.LEFT, 3, 4, 57, 34, 3));
        assertEquals(new Point(60, 37), HudMath.slot(OrbSide.TWO_ROWS, 3, 4, 57, 34, 3));
    }

    private void fight(int tick, boolean target)
    {
        Player me = mock(Player.class), other = mock(Player.class);
        when(client.getLocalPlayer()).thenReturn(me);
        when(me.getInteracting()).thenReturn(target ? other : null);
        when(client.getVarbitValue(VarbitID.PVP_AREA_CLIENT)).thenReturn(1);
        when(client.getTickCount()).thenReturn(tick);
        hud.combat.sample(client);
        hud.update();
    }

    @Test
    public void combatControlsAppearWhileFightingAndLingerInBothLayouts()
    {
        for (int top : new int[]{InterfaceID.TOPLEVEL_PRE_EOC, InterfaceID.TOPLEVEL_OSRS_STRETCH})
        {
            widgets.clear();
            when(client.getTopLevelInterfaceId()).thenReturn(top);
            hud = new GameHud(client, new ImmersiveUIConfig()
            {
                public Visibility orbVisibility() { return Visibility.IN_COMBAT; }
                public Visibility store() { return Visibility.HIDDEN; }
                public Visibility minimap() { return Visibility.IN_COMBAT; }
                public Visibility chatMode() { return Visibility.IN_COMBAT; }
                public Visibility prayerTab() { return Visibility.IN_COMBAT; }
                public int combatSeconds() { return 10; }
            });
            boolean modern = top == InterfaceID.TOPLEVEL_PRE_EOC;
            Widget hp = widget(Orbs.ORB_HEALTH, null, 0, 0, 57, 34), prayer = widget(Orbs.ORB_PRAYER, null, 0, 40, 57, 34);
            Widget run = widget(Orbs.ORB_RUNENERGY, null, 0, 80, 57, 34), spec = widget(Orbs.ORB_SPECENERGY, null, 0, 120, 57, 34);
            Widget store = widget(Orbs.ORB_STORE, null, 0, 160, 34, 34), xp = widget(Orbs.XP_DROPS, null, 0, 200, 30, 30);
            Widget map = widget(modern ? ToplevelPreEoc.MINIMAP : ToplevelOsrsStretch.MINIMAP, null, 700, 0, 150, 150);
            Widget chat = widget(Chatbox.CHATAREA, null, 0, 400, 500, 130);
            Widget tab = widget(modern ? ToplevelPreEoc.STONE5 : ToplevelOsrsStretch.STONE5, null, 600, 300, 33, 36);
            hud.update();
            for (Widget w : new Widget[]{hp, prayer, run, spec, map, chat, tab}) assertTrue(hidden(w));
            assertFalse(hidden(xp));
            fight(10, true);
            for (Widget w : new Widget[]{hp, prayer, run, spec, map, chat, tab}) assertFalse(hidden(w));
            assertTrue(hidden(store));
            // Switching targets must not make the controls flicker.
            fight(27, false);
            for (Widget w : new Widget[]{hp, prayer, run, spec, map, chat, tab}) assertFalse(hidden(w));
            fight(28, false);
            for (Widget w : new Widget[]{hp, prayer, run, spec, map, chat, tab}) assertTrue(hidden(w));
        }
    }

    @Test
    public void shortcutChoicesHoldThroughCombat()
    {
        hud = new GameHud(client, new ImmersiveUIConfig()
        {
            public Visibility chatMode() { return Visibility.IN_COMBAT; }
            public Visibility minimap() { return Visibility.IN_COMBAT; }
            public int combatSeconds() { return 10; }
        });
        Widget chat = widget(Chatbox.CHATAREA, null, 0, 400, 500, 130);
        Widget map = widget(ToplevelPreEoc.MINIMAP, null, 700, 0, 150, 150);
        hud.update();
        hud.toggleChat();
        hud.toggleMinimap();
        hud.update();
        assertFalse(hidden(chat) || hidden(map));
        fight(5, true);
        assertFalse(hidden(chat) || hidden(map));
        hud.toggleChat();
        fight(6, true);
        assertTrue(hidden(chat));
        hud.resetChat();
        hud.update();
        assertFalse(hidden(chat));
        hud.toggleHud();
        hud.update();
        fight(7, true);
        assertTrue(hud.hidden);
    }

    @Test
    public void cellsUseResourcePackSpritesAndFollowChanges()
    {
        prepareTestOrb(ORB_PARTS[1]);
        Widget fill = widgets.get(Orbs.PRAYER_INDICATOR), icon = widgets.get(Orbs.PRAYER_ICON);
        when(fill.getSpriteId()).thenReturn(SpriteID.OrbFiller.PRAYER);
        when(icon.getSpriteId()).thenReturn(8);
        when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(99);
        when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(99);
        Map<Integer, SpritePixels> pack = new HashMap<>(), byWidget = new HashMap<>();
        when(client.getSpriteOverrides()).thenReturn(pack);
        when(client.getWidgetSpriteOverrides()).thenReturn(byWidget);
        assertEquals(MeterColours.PRAYER.getRGB(), orbPixel());
        pack.put(SpriteID.OrbFiller.PRAYER, solid(0xff00ff00));
        assertEquals(0xff00ff00, orbPixel());
        pack.put(SpriteID.OrbFiller.PRAYER, solid(0xff0000ff));
        assertEquals(0xff0000ff, orbPixel());
        byWidget.put(Orbs.PRAYER_INDICATOR, solid(0xffffff00));
        assertEquals(0xffffff00, orbPixel());
        pack.clear();
        byWidget.clear();
        assertEquals(MeterColours.PRAYER.getRGB(), orbPixel());
    }

    @Test
    public void cellsUseChosenColoursInEveryState()
    {
        prepareTestOrb(ORB_PARTS[3]);
        hud.update();
        when(client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(1000);
        boolean[] states = {true};
        MeterColours chosen = new MeterColours(client, new ImmersiveUIConfig()
        {
            public Color specialColor() { return new Color(200, 100, 50); }
            public boolean characterStates() { return states[0]; }
        }, new StatusEffects(), new GameSprites(client));
        Widget fill = widgets.get(Orbs.SPECENERGY_INDICATOR);
        assertEquals(new Color(200, 100, 50).getRGB(), cellPixel(chosen));
        when(client.getVarpValue(VarPlayerID.SA_ATTACK)).thenReturn(1);
        assertEquals(new Color(241, 133, 79).getRGB(), cellPixel(chosen));
        when(client.getVarpValue(VarPlayerID.SA_ATTACK)).thenReturn(0);
        // The game's fill for a weapon without a special attack.
        when(fill.getSpriteId()).thenReturn(SpriteID.OrbFiller.RUN);
        hud.update();
        assertEquals(new Color(140, 70, 35).getRGB(), cellPixel(chosen));
        states[0] = false;
        assertEquals(new Color(200, 100, 50).getRGB(), cellPixel(chosen));
    }

    private int cellPixel(MeterColours colours)
    {
        BufferedImage image = new BufferedImage(60, 60, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        hud.orbs.cells.draw(g, colours);
        g.dispose();
        return image.getRGB(3, 3);
    }

    private static SpritePixels solid(int rgb)
    {
        SpritePixels sprite = mock(SpritePixels.class);
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, rgb);
        when(sprite.toBufferedImage()).thenReturn(image);
        return sprite;
    }

    private int orbPixel()
    {
        BufferedImage image = new BufferedImage(60, 60, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        hud.update();
        hud.orbs.cells.draw(g, colours());
        g.dispose();
        return image.getRGB(1, 1);
    }

    @Test
    public void blackCellsCanBeSolidOrLoseTheirBackground()
    {
        BufferedImage icon = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        int last = 256;
        for (int transparency : new int[]{0, 30, 60, 80, 100})
        {
            BufferedImage image = new BufferedImage(50, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            StatusCells.drawBlack(g, new Rectangle(0, 0, 50, 32), icon, Color.RED, .5, false, StatusCells.alpha(transparency));
            g.dispose();
            int empty = image.getRGB(45, 16) >>> 24, edge = image.getRGB(0, 16) >>> 24;
            assertEquals(Math.round(255 * (100 - transparency) / 100.0), empty);
            assertTrue(edge >= empty && empty < last);
            assertEquals(transparency == 100, edge == 0);
            assertEquals(255, image.getRGB(5, 5) >>> 24);
            last = empty;
        }
    }

    @Test
    public void orbTimesStayWhileTheGameWritesItsNumberOverThem()
    {
        OrbDigits.Hold hold = new OrbDigits.Hold();
        assertEquals("18", hold.show("18", 5));
        assertEquals("0:10", hold.show("0:10", 6));
        assertEquals("0:10", hold.show("17", 6));
        assertEquals("0:10", hold.show("17", 7));
        assertEquals("0:09", hold.show("0:09", 7));
        assertEquals("0:09", hold.show("16", 9));
        assertEquals("16", hold.show("16", 10));
        assertEquals("12m", hold.show("12m", 11));
        assertEquals("12m", hold.show("99", 12));
        // A new session starts its ticks again.
        assertEquals("99", hold.show("99", 1));
    }

    @Test
    public void orbTimesUseTheOrbFontAndDoNotShift()
    {
        SpritePixels[] font = new SpritePixels[128];
        for (char c : "0123456789:m".toCharArray())
        {
            int width = c == '1' ? 3 : c == ':' ? 1 : 5, height = c == ':' ? 5 : 8;
            int[] pixels = new int[width * height];
            java.util.Arrays.fill(pixels, 1);
            font[c] = mock(SpritePixels.class);
            when(font[c].getWidth()).thenReturn(width);
            when(font[c].getHeight()).thenReturn(height);
            when(font[c].getPixels()).thenReturn(pixels);
            when(font[c].getOffsetY()).thenReturn(c == ':' ? 4 : 1);
        }
        when(client.getSprites(any(), eq(net.runelite.api.FontID.PLAIN_11), eq(0))).thenReturn(font);
        OrbDigits digits = new OrbDigits(client, Color.YELLOW, Color.ORANGE);
        BufferedImage ten = time(digits, "0:10"), nine = time(digits, "0:09");
        // The colon and the first digit stay where they are, level with the digits.
        for (int y = 0; y < 20; y++) for (int x = 0; x < 18; x++) assertEquals(ten.getRGB(x, y), nine.getRGB(x, y));
        assertEquals(Color.YELLOW.getRGB(), nine.getRGB(17, 5 + 3));
        assertNotEquals(Color.YELLOW.getRGB(), nine.getRGB(17, 5));
        assertFalse(digits.draw(ten.createGraphics(), "N/A", 20, 5, false));
    }

    private static BufferedImage time(OrbDigits digits, String text)
    {
        BufferedImage image = new BufferedImage(40, 20, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        assertTrue(digits.draw(g, text, 20, 5, false));
        g.dispose();
        return image;
    }
}
