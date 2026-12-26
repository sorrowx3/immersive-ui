package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.BarEffect;
import com.immersiveui.ImmersiveUIConfig.Edge;
import com.immersiveui.ImmersiveUIConfig.Meter;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.InterfaceID.ToplevelOsrsStretch;
import net.runelite.api.gameval.InterfaceID.ToplevelPreEoc;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.widgets.Widget;

/** Draw against the current panel artwork, including when it moves or touches a canvas edge. */
final class PanelBars
{
    private static final Color TRACK = new Color(0, 0, 0, 205);
    // The pillar inside the native 26 by 261 side artwork, measured from the
    // inventory outwards. The caps above and below it stay uncovered.
    private static final int FILLER_WIDTH = 26, FILLER_HEIGHT = 261;
    private static final int PILLAR_INNER = 3, PILLAR_WIDTH = 20, CAP_TOP = 4, CAP_BOTTOM = 6;
    private final Client client;
    private final ImmersiveUIConfig config;
    private final MeterColours colours;
    private final Bar[] bars = {
        new Bar(Meter.HITPOINTS), new Bar(Meter.PRAYER), new Bar(Meter.RUN), new Bar(Meter.SPECIAL)
    };
    private int spriteId = -1;
    private SpritePixels sprite;
    private SpritePixels override;
    private Rectangle artwork;

    PanelBars(Client client, ImmersiveUIConfig config, MeterColours colours)
    {
        this.colours = colours;
        this.client = client;
        this.config = config;
    }

    void draw(Graphics2D g, Widget side, int cw, int ch, double tickPosition)
    {
        int thickness = Math.max(3, config.barWidth());
        bars[0].set(config.hpEdge(), colours.of(Meter.HITPOINTS));
        bars[1].set(config.prayerEdge(), colours.of(Meter.PRAYER));
        bars[2].set(config.runEdge(), colours.of(Meter.RUN));
        bars[3].set(config.specialEdge(), colours.of(Meter.SPECIAL));
        for (Bar bar : bars)
        {
            if (bar.edge == Edge.OFF) continue;
            bar.thickness = thickness;
            bar.pillar = false;
            sample(bar);
            if (config.hideFull() && bar.value >= bar.max) bar.edge = Edge.OFF;
        }
        boolean classic = side.getId() == ToplevelOsrsStretch.SIDE_CONTAINER;
        Rectangle frame = classic ? classicFrame(side, thickness) : modernFrame(side);
        frame = frame.intersection(new Rectangle(0, 0, cw, ch));
        if (frame.isEmpty()) return;
        if (classic)
        {
            // Keep labels and glow off the two tab rows, even on thin bars.
            Graphics2D clipped = (Graphics2D) g.create();
            try
            {
                clipped.clipRect(0, frame.y, cw, frame.height);
                drawTracks(clipped, frame, cw, ch, tickPosition);
            }
            finally
            {
                clipped.dispose();
            }
        }
        else drawTracks(g, frame, cw, ch, tickPosition);
    }

    private void drawTracks(Graphics2D g, Rectangle frame, int cw, int ch, double tickPosition)
    {
        // Full-height vertical tracks own the corners. Horizontal tracks
        // span the remaining distance without painting over them.
        for (Bar bar : bars)
        {
            if (!bar.vertical()) continue;
            Rectangle strip = takeEdge(frame, bar.edge, bar.thickness);
            if (bar.pillar)
            {
                int top = scale(CAP_TOP, strip.height, FILLER_HEIGHT);
                strip.y += top;
                strip.height -= top + scale(CAP_BOTTOM, strip.height, FILLER_HEIGHT);
            }
            drawBar(g, bar, strip, cw, ch, tickPosition);
        }
        for (Bar bar : bars)
        {
            if (bar.edge != Edge.OFF && !bar.vertical())
                drawBar(g, bar, takeEdge(frame, bar.edge, bar.thickness), cw, ch, tickPosition);
        }
    }

    static Widget panelFrame(Widget side)
    {
        // The native tiled background is inset one pixel on every side.
        // Its parent includes the outer frame, even after a drag or resize.
        if (side == null || !side.getSpriteTiling()) return side;
        Widget parent = side.getParent();
        return parent != null && parent.getId() == ToplevelPreEoc.SIDE_CONTAINER ? parent : side;
    }

    private Rectangle classicFrame(Widget side, int thickness)
    {
        Rectangle frame = new Rectangle(side.getBounds());
        if (frame.isEmpty()) return frame;
        int left = classicEdge(frame, Edge.LEFT, ToplevelOsrsStretch.SIDE_MENU_GRAPHIC1, thickness);
        int right = classicEdge(frame, Edge.RIGHT, ToplevelOsrsStretch.SIDE_MENU_GRAPHIC2, thickness);
        frame.x = left;
        frame.width = right - left;
        int inset = config.inset();
        // Outward adjustments must stay between the two tab rows.
        frame.grow(-inset, -Math.max(0, inset));
        Widget menu = side.getParent();
        return menu != null && menu.getId() == ToplevelOsrsStretch.SIDE_MENU
            ? frame.intersection(menu.getBounds()) : frame;
    }

    // Return the outer edge of the occupied pillar. If its artwork is unavailable,
    // keep the configured thickness and anchor the tracks to the inventory.
    private int classicEdge(Rectangle content, Edge edge, int widgetId, int thickness)
    {
        int count = 0;
        for (Bar bar : bars) if (bar.edge == edge) count++;
        boolean left = edge == Edge.LEFT;
        int boundary = left ? content.x : content.x + content.width;
        if (count == 0) return boundary;

        Widget filler = client.getWidget(widgetId);
        Rectangle bounds = filler == null || filler.isHidden() ? null : filler.getBounds();
        int pillar = bounds == null ? 0 : scale(PILLAR_WIDTH, bounds.width, FILLER_WIDTH);
        if (bounds == null || pillar < 3 * count || bounds.y > content.y
            || bounds.y + bounds.height < content.y + content.height
            || bounds.x > boundary || bounds.x + bounds.width < boundary)
            return boundary + (left ? -1 : 1) * thickness * count;

        // Split the pillar, distributing spare pixels across the visible bars.
        int remaining = pillar;
        for (Bar bar : bars)
        {
            if (bar.edge != edge) continue;
            bar.pillar = true;
            bar.thickness = remaining / count;
            remaining -= bar.thickness;
            count--;
        }
        int inner = scale(PILLAR_INNER, bounds.width, FILLER_WIDTH);
        return left ? bounds.x + bounds.width - inner - pillar : bounds.x + inner + pillar;
    }

    private static int scale(int value, int size, int nativeSize)
    {
        return Math.round(value * size / (float) nativeSize);
    }

    private Rectangle modernFrame(Widget side)
    {
        Rectangle frame = artworkBounds(side);
        frame.grow(-config.inset(), -config.inset());
        return frame;
    }

    private Rectangle artworkBounds(Widget side)
    {
        Rectangle bounds = new Rectangle(panelFrame(side).getBounds());
        int id = side.getSpriteId();
        if (id < 0 || side.getSpriteTiling()) return bounds;
        SpritePixels replacement = client.getWidgetSpriteOverrides().get(side.getId());
        if (replacement == null) replacement = client.getSpriteOverrides().get(id);
        if (spriteId != id || override != replacement)
        {
            spriteId = id;
            override = replacement;
            sprite = replacement;
            if (sprite == null && client.getIndexSprites() != null)
            {
                SpritePixels[] sprites = client.getSprites(client.getIndexSprites(), id, 0);
                if (sprites != null && sprites.length > 0) sprite = sprites[0];
            }
            artwork = visiblePixels(sprite);
        }
        if (artwork == null) return bounds;
        // Sprites can contain transparent padding outside the drawn panel.
        double sx = bounds.width / (double) sprite.getMaxWidth();
        double sy = bounds.height / (double) sprite.getMaxHeight();
        int left = (int) Math.round(artwork.x * sx);
        int top = (int) Math.round(artwork.y * sy);
        int right = (int) Math.round((artwork.x + artwork.width) * sx);
        int bottom = (int) Math.round((artwork.y + artwork.height) * sy);
        return bounds.intersection(new Rectangle(bounds.x + left, bounds.y + top, right - left, bottom - top));
    }

    // Some resource packs store padding in the pixel data instead of
    // the sprite offsets. Measure once when the artwork changes.
    private static Rectangle visiblePixels(SpritePixels sprite)
    {
        if (sprite == null || sprite.getMaxWidth() <= 0 || sprite.getMaxHeight() <= 0) return null;
        int w = sprite.getWidth(), h = sprite.getHeight();
        if (w <= 0 || h <= 0) return null;
        int[] pixels = sprite.getPixels();
        if (pixels == null || pixels.length < w * h)
            return new Rectangle(sprite.getOffsetX(), sprite.getOffsetY(), w, h);
        int left = w, right = -1, top = h, bottom = -1;
        for (int y = 0; y < h; y++)
        {
            for (int x = 0; x < w; x++)
            {
                if (pixels[y * w + x] == 0) continue;
                left = Math.min(left, x);
                right = Math.max(right, x);
                top = Math.min(top, y);
                bottom = y;
            }
        }
        if (right < left) return null;
        return new Rectangle(left + sprite.getOffsetX(), top + sprite.getOffsetY(), right - left + 1, bottom - top + 1);
    }

    private static Rectangle takeEdge(Rectangle frame, Edge edge, int size)
    {
        Rectangle strip = new Rectangle(frame);
        if (edge == Edge.LEFT || edge == Edge.RIGHT)
        {
            strip.width = Math.min(size, frame.width);
            if (edge == Edge.RIGHT) strip.x += frame.width - strip.width;
            else frame.x += strip.width;
            frame.width -= strip.width;
        }
        else
        {
            strip.height = Math.min(size, frame.height);
            if (edge == Edge.BOTTOM) strip.y += frame.height - strip.height;
            else frame.y += strip.height;
            frame.height -= strip.height;
        }
        return strip;
    }

    private void sample(Bar bar)
    {
        bar.max = 100;
        switch (bar.meter)
        {
            case SPECIAL:
                bar.value = client.getVarpValue(VarPlayerID.SA_ENERGY) / 10.0;
                break;
            case RUN:
                bar.value = client.getEnergy() / 100.0;
                break;
            default:
                Skill skill = bar.meter == Meter.HITPOINTS ? Skill.HITPOINTS : Skill.PRAYER;
                bar.value = client.getBoostedSkillLevel(skill);
                bar.max = Math.max(1, client.getRealSkillLevel(skill));
        }
    }

    private void drawBar(Graphics2D g, Bar bar, Rectangle r, int cw, int ch, double tickPosition)
    {
        if (r.width < 3 || r.height < 3) return;
        g.setColor(TRACK);
        g.fillRect(r.x, r.y, r.width, r.height);
        Color color = bar.color;
        boolean active = BarGlow.active(config, bar.meter, bar.value, bar.max);
        if (active && config.panelEffect() == BarEffect.GLOW)
            color = BarGlow.draw(g, config, color, tickPosition, r.x, r.y, r.width, r.height);
        g.setColor(color);
        double fraction = Math.max(0, Math.min(1, bar.value / bar.max));
        if (bar.vertical())
        {
            int fill = (int) Math.round((r.height - 2) * fraction);
            g.fillRect(r.x + 1, r.y + r.height - fill - 1, r.width - 2, fill);
        }
        else
        {
            int fill = (int) Math.round((r.width - 2) * fraction);
            g.fillRect(r.x + 1, r.y + 1, fill, r.height - 2);
        }
        if (active && config.panelEffect() == BarEffect.BREATHING)
        {
            g.setColor(BarGlow.breath(config, bar.color, tickPosition));
            g.fillRect(r.x + 1, r.y + 1, r.width - 2, r.height - 2);
        }
        if (!config.values()) return;
        String text = Integer.toString((int) bar.value);
        FontMetrics font = g.getFontMetrics();
        int width = font.stringWidth(text);
        int height = font.getAscent() + font.getDescent();
        int x = HudMath.fit(r.x + (r.width - width) / 2, width + 1, cw);
        int y = HudMath.fit(r.y + (bar.vertical() ? 1 : (r.height - height) / 2), height + 1, ch) + font.getAscent();
        g.setColor(Color.BLACK);
        g.drawString(text, x + 1, y + 1);
        g.setColor(Color.WHITE);
        g.drawString(text, x, y);
    }

    private static final class Bar
    {
        final Meter meter;
        Edge edge;
        int thickness;
        boolean pillar;
        Color color;
        double value;
        int max;

        Bar(Meter meter) { this.meter = meter; }

        void set(Edge edge, Color color)
        {
            this.edge = edge;
            this.color = color;
        }

        boolean vertical() { return edge == Edge.LEFT || edge == Edge.RIGHT; }
    }
}
