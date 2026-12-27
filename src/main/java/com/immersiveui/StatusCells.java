package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.OrbStyle;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import java.util.List;

/** Rectangular status cells: a stone strip framed like the inventory panel, or separate see-through cells. */
final class StatusCells
{
    static final int BORDER = 6;
    // The background that EDGE is made for. Others scale the edge to match.
    static final int BACKDROP = 102;
    static final Color EDGE = new Color(0, 0, 0, 140);
    private static final int COLUMN_WIDTH = 36;

    private static final Color[] FRAME = {
        new Color(0x000001), new Color(0x8c826f), new Color(0x60594a),
        new Color(0x544d3d), new Color(0x60594a), new Color(0x2e281a)
    };
    static final Color STONE = new Color(0x3e3529);
    private static final Color LIT = new Color(0x4c4233);
    private static final Color SEAM = new Color(0x282218);
    private static final Color TRACK = new Color(0x0c0a08);
    private static final Color GOLD = new Color(0xe1c079);

    private StatusCells() {}

    // Never larger than the native 57 by 34 pixel control. Four strip cells and
    // the frame match the width of the Modern inventory.
    static Dimension size(OrbStyle style, boolean column)
    {
        if (column) return new Dimension(COLUMN_WIDTH, 34);
        return style == OrbStyle.STRIP ? new Dimension(48, 28) : new Dimension(50, 32);
    }

    // The gaps are the parts of the strip without a cell. Each cell draws its own stone.
    static void drawFrame(Graphics2D g, Rectangle strip, List<Rectangle> cells, int alpha)
    {
        for (int i = 0; i < BORDER; i++)
        {
            int out = BORDER - i;
            g.setColor(fade(FRAME[i], alpha));
            g.drawRect(strip.x - out, strip.y - out, strip.width + 2 * out - 1, strip.height + 2 * out - 1);
        }
        Area gaps = new Area(strip);
        for (Rectangle cell : cells) gaps.subtract(new Area(cell));
        g.setColor(fade(STONE, alpha));
        g.fill(gaps);
    }

    private static Color fade(Color colour, int alpha)
    {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), alpha);
    }

    private static boolean column(Rectangle cell)
    {
        return cell.width == COLUMN_WIDTH;
    }

    static int valueX(Rectangle cell)
    {
        return cell.x + (column(cell) ? 20 : 35);
    }

    static int valueTop(Rectangle cell)
    {
        return cell.y + (column(cell) ? 23 : cell.height == 28 ? 7 : 12);
    }

    static void drawStone(Graphics2D g, Rectangle cell, BufferedImage icon, Color colour, double fraction, boolean on,
        int alpha)
    {
        int x = cell.x, y = cell.y, w = cell.width, h = cell.height;
        Rectangle seam = column(cell) ? new Rectangle(x, y + h - 1, w, 1) : new Rectangle(x + w - 1, y, 1, h);
        Rectangle track = column(cell) ? new Rectangle(x + 2, y + 2, 5, h - 4) : new Rectangle(x + 2, y + h - 7, w - 4, 5);
        // See-through layers must not overlap, or the game shows through them unevenly.
        Area stone = new Area(cell);
        stone.subtract(new Area(seam));
        stone.subtract(new Area(track));
        g.setColor(fade(on ? LIT : STONE, alpha));
        g.fill(stone);
        g.setColor(fade(SEAM, alpha));
        g.fill(seam);
        g.setColor(fade(TRACK, alpha));
        g.fill(track);

        g.setColor(colour);
        if (column(cell))
        {
            int fill = level(fraction, h - 6);
            g.fillRect(x + 3, y + h - 3 - fill, 3, fill);
        }
        else
            g.fillRect(x + 3, y + h - 6, level(fraction, w - 6), 3);
        int cx = x + (column(cell) ? 20 : 13);
        g.drawImage(icon, cx - icon.getWidth() / 2, y + 11 - icon.getHeight() / 2, null);
        if (on)
        {
            g.setColor(GOLD);
            g.drawRect(x, y, w - 1, h - 1);
        }
    }

    // A joined cell uses the bottom line of the cell above. Drawing that line twice would darken it.
    static void drawBackdrop(Graphics2D g, int x, int y, int w, int h, boolean joined, int alpha)
    {
        g.setColor(new Color(0, 0, 0, alpha));
        g.fillRect(x + 1, y + 1, w - 2, h - 2);
        g.setColor(edge(alpha));
        if (!joined) g.fillRect(x, y, w, 1);
        g.fillRect(x, y + h - 1, w, 1);
        g.fillRect(x, y + 1, 1, h - 2);
        g.fillRect(x + w - 1, y + 1, 1, h - 2);
    }

    // A little darker than the background, and gone or solid with it.
    private static Color edge(int alpha)
    {
        int usual = EDGE.getAlpha();
        return alpha == BACKDROP ? EDGE : new Color(0, 0, 0, alpha < BACKDROP ? usual * alpha / BACKDROP
            : usual + (255 - usual) * (alpha - BACKDROP) / (255 - BACKDROP));
    }

    /** The opacity, up to 255, that leaves this percentage of the game visible. */
    static int alpha(int transparency)
    {
        return (int) Math.round(255 * (100 - Math.max(0, Math.min(100, transparency))) / 100.0);
    }

    static void drawBlack(Graphics2D g, Rectangle cell, BufferedImage icon, Color colour, double fraction, boolean on,
        int alpha)
    {
        int x = cell.x, y = cell.y, w = cell.width, h = cell.height;
        drawBackdrop(g, x, y, w, h, false, alpha);
        g.setColor(colour);
        if (column(cell))
        {
            int fill = level(fraction, h - 2);
            g.fillRect(x + 1, y + h - 1 - fill, w - 2, fill);
        }
        else g.fillRect(x + 1, y + 1, level(fraction, w - 2), h - 2);
        int cx = x + (column(cell) ? 18 : 13), cy = y + (column(cell) ? 11 : h / 2);
        g.drawImage(icon, cx - icon.getWidth() / 2, cy - icon.getHeight() / 2, null);
        if (on)
        {
            g.setColor(GOLD);
            g.drawRect(x, y, w - 1, h - 1);
        }
    }

    // Reserve an empty or full meter for a truly empty or full resource.
    static int level(double fraction, int size)
    {
        if (fraction <= 0) return 0;
        if (fraction >= 1) return size;
        return Math.max(1, Math.min(size - 1, (int) Math.round(size * fraction)));
    }

    // Average the middle of the round fill, away from its shaded rim.
    static Color meterColour(BufferedImage fill)
    {
        long r = 0, g = 0, b = 0, count = 0;
        int w = fill.getWidth(), h = fill.getHeight();
        for (int y = h / 4; y < h - h / 4; y++)
        {
            for (int x = w / 4; x < w - w / 4; x++)
            {
                int rgb = fill.getRGB(x, y);
                if (rgb >>> 24 == 0) continue;
                r += rgb >> 16 & 255;
                g += rgb >> 8 & 255;
                b += rgb & 255;
                count++;
            }
        }
        return count == 0 ? TRACK : new Color((int) (r / count), (int) (g / count), (int) (b / count));
    }
}
