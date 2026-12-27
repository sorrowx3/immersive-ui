package com.immersiveui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;
import net.runelite.api.ChatMessageType;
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
        };
        GameHud hud = new GameHud(client, config);
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config), colours(config));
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
        feed.render(g, 24_000_000_000L, 800, 600, true, null);
        assertTrue(image.getRGB(15, 555) != 0);
        g.clearRect(0, 0, 800, 600);
        feed.render(g, 25_000_000_000L, 800, 600, true, null);
        assertEquals(0, image.getRGB(15, 555));
    }

    @Test
    public void messagesFadeInWhileTheChatBoxIsHidden()
    {
        boolean[] fading = {true};
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean fadeChat() { return fading[0]; }
        };
        GameHud hud = new GameHud(client, config);
        hud.chatHidden = true;
        ChatFeed feed = new ChatFeed(config);
        ChatMessage message = new ChatMessage();
        message.setMessage("Hello");
        message.setType(ChatMessageType.GAMEMESSAGE);
        feed.add(message, System.nanoTime());
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, feed, colours(config));
        overlay.render(g);
        assertTrue(image.getRGB(15, 555) != 0);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        fading[0] = false;
        overlay.render(g);
        assertEquals(0, image.getRGB(15, 555));
    }

    @Test
    public void draftIsDrawnWithFadingMessagesOff()
    {
        boolean[] typing = {true};
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean fadeChat() { return false; }
            public boolean showTypingInput() { return typing[0]; }
        };
        GameHud hud = new GameHud(client, config);
        hud.chatHidden = true;
        when(client.getVarcStrValue(net.runelite.api.gameval.VarClientID.CHATINPUT)).thenReturn("draft");
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config), colours(config));
        overlay.render(g);
        assertTrue(image.getRGB(15, 555) != 0);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        typing[0] = false;
        overlay.render(g);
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
    public void barsHideWithThePanelAndShowNextToFadingMessages()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean barsEnabled() { return true; }
            public boolean onlyHidden() { return false; }
        };
        Widget side = mock(Widget.class);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(side);
        when(side.getBounds()).thenReturn(new Rectangle(500, 200, 200, 300));
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(90);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(70);
        GameHud hud = new GameHud(client, config);
        hud.modern = true;
        ChatFeed feed = new ChatFeed(config);
        ChatMessage message = new ChatMessage();
        message.setType(ChatMessageType.GAMEMESSAGE);
        message.setMessage("An example");
        feed.add(message, System.nanoTime());
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, feed, colours(config));
        overlay.render(g);
        assertTrue(new Color(image.getRGB(504, 400)).getRed() > 100);
        assertEquals(0, image.getRGB(540, 400));
        assertEquals(0, image.getRGB(25, 25));
        assertNotEquals(0, image.getRGB(15, 555));
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        overlay.render(g);
        assertEquals(0, image.getRGB(504, 400));
    }

    @Test
    public void swappedBarsBreatheByMeterOnlyWhenVisible()
    {
        ImmersiveUIConfig.BarEffect[] effect = {ImmersiveUIConfig.BarEffect.OFF};
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean barsEnabled() { return true; }
            public BarEffect panelEffect() { return effect[0]; }
            public Edge prayerEdge() { return Edge.LEFT; }
            public Edge hpEdge() { return Edge.RIGHT; }
            public TriggerMode prayerGlowMode() { return TriggerMode.OFF; }
        };
        Widget panel = mock(Widget.class);
        when(panel.getBounds()).thenReturn(new Rectangle(500, 200, 200, 300));
        when(client.getWidget(InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND)).thenReturn(panel);
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(80);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(0);
        GameHud hud = new GameHud(client, config);
        hud.modern = true;
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config), colours(config));
        overlay.render(g);
        int track = image.getRGB(504, 350);
        assertEquals(track, image.getRGB(695, 350));
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        effect[0] = ImmersiveUIConfig.BarEffect.BREATHING;
        overlay.render(g);
        assertEquals(track, image.getRGB(504, 350));
        assertNotEquals(track, image.getRGB(695, 350));
        // Nothing is drawn around the bar.
        assertEquals(0, image.getRGB(700, 350));
        g.clearRect(0, 0, 800, 600);
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        overlay.render(g);
        assertEquals(0, image.getRGB(695, 350));
    }

    @Test
    public void hpAndPrayerFollowOppositePanelEdgesAndHideWithPanel()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean barsEnabled() { return true; }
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
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config), colours(config));
        overlay.render(g);
        assertEquals(0, image.getRGB(504, 285) & 0xffffff);
        assertEquals(colours(config).of(ImmersiveUIConfig.Meter.HITPOINTS).getRGB(), image.getRGB(504, 500));
        assertEquals(colours(config).of(ImmersiveUIConfig.Meter.PRAYER).getRGB(), image.getRGB(695, 285));
        assertEquals(0, image.getRGB(600, 500));
        when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        overlay.render(g);
        assertEquals(0, image.getRGB(504, 500));
    }


    @Test
    public void bothBarsStayThroughCombatAndAtLeastTenSecondsAfter()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean barsEnabled() { return true; }
            public BarVisibility barsVisibility() { return BarVisibility.IN_COMBAT; }
            public int combatSeconds() { return 0; }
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
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config), colours(config));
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
        // A saved delay below the minimum counts as ten seconds, which is 17 ticks.
        when(client.getTickCount()).thenReturn(51);
        hud.combat.sample(client);
        overlay.render(g);
        assertNotEquals(0, image.getRGB(504, 300));
        g.clearRect(0, 0, 800, 600);
        when(client.getTickCount()).thenReturn(52);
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
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config), colours(config));
        for (Rectangle panel : List.of(new Rectangle(559, 265, 241, 335), new Rectangle(15, 20, 281, 365)))
        {
            Rectangle inner = new Rectangle(panel.x + 25, panel.y + 37, panel.width - 51, panel.height - 74);
            when(menu.getBounds()).thenReturn(panel);
            when(content.getBounds()).thenReturn(inner);
            g.setBackground(new Color(0, true));
            g.clearRect(0, 0, 800, 600);
            overlay.render(g);
            int x = inner.x, y = inner.y, end = x + inner.width, bottom = y + inner.height;
            assertEquals(colours(config).of(ImmersiveUIConfig.Meter.HITPOINTS).getRGB(), image.getRGB(x - 4, y + 120));
            assertEquals(colours(config).of(ImmersiveUIConfig.Meter.PRAYER).getRGB(), image.getRGB(end + 4, y + 120));
            assertEquals(colours(config).of(ImmersiveUIConfig.Meter.RUN).getRGB(), image.getRGB(x + 12, y + 4));
            assertEquals(colours(config).of(ImmersiveUIConfig.Meter.SPECIAL).getRGB(), image.getRGB(x + 12, bottom - 4));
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
    public void numbersSitInTheMiddleOfEverySidePanelBar()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public Edge runEdge() { return Edge.TOP; }
            public boolean values() { return true; }
            public BarEffect panelEffect() { return BarEffect.OFF; }
        };
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(99);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(88);
        when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(99);
        when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(88);
        when(client.getEnergy()).thenReturn(8800);
        Widget side = mock(Widget.class);
        when(side.getBounds()).thenReturn(new Rectangle(500, 200, 204, 275));
        when(side.getSpriteId()).thenReturn(-1);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        new PanelBars(client, config, colours(config)).draw(g, side, 800, 600, 0);
        // Hitpoints, prayer and run energy, each with the centre of its bar.
        int[][] centres = {{504, 337}, {700, 337}, {602, 204}};
        for (int[] centre : centres)
        {
            Rectangle text = null;
            for (int y = centre[1] - 60; y < centre[1] + 60; y++)
            {
                for (int x = centre[0] - 20; x < centre[0] + 20; x++)
                {
                    if (y < 0 || image.getRGB(x, y) != Color.WHITE.getRGB()) continue;
                    if (text == null) text = new Rectangle(x, y, 1, 1);
                    else text.add(new Rectangle(x, y, 1, 1));
                }
            }
            assertNotNull(text);
            assertEquals(centre[0], text.getCenterX(), 2);
            assertEquals(centre[1], text.getCenterY(), 3);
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
            public BarEffect panelEffect() { return BarEffect.OFF; }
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
        PanelBars bars = new PanelBars(client, config, colours(config));
        g.setBackground(new Color(0, true));
        for (int width : new int[]{26, 21})
        {
            int start = 128 - width;
            int inner = width == 26 ? 125 : 126, outer = width == 26 ? 105 : 110;
            when(left.getBounds()).thenReturn(new Rectangle(start, 137, width, 261));
            g.clearRect(0, 0, 800, 600);
            bars.draw(g, content, 800, 600, 0);
            for (int x = 95; x < 345; x++)
            {
                // Only the pillars inside the 26 pixel side artwork, never its caps.
                boolean side = (x >= outer && x < inner) || (x >= 315 && x < 335);
                assertEquals(side, image.getRGB(x, 250) != 0);
                assertEquals(side, image.getRGB(x, 141) != 0);
                assertEquals(0, image.getRGB(x, 140));
                assertEquals(x >= inner && x < 315, image.getRGB(x, 397) != 0);
                assertEquals(0, image.getRGB(x, 136));
                assertEquals(0, image.getRGB(x, 398));
            }
            assertEquals(colours(config).of(ImmersiveUIConfig.Meter.HITPOINTS).getRGB(), image.getRGB((outer + inner) / 2 - 2, 250));
            assertEquals(colours(config).of(ImmersiveUIConfig.Meter.RUN).getRGB(), image.getRGB((outer + inner) / 2 + 2, 250));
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
    public void classicBarsRespectPanelVisibilityAndLayoutSwitches()
    {
        ImmersiveUIConfig config = new ImmersiveUIConfig()
        {
            public boolean barsEnabled() { return true; }
            public boolean hideFull() { return true; }
        };
        Widget classic = mock(Widget.class);
        when(classic.getId()).thenReturn(ToplevelOsrsStretch.SIDE_CONTAINER);
        when(classic.getBounds()).thenReturn(new Rectangle(100, 100, 190, 261));
        when(client.getWidget(ToplevelOsrsStretch.SIDE_CONTAINER)).thenReturn(classic);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(90);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(40);
        GameHud hud = new GameHud(client, config);
        HudOverlay overlay = new HudOverlay(new ImmersiveUIPlugin(), client, config, hud, new ChatFeed(config), colours(config));
        overlay.render(g);
        assertNotEquals(0, image.getRGB(96, 330));
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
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
            public BarEffect panelEffect() { return BarEffect.OFF; }
            public Edge specialEdge() { return Edge.BOTTOM; }
        };
        Widget side = mock(Widget.class), parent = mock(Widget.class);
        when(parent.getId()).thenReturn(InterfaceID.ToplevelPreEoc.SIDE_CONTAINER);
        when(side.getParent()).thenReturn(parent);
        when(side.getSpriteTiling()).thenReturn(true);
        when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(99);
        when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(99);
        PanelBars bars = new PanelBars(client, config, colours(config));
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
            public BarEffect panelEffect() { return BarEffect.OFF; }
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
        PanelBars bars = new PanelBars(client, config, colours(config));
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
        assertEquals(colours(config).of(ImmersiveUIConfig.Meter.HITPOINTS).getRGB(), image.getRGB(600, 380));
        assertEquals(colours(config).of(ImmersiveUIConfig.Meter.PRAYER).getRGB(), image.getRGB(795, 380));
        assertEquals(colours(config).of(ImmersiveUIConfig.Meter.RUN).getRGB(), image.getRGB(697, 330));
        assertEquals(0, image.getRGB(698, 330) & 0xffffff);
        assertEquals(colours(config).of(ImmersiveUIConfig.Meter.SPECIAL).getRGB(), image.getRGB(742, 594));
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
        PanelBars bars = new PanelBars(client, config, colours(config));
        bars.draw(g, side, 800, 600, 0);
        assertEquals(colours(config).of(ImmersiveUIConfig.Meter.RUN).getRGB(), image.getRGB(796, 550));
        assertEquals(colours(config).of(ImmersiveUIConfig.Meter.SPECIAL).getRGB(), image.getRGB(788, 550));
        assertEquals(0, image.getRGB(783, 550));
        when(client.getEnergy()).thenReturn(10000);
        g.setBackground(new Color(0, true));
        g.clearRect(0, 0, 800, 600);
        bars.draw(g, side, 800, 600, 0);
        assertEquals(colours(config).of(ImmersiveUIConfig.Meter.SPECIAL).getRGB(), image.getRGB(796, 550));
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

    private MeterColours colours(ImmersiveUIConfig config)
    {
        return new MeterColours(client, config, new StatusEffects(), new GameSprites(client));
    }
}
