package com.immersiveui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.FontTypeFace;
import net.runelite.api.GameState;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InterfaceID.Chatbox;
import net.runelite.api.gameval.InterfaceID.Orbs;
import net.runelite.api.gameval.InterfaceID.ToplevelOsrsStretch;
import net.runelite.api.gameval.InterfaceID.ToplevelPreEoc;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetTextAlignment;
import net.runelite.api.widgets.WidgetType;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.util.Text;

final class HudOverlay extends Overlay
{
    private static final BasicStroke RIM = new BasicStroke(2f);
    // Ease into the idle tint. Clear it quickly so input never feels delayed.
    static final long DIM_NANOS = 2_000_000_000L, WAKE_NANOS = 250_000_000L;
    private static final int[] MODERN_INDICATORS = {
        ToplevelPreEoc.PM_CONTAINER, ToplevelPreEoc.XP_DROPS, ToplevelPreEoc.MULTIWAY_ICON,
        ToplevelPreEoc.GRAVESTONE, ToplevelPreEoc.HPBAR_HUD, ToplevelPreEoc.STAT_BOOSTS_HUD,
        ToplevelPreEoc.BUFF_BAR, ToplevelPreEoc.PVP_ICONS
    };
    private static final int[] CLASSIC_INDICATORS = {
        ToplevelOsrsStretch.PM_CONTAINER, ToplevelOsrsStretch.XP_DROPS, ToplevelOsrsStretch.MULTIWAY_ICON,
        ToplevelOsrsStretch.GRAVESTONE, ToplevelOsrsStretch.HPBAR_HUD, ToplevelOsrsStretch.STAT_BOOSTS_HUD,
        ToplevelOsrsStretch.BUFF_BAR, ToplevelOsrsStretch.PVP_ICONS
    };
    private final Client client;
    private final ImmersiveUIConfig config;
    private final GameHud hud;
    private final ChatFeed feed;
    private final PanelBars bars;
    private final ImmersiveUIPlugin plugin;
    private final List<Rectangle> regions = new ArrayList<>();
    private final List<Rectangle> circles = new ArrayList<>();
    private final List<Rectangle> exclusions = new ArrayList<>();
    private List<Rectangle> lastRegions = List.of(), lastCircles = List.of(), lastExclusions = List.of();
    private final List<Rectangle> artwork = new ArrayList<>();
    private Area mask = new Area();
    private Area sceneMask;
    private int sceneWidth, sceneHeight;
    LongSupplier clock = System::nanoTime;
    private double idleBlend;
    private long lastFrame;
    private boolean started;

    HudOverlay(ImmersiveUIPlugin plugin, Client client, ImmersiveUIConfig config, GameHud hud, ChatFeed feed)
    {
        super(plugin);
        this.plugin = plugin;
        this.client = client;
        this.config = config;
        this.hud = hud;
        this.feed = feed;
        bars = new PanelBars(client, config);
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
            if (!hud.hidden) hud.orbs.minimal.draw(g, config.orbValues());
            long now = clock.getAsLong();
            fadeIdle(now);
            boolean dimPanel = config.dimSidePanel();
            if (!dimPanel) dim(g, cw, ch, false);
            if (config.barsEnabled() && hud.combat.visible(config.hideAfterCombatDelay()))
            {
                Widget side = barPanel();
                if (!hud.changes.hidden(side))
                {
                    g.setFont(FontManager.getRunescapeSmallFont());
                    bars.draw(g, side, cw, ch, hud.glow.position(client));
                }
            }
            if (dimPanel) dim(g, cw, ch, true);
            if (hud.hidden) return null;
            g.setFont(FontManager.getRunescapeFont());
            String draft = hud.typingLine();
            feed.render(g, now, cw, ch,
                config.fadeChat() && (!config.onlyHidden() || hud.chatHidden) && !GameHud.promptOpen(client),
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

    private void fadeIdle(long now)
    {
        boolean idle = hud.idle();
        long elapsed = Math.max(0, now - lastFrame);
        lastFrame = now;
        if (!started) idleBlend = idle ? 1 : 0;
        else if (idle) idleBlend = Math.min(1, idleBlend + elapsed / (double) DIM_NANOS);
        else idleBlend = Math.max(0, idleBlend - elapsed / (double) WAKE_NANOS);
        started = true;
    }

    private static Color tint(double percent)
    {
        return new Color(0, 0, 0, Math.max(0, Math.min(255, (int) (255 * percent / 100))));
    }

    private void dim(Graphics2D g, int cw, int ch, boolean dimPanel)
    {
        if (config.dim() == ImmersiveUIConfig.Dim.OFF) return;
        int active = config.shade();
        double percent = active + (Math.max(config.idleShade(), active) - active) * idleBlend;
        boolean canvas = config.dim() == ImmersiveUIConfig.Dim.FULL_CANVAS;
        boolean full = canvas && !hud.hidden;
        // Hiding the HUD keeps the scene clear during play. Protect it once idle.
        double scene = canvas && hud.hidden ? config.idleShade() * idleBlend : 0;
        if (percent <= 0 && scene <= 0) return;
        g.setColor(tint(percent));
        if (full && dimPanel)
        {
            g.fillRect(0, 0, cw, ch);
            return;
        }
        // Union overlapping regions once per geometry change, avoiding both
        // double dimming and repeated shape operations on high-FPS clients.
        regions.clear();
        circles.clear();
        exclusions.clear();
        if (hud.modern)
        {
            if (client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL) != -1)
            {
                panelRegion(ToplevelPreEoc.SIDE_BACKGROUND, dimPanel);
            }
            panelRegion(ToplevelPreEoc.SIDE_MOVABLE_LAYER, dimPanel);
            Widget social = client.getWidget(ToplevelPreEoc.SIDE_STATIC);
            Widget combat = client.getWidget(ToplevelPreEoc.SIDE_MOVABLE_LAYER);
            panelRegion(social != null && combat != null && hud.changes.hidden(combat)
                ? ToplevelPreEoc.SIDE_STATIC : ToplevelPreEoc.SIDE_STATIC_LAYER, dimPanel);
        }
        else
        {
            Rectangle panel = hud.menuTabs.vertical.classicPanel();
            if (panel == null) panelRegion(ToplevelOsrsStretch.SIDE_MENU, dimPanel);
            else
            {
                if (dimPanel) region(panel, false);
                else exclusions.add(panel);
                panelRegion(ToplevelOsrsStretch.SIDE_TOP, dimPanel);
                panelRegion(ToplevelOsrsStretch.SIDE_BOTTOM, dimPanel);
            }
        }
        if (full) regions.add(new Rectangle(0, 0, cw, ch));
        else if (!hud.hidden) collectHudRegions();
        if (!regions.equals(lastRegions) || !circles.equals(lastCircles) || !exclusions.equals(lastExclusions))
        {
            lastRegions = List.copyOf(regions);
            lastCircles = List.copyOf(circles);
            lastExclusions = List.copyOf(exclusions);
            mask = new Area();
            for (Rectangle b : regions) mask.add(new Area(b));
            for (Rectangle b : circles) mask.add(new Area(new Ellipse2D.Double(b.x, b.y, b.width, b.height)));
            for (Rectangle b : exclusions) mask.subtract(new Area(b));
            sceneMask = null;
        }
        g.fill(mask);
        if (scene <= 0) return;
        if (sceneMask == null || sceneWidth != cw || sceneHeight != ch)
        {
            sceneWidth = cw;
            sceneHeight = ch;
            sceneMask = new Area(new Rectangle(0, 0, cw, ch));
            sceneMask.subtract(mask);
            for (Rectangle b : exclusions) sceneMask.subtract(new Area(b));
        }
        g.setColor(tint(scene));
        g.fill(sceneMask);
    }

    private void panelRegion(int id, boolean dimPanel)
    {
        Widget widget = client.getWidget(id);
        if (hud.changes.hidden(widget)) return;
        if (id == ToplevelPreEoc.SIDE_BACKGROUND) widget = PanelBars.panelFrame(widget);
        if (dimPanel) region(widget, false);
        else exclusions.add(new Rectangle(widget.getBounds()));
    }

    private void collectHudRegions()
    {
        if (hud.modern) region(ToplevelPreEoc.STONE10);
        if (!hud.chatHidden) region(Chatbox.CHATAREA);
        region(Chatbox.CONTROLS);
        region(hud.modern ? ToplevelPreEoc.MINIMAP : ToplevelOsrsStretch.MINIMAP, true);
        region(hud.modern ? ToplevelPreEoc.MAP_MINIMAP_GRAPHIC6 : ToplevelOsrsStretch.MAP_MINIMAP_GRAPHIC6, true);
        for (int id : OrbLayout.IDS.values()) region(id, hud.orbs.minimal.active(id));
        region(Orbs.XP_DROPS);
        region(Orbs.ORB_WORLDMAP);
        region(Orbs.ORB_STORE);
        region(Orbs.ORB_CONTENTRECOM);
        region(Orbs.WIKI);
        for (int id : hud.modern ? MODERN_INDICATORS : CLASSIC_INDICATORS) indicator(client.getWidget(id));
    }

    // These containers can span much more of the scene than they draw on.
    // Tint their artwork and text only, brightening each group as a whole.
    private void indicator(Widget container)
    {
        artwork.clear();
        collectArtwork(container, null, 0);
        if (artwork.isEmpty()) return;
        if (config.brighten())
        {
            Rectangle group = new Rectangle(artwork.get(0));
            for (Rectangle b : artwork) group.add(b);
            net.runelite.api.Point mouse = client.getMouseCanvasPosition();
            if (group.contains(mouse.getX(), mouse.getY())) return;
        }
        regions.addAll(artwork);
    }

    private void collectArtwork(Widget widget, Rectangle clip, int depth)
    {
        if (depth > 8 || hud.changes.hidden(widget)) return;
        Rectangle bounds = widget.getBounds();
        if (bounds == null) return;
        bounds = clip == null ? new Rectangle(bounds) : bounds.intersection(clip);
        if (bounds.isEmpty()) return;
        Rectangle drawn = drawnBounds(widget, bounds);
        if (drawn != null && !drawn.isEmpty()) artwork.add(drawn);
        collectArtwork(widget.getStaticChildren(), bounds, depth + 1);
        collectArtwork(widget.getDynamicChildren(), bounds, depth + 1);
        collectArtwork(widget.getNestedChildren(), bounds, depth + 1);
    }

    private void collectArtwork(Widget[] children, Rectangle clip, int depth)
    {
        if (children == null) return;
        for (Widget child : children) if (child != null) collectArtwork(child, clip, depth);
    }

    private static Rectangle drawnBounds(Widget widget, Rectangle bounds)
    {
        if (widget.getOpacity() >= 255) return null;
        switch (widget.getType())
        {
            case WidgetType.RECTANGLE:
            case WidgetType.MODEL:
                return bounds;
            case WidgetType.GRAPHIC:
                return widget.getSpriteId() >= 0 || widget.getItemId() > 0 ? bounds : null;
            case WidgetType.TEXT:
                return textBounds(widget, bounds);
            default:
                return null;
        }
    }

    private static Rectangle textBounds(Widget widget, Rectangle bounds)
    {
        String text = widget.getText();
        if (text == null || text.isEmpty()) return null;
        FontTypeFace font = widget.getFont();
        if (font == null || text.contains("<br>")) return bounds;
        int width = font.getTextWidth(Text.removeTags(text));
        if (width >= bounds.width) return bounds;
        int spare = bounds.width - width;
        int align = widget.getXTextAlignment();
        int left = align == WidgetTextAlignment.RIGHT ? spare : align == WidgetTextAlignment.CENTER ? spare / 2 : 0;
        return new Rectangle(bounds.x + left, bounds.y, width, bounds.height);
    }

    private void region(int id)
    {
        region(id, false);
    }

    private void region(int id, boolean round)
    {
        region(client.getWidget(id), round);
    }

    private void region(Widget w, boolean round)
    {
        if (hud.changes.hidden(w)) return;
        region(w.getBounds(), round);
    }

    private void region(Rectangle b, boolean round)
    {
        net.runelite.api.Point mouse = client.getMouseCanvasPosition();
        if (b.isEmpty() || config.brighten() && b.contains(mouse.getX(), mouse.getY())) return;
        (round ? circles : regions).add(b);
    }
}
