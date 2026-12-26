package com.immersiveui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import net.runelite.api.Client;
import net.runelite.api.FontID;
import net.runelite.api.SpritePixels;

/** Plain 11 bitmap digits keep the game's pixel spacing at every display scale. */
final class OrbDigits
{
    // RuneLite can put a time on an orb, such as 1:05 or 12m.
    private static final String CHARACTERS = "0123456789:m";
    private final BufferedImage[] normal = new BufferedImage[CHARACTERS.length()];
    private final BufferedImage[] low = new BufferedImage[CHARACTERS.length()];
    // How far each character starts below the top of a digit.
    private final int[] drop = new int[CHARACTERS.length()];
    // The widest digit, so that a time does not shift as it counts down.
    private int widest;

    OrbDigits(Client client, Color normalColour, Color lowColour)
    {
        SpritePixels[] font = client.getSprites(client.getIndexSprites(), FontID.PLAIN_11, 0);
        if (font == null || font.length <= '9') return;
        for (int i = 0; i < CHARACTERS.length(); i++)
        {
            char character = CHARACTERS.charAt(i);
            SpritePixels glyph = character < font.length ? font[character] : null;
            if (glyph == null || glyph.getWidth() <= 0 || glyph.getHeight() <= 0) continue;
            normal[i] = outline(glyph, normalColour);
            low[i] = outline(glyph, lowColour);
            if (i < 10) widest = Math.max(widest, normal[i].getWidth());
            else if (font['0'] != null) drop[i] = glyph.getOffsetY() - font['0'].getOffsetY();
        }
    }

    private static BufferedImage outline(SpritePixels glyph, Color colour)
    {
        int width = glyph.getWidth(), height = glyph.getHeight();
        BufferedImage image = new BufferedImage(width + 2, height + 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try
        {
            int[] pixels = glyph.getPixels();
            g.setColor(Color.BLACK);
            for (int i = 0; i < width * height; i++)
            {
                if (pixels[i] == 0) continue;
                int x = i % width, y = i / width;
                g.fillRect(x, y + 1, 3, 1);
                g.fillRect(x + 1, y, 1, 3);
            }
            for (int i = 0; i < width * height; i++)
            {
                if (pixels[i] != 0) image.setRGB(i % width + 1, i / width + 1, colour.getRGB());
            }
        }
        finally
        {
            g.dispose();
        }
        return image;
    }

    boolean draw(Graphics2D g, String text, int centre, int top, boolean warning)
    {
        BufferedImage[] glyphs = warning ? low : normal;
        boolean time = isTime(text);
        int width = -1;
        for (int i = 0; i < text.length(); i++)
        {
            int index = CHARACTERS.indexOf(text.charAt(i));
            if (index < 0 || glyphs[index] == null) return false;
            width += space(glyphs[index], index, time);
        }
        int x = centre - width / 2 - 1;
        for (int i = 0; i < text.length(); i++)
        {
            int index = CHARACTERS.indexOf(text.charAt(i));
            BufferedImage glyph = glyphs[index];
            int space = space(glyph, index, time);
            g.drawImage(glyph, x + (space + 1 - glyph.getWidth()) / 2, top - 1 + drop[index], null);
            x += space;
        }
        return true;
    }

    // Neighbouring outlines share a column.
    private int space(BufferedImage glyph, int index, boolean time)
    {
        return (time && index < 10 ? widest : glyph.getWidth()) - 1;
    }

    static boolean isTime(String text)
    {
        return text.indexOf(':') > 0 || text.endsWith("m");
    }

    /**
     * Keeps a time that another plugin wrote on an orb. The game writes its own number over it whenever the value changes,
     * and the plugin only puts the time back on its next tick.
     */
    static final class Hold
    {
        // Two ticks, in case the value changes on both.
        private static final int TICKS = 2;
        private String time;
        private int seen;

        String show(String text, int tick)
        {
            if (isTime(text))
            {
                time = text;
                seen = tick;
            }
            else if (time != null && (tick < seen || tick - seen > TICKS)) time = null;
            return time == null ? text : time;
        }
    }
}
