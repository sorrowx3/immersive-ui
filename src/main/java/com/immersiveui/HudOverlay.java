package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.BarVisibility;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InterfaceID.ToplevelOsrsStretch;
import net.runelite.api.gameval.InterfaceID.ToplevelPreEoc;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

final class HudOverlay extends Overlay
{
    private static final BasicStroke RIM = new BasicStroke(2f);
    private final Client client;
    private final ImmersiveUIConfig config;
    private final GameHud hud;
    private final ChatFeed feed;
    private final MeterColours colours;
    private final PanelBars bars;
    private final ImmersiveUIPlugin plugin;

    HudOverlay(ImmersiveUIPlugin plugin, Client client, ImmersiveUIConfig config, GameHud hud, ChatFeed feed, MeterColours colours)
    {
        super(plugin);
        this.plugin = plugin;
        this.client = client;
        this.config = config;
        this.hud = hud;
        this.feed = feed;
        this.colours = colours;
        bars = new PanelBars(client, config, colours);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
        setPosition(OverlayPosition.DYNAMIC);
        setPriority(PRIORITY_HIGH);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (client.getGameState() != GameState.LOGGED_IN || plugin.paused
            || MapWidgets.current(client) == null) return null;
        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            int cw = client.getCanvasWidth(), ch = client.getCanvasHeight();
            if (!hud.hidden && config.frame() == ImmersiveUIConfig.FrameStyle.MINIMAL) drawMapRims(g);
            if (!hud.hidden) hud.orbs.cells.draw(g, colours);
            if (config.barsEnabled() && (config.barsVisibility() == BarVisibility.ALWAYS || hud.fighting()))
            {
                Widget side = barPanel();
                if (!hud.changes.hidden(side))
                {
                    g.setFont(FontManager.getRunescapeSmallFont());
                    bars.draw(g, side, cw, ch, hud.glow.position(client));
                }
            }
            if (hud.hidden) return null;
            g.setFont(FontManager.getRunescapeFont());
            String draft = hud.typingLine();
            feed.render(g, System.nanoTime(), cw, ch,
                (draft != null || config.fadeChat() && (!config.onlyHidden() || hud.chatHidden)) && !GameHud.promptOpen(client),
                draft, draft == null ? ChatMessageType.PUBLICCHAT : TypingChannel.resolve(client, draft));
        }
        finally
        {
            g.dispose();
        }
        return null;
    }

    private void drawMapRims(Graphics2D graphics)
    {
        MapWidgets widgets = MapWidgets.current(client);
        if (widgets == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(RIM);
            g.setColor(Color.BLACK);
            drawRim(g, client.getWidget(widgets.minimap));
            drawRim(g, client.getWidget(widgets.compass));
        }
        finally
        {
            g.dispose();
        }
    }

    private void drawRim(Graphics2D g, Widget widget)
    {
        if (hud.changes.hidden(widget)) return;
        // Use the live image bounds, never the larger frame or click target.
        Rectangle b = widget.getBounds();
        if (b != null && !b.isEmpty()) g.draw(new Ellipse2D.Double(b.x, b.y, b.width, b.height));
    }

    private Widget barPanel()
    {
        if (hud.modern)
        {
            return client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL) == -1
                ? null : client.getWidget(ToplevelPreEoc.SIDE_BACKGROUND);
        }
        // Classic's background extends under both tab rows. Its content
        // container spans the space between them and has no collapse flag.
        return client.getTopLevelInterfaceId() == InterfaceID.TOPLEVEL_OSRS_STRETCH
            ? client.getWidget(ToplevelOsrsStretch.SIDE_CONTAINER) : null;
    }
}
