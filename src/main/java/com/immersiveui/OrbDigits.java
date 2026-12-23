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
    private final BufferedImage[] normal = new BufferedImage[10];
    private final BufferedImage[] low = new BufferedImage[10];

    OrbDigits(Client client, Color normalColour, Color lowColour)
    {
        SpritePixels[] font = client.getSprites(client.getIndexSprites(), FontID.PLAIN_11, 0);
        if (font == null || font.length <= '9') return;
        for (int i = 0; i < 10; i++)
        {
            SpritePixels glyph = font['0' + i];
            if (glyph == null || glyph.getWidth() <= 0 || glyph.getHeight() <= 0) continue;
            normal[i] = outline(glyph, normalColour);
            low[i] = outline(glyph, lowColour);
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
        int width = -1;
        for (int i = 0; i < text.length(); i++)
        {
            int digit = text.charAt(i) - '0';
            if (digit < 0 || digit > 9 || glyphs[digit] == null) return false;
            width += glyphs[digit].getWidth() - 1;
        }
        int x = centre - width / 2 - 1;
        for (int i = 0; i < text.length(); i++)
        {
            BufferedImage glyph = glyphs[text.charAt(i) - '0'];
            g.drawImage(glyph, x, top - 1, null);
            x += glyph.getWidth() - 1;
        }
        return true;
    }
}
