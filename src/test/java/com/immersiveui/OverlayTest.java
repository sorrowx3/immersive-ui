package com.immersiveui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;
import net.runelite.api.ChatMessageType;
import net.runelite.api.FontTypeFace;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InterfaceID.ToplevelOsrsStretch;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class OverlayTest
{
    private Client client;
    private Graphics2D g;
    private BufferedImage image;

    @Before
    public void setup()
    {
        client = mock(Client.class);
        when(client.isResized()).thenReturn(true);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_PRE_EOC);
        when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
        when(client.getCanvasWidth()).thenReturn(800);
        when(client.getCanvasHeight()).thenReturn(600);
        image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
        g = image.createGraphics();
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
    }

    @After
    public void done()
    {
        g.dispose();
    }

    @Test
    public void minimalFrameTracksVisibleWidgetsWithBlackRimsAndClearCentres()
    {
        ImmersiveUIConfig.FrameStyle[] style = {ImmersiveUIConfig.FrameStyle.MINIMAL};
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public FrameStyle frame() { return style[0]; }
            public Dim dim() { return Dim.OFF; }
        };
        GameHud hud = new GameHud(client, config);
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config));
        g.setBackground(new Color(0, true));
        for (int top : new int[]{InterfaceID.TOPLEVEL_PRE_EOC, InterfaceID.TOPLEVEL_OSRS_STRETCH})
        {
            when(client.getTopLevelInterfaceId()).thenReturn(top);
            Widget map = mock(Widget.class), compass = mock(Widget.class);
            MapWidgets ids = MapWidgets.forLayout(top);
            when(client.getWidget(ids.minimap)).thenReturn(map);
            when(client.getWidget(ids.compass)).thenReturn(compass);
            when(map.getBounds()).thenReturn(new Rectangle(430, 30, 152, 152));
            when(compass.getBounds()).thenReturn(new Rectangle(406, 27, 35, 35));
            for (ImmersiveUIConfig.FrameStyle value : ImmersiveUIConfig.FrameStyle.values())
            {
                style[0] = value;
                g.clearRect(0, 0, 800, 600);
                overlay.render(g);
                int rim = value == ImmersiveUIConfig.FrameStyle.MINIMAL
                    ? Color.BLACK.getRGB() : 0;
                assertEquals(rim, image.getRGB(430, 106));
                assertEquals(rim, image.getRGB(406, 44));
                assertEquals(0, image.getRGB(506, 106));
                assertEquals(0, image.getRGB(423, 44));
            }
            style[0] = ImmersiveUIConfig.FrameStyle.MINIMAL;
            when(map.isHidden()).thenReturn(true);
            when(compass.getBounds()).thenReturn(new Rectangle(114, 140, 40, 40));
            g.clearRect(0, 0, 800, 600);
            overlay.render(g);
            assertEquals(0, image.getRGB(430, 106));
            assertEquals(0, image.getRGB(406, 44));
            assertEquals(Color.BLACK.getRGB(), image.getRGB(114, 160));
            when(compass.isHidden()).thenReturn(true);
            g.clearRect(0, 0, 800, 600);
            overlay.render(g);
            assertEquals(0, image.getRGB(114, 160));
        }
    }

    @Test
    public void wrapPreservesLongWordsAndParagraphBreaks()
    {
        int width = g.getFontMetrics().charWidth('x') * 5;
        List<String> lines = ChatFeed.wrap(g.getFontMetrics(), "abc defghijk\nxyz", width);
        assertEquals(List.of("abc", "defgh", "ijk", "xyz"), lines);
        assertEquals(List.of("a", "b"), ChatFeed.wrap(g.getFontMetrics(), "ab", 1));
    }

    @Test
    public void timingAndPrivacyApplyToActualDrawing()
    {
        assertEquals(1f, ChatFeed.opacity(0, 7, 3), 0f);
        assertEquals(0.5f, ChatFeed.opacity(8_500_000_000L, 7, 3), 0f);
        assertEquals(0f, ChatFeed.opacity(10_000_000_000L, 7, 3), 0f);
        ChatFeed feed = new ChatFeed(new ImmersiveUIConfig()
        {
            public boolean privateChat() { return false; }
        });
        ChatMessage m = new ChatMessage();
        m.setMessage("Hello");
        m.setName("Player");
        m.setType(ChatMessageType.PRIVATECHAT);
        feed.add(m, 0);
        feed.render(g, 0, 800, 600, true, null);
        assertEquals(0, image.getRGB(15, 555));
        m.setType(ChatMessageType.GAMEMESSAGE);
        feed.add(m, 0);
        feed.render(g, 0, 800, 600, true, null);
        assertTrue(image.getRGB(15, 555) != 0);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        feed.render(g, 10_000_000_000L, 800, 600, true, null);
        assertEquals(0, image.getRGB(15, 555));
    }

    @Test
    public void allFourMessageSourcesAreIncludedByDefault()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig() {};
        for (ChatMessageType type : new ChatMessageType[]{ChatMessageType.GAMEMESSAGE,
            ChatMessageType.PUBLICCHAT, ChatMessageType.FRIENDSCHAT, ChatMessageType.CLAN_CHAT,
            ChatMessageType.PRIVATECHAT, ChatMessageType.PRIVATECHATOUT})
        {
            ChatFeed feed = new ChatFeed(config);
            ChatMessage m = new ChatMessage();
            m.setName("Player");
            m.setMessage("Hello");
            m.setType(type);
            feed.add(m, 0);
            g.setBackground(new Color(0, true));
            g.clearRect(0, 0, 800, 600);
            feed.render(g, 0, 800, 600, true, null);
            assertNotEquals(type.name(), 0, image.getRGB(15, 555));
        }
    }

    @Test
    public void idleDimResetsAfterInputAndLeavesGraphicsUntouched()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public Dim dim() { return Dim.FULL_CANVAS; }
        };
        GameHud hud = new GameHud(client, config);
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config));
        long[] now = {0};
        overlay.clock = () -> now[0];
        when(client.getMouseIdleTicks()).thenReturn(15000);
        when(client.getKeyboardIdleTicks()).thenReturn(14999);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 800, 600);
        overlay.render(g);
        assertEquals(Color.WHITE.getRGB(), image.getRGB(5, 5));
        when(client.getKeyboardIdleTicks()).thenReturn(15000);
        now[0] += HudOverlay.DIM_NANOS / 2;
        overlay.render(g);
        int fading = image.getRGB(5, 5) & 255;
        g.fillRect(0, 0, 800, 600);
        now[0] += HudOverlay.DIM_NANOS / 2;
        overlay.render(g);
        int idle = image.getRGB(5, 5) & 255;
        assertEquals(115, idle);
        assertTrue(fading > idle && fading < 255);
        assertEquals(Color.WHITE, g.getColor());
        g.fillRect(0, 0, 800, 600);
        when(client.getKeyboardIdleTicks()).thenReturn(0);
        now[0] += HudOverlay.WAKE_NANOS;
        overlay.render(g);
        int active = image.getRGB(5, 5) & 255;
        assertEquals(255, active);
        assertTrue(idle > 0 && idle < active);
    }

    @Test
    public void sidePanelExclusionSurvivesOverlappingHudAndFullCanvasIdleDimming()
    {
        boolean[] dimPanel = {false};
        ImmersiveUIConfig.Dim[] mode = {ImmersiveUIConfig.Dim.HUD};
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean dimSidePanel() { return dimPanel[0]; }
            public Dim dim() { return mode[0]; }
        };
        when(client.isResized()).thenReturn(true);
        when(client.getMouseIdleTicks()).thenReturn(16000);
        when(client.getKeyboardIdleTicks()).thenReturn(16000);
        when(client.getMouseCanvasPosition()).thenReturn(new net.runelite.api.Point(0, 0));
        Widget panel = mock(Widget.class), tabs = mock(Widget.class), overlapping = mock(Widget.class);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(panel);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_STATIC_LAYER)).thenReturn(tabs);
        when(client.getWidget(InterfaceID.Chatbox.CHATAREA)).thenReturn(overlapping);
        when(panel.getBounds()).thenReturn(new Rectangle(500, 200, 200, 300));
        when(tabs.getBounds()).thenReturn(new Rectangle(500, 500, 200, 32));
        when(overlapping.getBounds()).thenReturn(new Rectangle(250, 250, 320, 280));
        GameHud hud = new GameHud(client, config);
        hud.modern = true;
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config));
        for (ImmersiveUIConfig.Dim area : new ImmersiveUIConfig.Dim[]{ImmersiveUIConfig.Dim.HUD, ImmersiveUIConfig.Dim.FULL_CANVAS})
        {
            mode[0] = area;
            for (boolean enabled : new boolean[]{false, true, false})
            {
                dimPanel[0] = enabled;
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, 800, 600);
                overlay.render(g);
                assertEquals(!enabled, image.getRGB(510, 300) == Color.WHITE.getRGB());
                assertEquals(!enabled, image.getRGB(510, 520) == Color.WHITE.getRGB());
                assertNotEquals(Color.WHITE.getRGB(), image.getRGB(350, 300));
                assertEquals(area == ImmersiveUIConfig.Dim.HUD, image.getRGB(90, 90) == Color.WHITE.getRGB());
            }
        }
        when(panel.getBounds()).thenReturn(new Rectangle(100, 100, 200, 300));
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 800, 600);
        overlay.render(g);
        assertEquals(Color.WHITE.getRGB(), image.getRGB(110, 110));
        assertNotEquals(Color.WHITE.getRGB(), image.getRGB(510, 300));
    }

    @Test
    public void panelOnlyKeepsBarsWithoutDimmingTheSceneOrShowingChat()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public int shade() { return 12; }
            public boolean barsEnabled() { return true; }
            public boolean onlyHidden() { return false; }
            public boolean brighten() { return false; }
            public Dim dim() { return Dim.FULL_CANVAS; }
        };
        Widget side = mock(Widget.class);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(side);
        when(side.getBounds()).thenReturn(new Rectangle(500, 200, 200, 300));
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(90);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(70);
        GameHud hud = new GameHud(client, config);
        hud.hidden = hud.modern = true;
        ChatFeed feed = new ChatFeed(config);
        ChatMessage message = new ChatMessage();
        message.setType(ChatMessageType.GAMEMESSAGE);
        message.setMessage("An example");
        feed.add(message, System.nanoTime());
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, feed);
        overlay.render(g);
        assertTrue(new Color(image.getRGB(504, 400)).getRed() > 100);
        assertNotEquals(0, image.getRGB(540, 400));
        assertEquals(0, image.getRGB(25, 25));
        assertEquals(0, image.getRGB(15, 555));
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        overlay.render(g);
        assertEquals(0, image.getRGB(504, 400));
    }

    @Test
    public void swappedBarsGlowByMeterOnlyWhenVisible()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean barsEnabled() { return true; }
            public Edge prayerEdge() { return Edge.LEFT; }
            public Edge hpEdge() { return Edge.RIGHT; }
            public GlowMode prayerGlowMode() { return GlowMode.OFF; }
            public Dim dim() { return Dim.OFF; }
        };
        Widget panel = mock(Widget.class);
        when(panel.getBounds()).thenReturn(new Rectangle(500, 200, 200, 300));
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(panel);
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(80);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(0);
        GameHud hud = new GameHud(client, config);
        hud.modern = true;
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config));
        overlay.render(g);
        assertEquals(0, image.getRGB(499, 350));
        assertNotEquals(0, image.getRGB(700, 350));
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        overlay.render(g);
        assertEquals(0, image.getRGB(700, 350));
    }

    @Test
    public void hpAndPrayerFollowOppositePanelEdgesAndHideWithPanel()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean barsEnabled() { return true; }
            public Dim dim() { return Dim.OFF; }
        };
        Widget w = mock(Widget.class);
        when(w.getBounds()).thenReturn(new Rectangle(500, 250, 200, 300));
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(w);
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(80);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(40);
        when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(90);
        when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(90);
        GameHud hud = new GameHud(client, config);
        hud.modern = true;
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config));
        overlay.render(g);
        assertEquals(0, image.getRGB(504, 285) & 0xffffff);
        assertEquals(config.hpColor().getRGB(), image.getRGB(504, 500));
        assertEquals(config.prayerColor().getRGB(), image.getRGB(695, 285));
        assertEquals(0, image.getRGB(600, 500));
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        overlay.render(g);
        assertEquals(0, image.getRGB(504, 500));
    }


    @Test
    public void oneTickDelayKeepsBothBarsThroughCombatAndHidesOnNextIdleTick()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean barsEnabled() { return true; }
            public int hideAfterCombatDelay() { return 1; }
            public Dim dim() { return Dim.OFF; }
        };
        Widget side = mock(Widget.class);
        when(side.getBounds()).thenReturn(new Rectangle(500, 250, 200, 300));
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(side);
        Player me = mock(Player.class);
        Player target = mock(Player.class);
        when(client.getLocalPlayer()).thenReturn(me);
        when(client.getVarbitValue(VarbitID.PVP_AREA_CLIENT)).thenReturn(1);
        when(me.getInteracting()).thenReturn(target);
        GameHud hud = new GameHud(client, config);
        hud.modern = true;
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config));
        overlay.render(g);
        assertEquals(0, image.getRGB(504, 300));
        when(client.getTickCount()).thenReturn(34);
        hud.combat.sample(client);
        when(client.getTickCount()).thenReturn(35);
        overlay.render(g);
        assertNotEquals(0, image.getRGB(504, 300));
        assertNotEquals(0, image.getRGB(695, 300));
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        when(me.getInteracting()).thenReturn(null);
        hud.combat.sample(client);
        overlay.render(g);
        assertEquals(0, image.getRGB(504, 300));
        assertEquals(0, image.getRGB(695, 300));
    }

    @Test
    public void classicBarsUseLiveContentBoundsAndAvoidBothTabRows()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean barsEnabled() { return true; }
            public Edge runEdge() { return Edge.TOP; }
            public Edge specialEdge() { return Edge.BOTTOM; }
            public boolean values() { return true; }
            public Dim dim() { return Dim.OFF; }
        };
        Widget menu = mock(Widget.class), content = mock(Widget.class);
        when(menu.getId()).thenReturn(ToplevelOsrsStretch.SIDE_MENU);
        when(content.getId()).thenReturn(ToplevelOsrsStretch.SIDE_CONTAINER);
        when(content.getParent()).thenReturn(menu);
        when(client.getWidget(ToplevelOsrsStretch.SIDE_CONTAINER)).thenReturn(content);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(99);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(90);
        when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(99);
        when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(80);
        when(client.getEnergy()).thenReturn(7500);
        when(client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(500);
        GameHud hud = new GameHud(client, config);
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config));
        for (Rectangle panel : List.of(new Rectangle(559, 265, 241, 335), new Rectangle(15, 20, 281, 365)))
        {
            Rectangle inner = new Rectangle(panel.x + 25, panel.y + 37, panel.width - 51, panel.height - 74);
            when(menu.getBounds()).thenReturn(panel);
            when(content.getBounds()).thenReturn(inner);
            g.setBackground(new Color(0, true));
            g.clearRect(0, 0, 800, 600);
            overlay.render(g);
            int x = inner.x, y = inner.y, end = x + inner.width, bottom = y + inner.height;
            assertEquals(config.hpColor().getRGB(), image.getRGB(x - 4, y + 120));
            assertEquals(config.prayerColor().getRGB(), image.getRGB(end + 4, y + 120));
            assertEquals(config.runColor().getRGB(), image.getRGB(x + 12, y + 4));
            assertEquals(config.specialColor().getRGB(), image.getRGB(x + 12, bottom - 4));
            assertEquals(0, image.getRGB(x, y + 120));
            assertEquals(0, image.getRGB(end - 1, y + 120));
            assertNotEquals(0, image.getRGB(x - 8, bottom - 1));
            assertNotEquals(0, image.getRGB(end + 7, bottom - 1));
            for (int i = panel.x; i < panel.x + panel.width; i++)
            {
                assertEquals(0, image.getRGB(i, y - 1));
                assertEquals(0, image.getRGB(i, bottom));
            }
        }
    }

    @Test
    public void classicFillerBoundsSizeEachStackAndModernRestoresConfiguredThickness()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public Edge runEdge() { return Edge.LEFT; }
            public Edge specialEdge() { return Edge.BOTTOM; }
            public Color hpColor() { return Color.RED; }
            public Color runColor() { return Color.YELLOW; }
            public int barWidth() { return 6; }
            public boolean values() { return false; }
            public boolean glowEnabled() { return false; }
            public boolean hideFull() { return false; }
        };
        Widget left = mock(Widget.class), right = mock(Widget.class), content = mock(Widget.class);
        when(client.getWidget(ToplevelOsrsStretch.SIDE_MENU_GRAPHIC1)).thenReturn(left);
        when(client.getWidget(ToplevelOsrsStretch.SIDE_MENU_GRAPHIC2)).thenReturn(right);
        when(content.getId()).thenReturn(ToplevelOsrsStretch.SIDE_CONTAINER);
        when(content.getBounds()).thenReturn(new Rectangle(125, 137, 190, 261));
        when(right.getBounds()).thenReturn(new Rectangle(312, 137, 26, 261));
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(95);
        when(client.getEnergy()).thenReturn(9500);
        PanelBars bars = new PanelBars(client, config);
        g.setBackground(new Color(0, true));
        for (int width : new int[]{26, 21})
        {
            int start = 128 - width;
            when(left.getBounds()).thenReturn(new Rectangle(start, 137, width, 261));
            g.clearRect(0, 0, 800, 600);
            bars.draw(g, content, 800, 600, 0);
            for (int x = 95; x < 345; x++)
            {
                boolean side = (x >= start && x < 128) || (x >= 312 && x < 338);
                assertEquals(side, image.getRGB(x, 250) != 0);
                assertEquals(x >= start && x < 338, image.getRGB(x, 397) != 0);
                assertEquals(0, image.getRGB(x, 136));
                assertEquals(0, image.getRGB(x, 398));
            }
            assertEquals(config.hpColor().getRGB(), image.getRGB(start + width / 2 - 2, 250));
            assertEquals(config.runColor().getRGB(), image.getRGB(start + width / 2 + 1, 250));
            assertEquals(0, image.getRGB(160, 391));
            assertNotEquals(0, image.getRGB(160, 392));
        }
        when(content.getId()).thenReturn(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND);
        when(content.getSpriteId()).thenReturn(-1);
        g.clearRect(0, 0, 800, 600);
        bars.draw(g, content, 800, 600, 0);
        for (int x = 95; x < 345; x++)
            assertEquals((x >= 125 && x < 137) || (x >= 309 && x < 315), image.getRGB(x, 250) != 0);
    }

    @Test
    public void classicBarsRespectPanelVisibilityHudShortcutAndLayoutSwitches()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean barsEnabled() { return true; }
            public boolean hideFull() { return true; }
            public Dim dim() { return Dim.OFF; }
        };
        Widget classic = mock(Widget.class);
        when(classic.getId()).thenReturn(ToplevelOsrsStretch.SIDE_CONTAINER);
        when(classic.getBounds()).thenReturn(new Rectangle(100, 100, 190, 261));
        when(client.getWidget(ToplevelOsrsStretch.SIDE_CONTAINER)).thenReturn(classic);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(90);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(40);
        GameHud hud = new GameHud(client, config);
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config));
        hud.hidden = true;
        overlay.render(g);
        assertNotEquals(0, image.getRGB(96, 330));
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        hud.hidden = false;
        when(classic.isHidden()).thenReturn(true);
        overlay.render(g);
        assertEquals(0, image.getRGB(96, 330));
        when(classic.isHidden()).thenReturn(false);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(90);
        overlay.render(g);
        assertEquals(0, image.getRGB(96, 330));
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(40);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL);
        overlay.render(g);
        assertEquals(0, image.getRGB(96, 330));
        Widget modern = mock(Widget.class);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_PRE_EOC);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(modern);
        when(modern.getBounds()).thenReturn(new Rectangle(100, 100, 204, 275));
        hud.modern = true;
        overlay.render(g);
        assertEquals(0, image.getRGB(96, 330));
        assertNotEquals(0, image.getRGB(104, 330));
    }

    @Test
    public void nativeBarsReachOuterPanelBorderAndFollowPanelMovement()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean glowEnabled() { return false; }
            public Edge specialEdge() { return Edge.BOTTOM; }
        };
        Widget side = mock(Widget.class), parent = mock(Widget.class);
        when(parent.getId()).thenReturn(InterfaceID.ToplevelPreEoc.SIDE_CONTAINER);
        when(side.getParent()).thenReturn(parent);
        when(side.getSpriteTiling()).thenReturn(true);
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(99);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(99);
        PanelBars bars = new PanelBars(client, config);
        for (Rectangle panel : List.of(new Rectangle(20, 11, 204, 275), new Rectangle(596, 325, 204, 275)))
        {
            Rectangle inside = new Rectangle(panel);
            inside.grow(-1, -1);
            when(side.getBounds()).thenReturn(inside);
            when(parent.getBounds()).thenReturn(panel);
            bars.draw(g, side, 800, 600, 0);
            int bottom = panel.y + panel.height - 1;
            for (int x = panel.x; x < panel.x + panel.width; x++)
                assertNotEquals(0, image.getRGB(x, bottom));
            assertTrue(new Color(image.getRGB(panel.x + 2, bottom - 1)).getRed() > 100);
            assertNotEquals(0, image.getRGB(panel.x, panel.y));
            assertEquals(0, image.getRGB(panel.x, panel.y - 1));
            if (bottom < 599) assertEquals(0, image.getRGB(panel.x, bottom + 1));
        }
    }

    @Test
    public void fourBarsMeetAtCornersAndFollowPaddedSpriteAtScreenEdge()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public Edge runEdge() { return Edge.TOP; }
            public Edge specialEdge() { return Edge.BOTTOM; }
            public boolean glowEnabled() { return false; }
        };
        Widget side = mock(Widget.class);
        when(side.getSpriteId()).thenReturn(42);
        when(side.getBounds()).thenReturn(new Rectangle(596, 324, 204, 276));
        SpritePixels sprite = mock(SpritePixels.class);
        when(sprite.getMaxWidth()).thenReturn(204);
        when(sprite.getMaxHeight()).thenReturn(276);
        when(sprite.getWidth()).thenReturn(200);
        when(sprite.getHeight()).thenReturn(272);
        when(sprite.getOffsetX()).thenReturn(2);
        when(sprite.getOffsetY()).thenReturn(2);
        when(client.getSpriteOverrides()).thenReturn(java.util.Map.of(42, sprite));
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(99);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(99);
        when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(99);
        when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(96);
        when(client.getEnergy()).thenReturn(5000);
        when(client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(750);
        PanelBars bars = new PanelBars(client, config);
        bars.draw(g, side, 800, 600, 0);
        assertEquals(new Rectangle(596, 324, 204, 276), side.getBounds());
        for (int y = 324; y < 600; y++)
        {
            for (int x = 596; x < 800; x++)
            {
                boolean expected = x >= 598 && x < 798 && y >= 326 && y < 598
                    && (x < 606 || x >= 790 || y < 334 || y >= 590);
                assertEquals(expected, image.getRGB(x, y) != 0);
            }
        }
        assertEquals(config.hpColor().getRGB(), image.getRGB(600, 380));
        assertEquals(config.prayerColor().getRGB(), image.getRGB(795, 380));
        assertEquals(config.runColor().getRGB(), image.getRGB(697, 330));
        assertEquals(0, image.getRGB(698, 330) & 0xffffff);
        assertEquals(config.specialColor().getRGB(), image.getRGB(742, 594));
        assertEquals(0, image.getRGB(744, 594) & 0xffffff);
        when(side.getBounds()).thenReturn(new Rectangle(0, 0, 204, 276));
        bars.draw(g, side, 800, 600, 0);
        assertNotEquals(0, image.getRGB(2, 2));
        assertNotEquals(0, image.getRGB(201, 273));
        assertEquals(0, image.getRGB(202, 274));
        // A replacement pack can bake the padding into a full-sized sprite.
        SpritePixels pack = mock(SpritePixels.class);
        when(pack.getMaxWidth()).thenReturn(204);
        when(pack.getMaxHeight()).thenReturn(276);
        when(pack.getWidth()).thenReturn(204);
        when(pack.getHeight()).thenReturn(276);
        int[] pixels = new int[204 * 276];
        for (int y = 3; y < 270; y++)
            java.util.Arrays.fill(pixels, y * 204 + 4, y * 204 + 199, 0xffffff);
        when(pack.getPixels()).thenReturn(pixels);
        when(client.getSpriteOverrides()).thenReturn(java.util.Map.of(42, pack));
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        bars.draw(g, side, 800, 600, 0);
        bars.draw(g, side, 800, 600, 0);
        verify(pack, times(1)).getPixels();
        assertEquals(0, image.getRGB(3, 3));
        assertNotEquals(0, image.getRGB(4, 3));
        assertNotEquals(0, image.getRGB(198, 269));
        assertEquals(0, image.getRGB(198, 270));
    }

    @Test
    public void sameEdgeStacksInOrderAndFullBarsReleaseTheirSlots()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public Edge hpEdge() { return Edge.OFF; }
            public Edge prayerEdge() { return Edge.OFF; }
            public Edge runEdge() { return Edge.RIGHT; }
            public Edge specialEdge() { return Edge.RIGHT; }
            public boolean hideFull() { return true; }
        };
        Widget side = mock(Widget.class);
        when(side.getSpriteId()).thenReturn(-1);
        when(side.getBounds()).thenReturn(new Rectangle(600, 320, 200, 280));
        when(client.getEnergy()).thenReturn(9000);
        when(client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(500);
        PanelBars bars = new PanelBars(client, config);
        bars.draw(g, side, 800, 600, 0);
        assertEquals(config.runColor().getRGB(), image.getRGB(796, 550));
        assertEquals(config.specialColor().getRGB(), image.getRGB(788, 550));
        assertEquals(0, image.getRGB(783, 550));
        when(client.getEnergy()).thenReturn(10000);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        bars.draw(g, side, 800, 600, 0);
        assertEquals(config.specialColor().getRGB(), image.getRGB(796, 550));
        assertEquals(0, image.getRGB(788, 550));
    }

    @Test
    public void draftAppearsWithoutIncomingMessagesAndCaretBlinks()
    {
        ChatFeed feed = new ChatFeed(new ImmersiveUIConfig() {});
        feed.render(g, 0, 800, 600, true, "hello");
        int[] on = image.getRGB(14, 545, 70, 22, null, 0, 70);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        feed.render(g, 550_000_000L, 800, 600, true, "hello");
        int[] off = image.getRGB(14, 545, 70, 22, null, 0, 70);
        assertFalse(java.util.Arrays.equals(on, off));
        assertTrue(java.util.Arrays.stream(off).anyMatch(pixel -> (pixel & 0xffffff) != 0));
        g.clearRect(0, 0, 800, 600);
        feed.render(g, 600_000_000L, 800, 600, true, null);
        assertEquals(0, image.getRGB(15, 555));
        assertEquals("...6789", ChatFeed.tail(g.getFontMetrics(), "0123456789", g.getFontMetrics().stringWidth("1234567")));
    }

    @Test
    public void hiddenHudKeepsTheSceneClearInPlayAndDimsItWhenIdle()
    {
        for (boolean dimPanel : new boolean[]{true, false})
        for (ImmersiveUIConfig.Dim area : ImmersiveUIConfig.Dim.values())
        {
            ImmersiveUIConfig config = new ImmersiveUIConfig()
            {
                public Dim dim() { return area; }
                public int shade() { return 20; }
                public boolean dimSidePanel() { return dimPanel; }
                public boolean brighten() { return false; }
            };
            when(client.getMouseCanvasPosition()).thenReturn(new net.runelite.api.Point(0, 0));
            Widget panel = mock(Widget.class);
            when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(panel);
            when(panel.getBounds()).thenReturn(new Rectangle(500, 200, 200, 300));
            GameHud hud = new GameHud(client, config);
            hud.hidden = hud.modern = true;
            HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config));
            long[] now = {0};
            overlay.clock = () -> now[0];
            boolean tintPanel = dimPanel && area != ImmersiveUIConfig.Dim.OFF;
            for (boolean idle : new boolean[]{false, true, false})
            {
                when(client.getMouseIdleTicks()).thenReturn(idle ? 99999 : 0);
                when(client.getKeyboardIdleTicks()).thenReturn(idle ? 99999 : 0);
                now[0] += HudOverlay.DIM_NANOS;
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, 800, 600);
                overlay.render(g);
                assertEquals(idle && area == ImmersiveUIConfig.Dim.FULL_CANVAS ? 115 : 255, image.getRGB(50, 50) & 255);
                assertEquals(!tintPanel ? 255 : idle ? 115 : 204, image.getRGB(600, 300) & 255);
            }
        }
    }

    @Test
    public void indicatorsDimTheirArtworkWithoutTintingEmptySpace()
    {
        boolean[] brighten = {false};
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public int shade() { return 50; }
            public boolean brighten() { return brighten[0]; }
        };
        when(client.getMouseCanvasPosition()).thenReturn(new net.runelite.api.Point(110, 110));
        Widget buffs = mock(Widget.class), buff = mock(Widget.class), empty = mock(Widget.class);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.BUFF_BAR)).thenReturn(buffs);
        when(buffs.getBounds()).thenReturn(new Rectangle(100, 100, 300, 100));
        when(buffs.getDynamicChildren()).thenReturn(new Widget[]{buff, empty, null});
        when(buff.getType()).thenReturn(WidgetType.GRAPHIC);
        when(buff.getSpriteId()).thenReturn(4);
        // The game clips artwork at its container.
        when(buff.getBounds()).thenReturn(new Rectangle(90, 100, 50, 40));
        when(empty.getType()).thenReturn(WidgetType.GRAPHIC);
        when(empty.getSpriteId()).thenReturn(-1);
        when(empty.getBounds()).thenReturn(new Rectangle(200, 100, 40, 40));
        Widget messages = mock(Widget.class), line = mock(Widget.class);
        FontTypeFace font = mock(FontTypeFace.class);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.PM_CONTAINER)).thenReturn(messages);
        when(messages.getBounds()).thenReturn(new Rectangle(0, 400, 500, 60));
        when(messages.getNestedChildren()).thenReturn(new Widget[]{line});
        when(line.getType()).thenReturn(WidgetType.TEXT);
        when(line.getText()).thenReturn("<col=00ffff>From Zezima: hi</col>");
        when(line.getFont()).thenReturn(font);
        when(font.getTextWidth("From Zezima: hi")).thenReturn(80);
        when(line.getBounds()).thenReturn(new Rectangle(0, 440, 500, 14));
        GameHud hud = new GameHud(client, config);
        hud.modern = true;
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config));
        for (boolean hover : new boolean[]{false, true})
        {
            brighten[0] = hover;
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, 800, 600);
            overlay.render(g);
            assertEquals(hover, image.getRGB(110, 110) == Color.WHITE.getRGB());
            assertNotEquals(Color.WHITE.getRGB(), image.getRGB(40, 445));
            for (int[] clear : new int[][]{{95, 110}, {210, 110}, {300, 150}, {200, 445}, {40, 420}})
                assertEquals(Color.WHITE.getRGB(), image.getRGB(clear[0], clear[1]));
        }
        hud.changes.hide(buffs);
        brighten[0] = false;
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 800, 600);
        overlay.render(g);
        assertEquals(Color.WHITE.getRGB(), image.getRGB(110, 110));
    }

    private boolean feedShows(ImmersiveUIConfig config, ChatMessageType type, Color colour)
    {
        ChatFeed feed = new ChatFeed(config);
        ChatMessage message = new ChatMessage();
        message.setType(type);
        message.setName("Zezima");
        message.setMessage("Zezima wishes to trade with you.");
        feed.add(message, 0);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        feed.render(g, 0, 800, 600, true, null);
        for (int y = 0; y < 600; y++)
            for (int x = 0; x < 800; x++)
                if (image.getRGB(x, y) == colour.getRGB()) return true;
        return false;
    }

    @Test
    public void everyChatSourceHasItsOwnColourAndSwitch()
    {
        ImmersiveUIConfig on = new ImmersiveUIConfig() {};
        ImmersiveUIConfig off = new ImmersiveUIConfig()
        {
            public boolean requests() { return false; }
            public boolean privateChat() { return false; }
            public boolean game() { return false; }
            public boolean friends() { return false; }
        };
        Object[][] expected = {
            {ChatMessageType.TRADEREQ, on.requestColor()}, {ChatMessageType.CHALREQ_TRADE, on.requestColor()},
            {ChatMessageType.CLAN_GIM_GROUP_WITH, on.requestColor()},
            {ChatMessageType.LOGINLOGOUTNOTIFICATION, on.notificationColor()}, {ChatMessageType.PRIVATECHAT, on.privateColor()},
            {ChatMessageType.CONSOLE, on.gameColor()}, {ChatMessageType.GAMEMESSAGE, on.gameColor()},
            {ChatMessageType.CLAN_CHAT, on.clanColor()}, {ChatMessageType.FRIENDSCHATNOTIFICATION, on.friendsColor()},
            {ChatMessageType.CLAN_GUEST_CHAT, on.guestColor()}, {ChatMessageType.CLAN_GIM_CHAT, on.groupColor()},
            {ChatMessageType.BROADCAST, on.broadcastColor()}, {ChatMessageType.ITEM_EXAMINE, on.examineColor()}
        };
        for (Object[] row : expected)
        {
            assertTrue(row[0].toString(), feedShows(on, (ChatMessageType) row[0], (Color) row[1]));
            assertFalse(row[0].toString(), feedShows(off, (ChatMessageType) row[0], (Color) row[1]));
        }
        assertTrue(feedShows(off, ChatMessageType.PUBLICCHAT, off.feedColor()));
        assertFalse(feedShows(on, ChatMessageType.DIALOG, on.gameColor()));
    }

    @Test
    public void requestsNameThePlayerOnce()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public Color backColor() { return Color.RED; }
        };
        int[] widths = new int[2];
        for (int i = 0; i < 2; i++)
        {
            ChatFeed feed = new ChatFeed(config);
            ChatMessage message = new ChatMessage();
            message.setType(ChatMessageType.TRADEREQ);
            message.setName(i == 0 ? "Zezima" : "");
            message.setMessage("Zezima wishes to trade with you.");
            feed.add(message, 0);
            g.setBackground(new Color(0, true));
            g.clearRect(0, 0, 800, 600);
            feed.render(g, 0, 800, 600, true, null);
            for (int x = 0; x < 800; x++) if (image.getRGB(x, 600 - config.feedY() - 4) != 0) widths[i]++;
        }
        assertTrue(widths[0] > 0);
        assertEquals(widths[1], widths[0]);
    }

    private java.util.Set<Integer> feedColours(ImmersiveUIConfig config, ChatMessageType type, String name, String body)
    {
        ChatFeed feed = new ChatFeed(config, text -> text.replace("@red@", "<col=ff0000>"));
        ChatMessage message = new ChatMessage();
        message.setType(type);
        message.setName(name);
        message.setMessage(body);
        feed.add(message, 0);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        feed.render(g, 0, 800, 600, true, null);
        java.util.Set<Integer> colours = new java.util.HashSet<>();
        for (int y = 0; y < 600; y++) for (int x = 0; x < 800; x++) colours.add(image.getRGB(x, y));
        return colours;
    }

    @Test
    public void feedKeepsInGameColoursAndColoursNames()
    {
        ImmersiveUIConfig keep = new ImmersiveUIConfig()
        {
            public Color nameColor() { return Color.CYAN; }
            public int feedWidth() { return 60; }
            public int lines() { return 20; }
        };
        ImmersiveUIConfig flat = new ImmersiveUIConfig()
        {
            public boolean gameColours() { return false; }
        };
        int red = 0xffff0000, blue = 0xff0000ff, game = keep.gameColor().getRGB();
        // The repeated words and narrow width put the same text on several lines.
        java.util.Set<Integer> seen = feedColours(keep, ChatMessageType.GAMEMESSAGE, "",
            "drop drop <col=ff0000>drop</col> drop <col=ff>drop drop</col>");
        assertTrue(seen.contains(red) && seen.contains(blue) && seen.contains(game));
        seen = feedColours(flat, ChatMessageType.GAMEMESSAGE, "", "drop <col=ff0000>drop</col>");
        assertTrue(seen.contains(game) && !seen.contains(red));
        assertTrue(feedColours(keep, ChatMessageType.GAMEMESSAGE, "", "@red@drop").contains(red));
        // Players can type the same characters.
        assertFalse(feedColours(keep, ChatMessageType.PUBLICCHAT, "", "@red@drop").contains(red));
        seen = feedColours(keep, ChatMessageType.CLAN_CHAT, "Zezima", "hello <lt>3");
        assertTrue(seen.contains(Color.CYAN.getRGB()) && seen.contains(keep.clanColor().getRGB()));
    }

    @Test
    public void draftFollowsItsChannel()
    {
        ChatMessageType open = ChatMessageType.PUBLICCHAT, friends = ChatMessageType.FRIENDSCHAT,
            clan = ChatMessageType.CLAN_CHAT, guest = ChatMessageType.CLAN_GUEST_CHAT, group = ChatMessageType.CLAN_GIM_CHAT;
        Object[][] cases = {
            // Draft, in friends chat, group ironman, open tab, chat mode, expected channel
            {"hi", false, false, 0, 0, open}, {"", true, true, 0, 0, open},
            {"/hi", true, false, 0, 0, friends}, {"/hi", false, false, 0, 0, open},
            {"/corn", true, false, 0, 0, friends}, {"//hi", false, false, 4, 1, clan},
            {"///hi", false, true, 0, 0, guest}, {"////hi", false, true, 0, 0, group}, {"////hi", false, false, 0, 0, guest},
            {"/@p hi", true, false, 5, 2, open}, {"/c hi", false, false, 0, 0, clan}, {"/gc hi", false, true, 0, 0, guest},
            {"/g hi", false, true, 0, 0, group}, {"/g hi", true, false, 0, 0, friends}, {"/@g hi", false, false, 0, 0, clan},
            {"hi", true, false, 4, 0, friends}, {"hi", false, false, 5, 0, clan}, {"hi", false, true, 6, 0, group},
            {"hi", false, false, 6, 0, open}, {"hi", true, false, 0, 1, friends}, {"hi", false, false, 0, 2, clan},
            {"hi", false, false, 0, 3, guest}, {"hi", false, true, 0, 4, group}
        };
        for (Object[] row : cases)
            assertEquals(java.util.Arrays.toString(row), row[5],
                TypingChannel.resolve((String) row[0], (boolean) row[1], (boolean) row[2], (int) row[3], (int) row[4]));
        ImmersiveUIConfig config = new ImmersiveUIConfig() {};
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        new ChatFeed(config).render(g, 0, 800, 600, true, "//hello", clan);
        boolean found = false;
        for (int y = 0; y < 600; y++) for (int x = 0; x < 800; x++) found |= image.getRGB(x, y) == config.clanColor().getRGB();
        assertTrue(found);
    }
}
