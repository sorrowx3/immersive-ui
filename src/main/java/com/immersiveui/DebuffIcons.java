package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.EffectTimer;
import com.immersiveui.ImmersiveUIConfig.PanelSide;
import com.immersiveui.StatusEffects.Effect;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameState;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** An icon and timer for each debuff on the player, around the side panel and beside the overhead bars. */
final class DebuffIcons extends Overlay
{
    // As tall as the two overhead bars that start on. The game's own icons are 20 to 25 pixels.
    static final int SIZE = 19;
    private static final int LARGEST = 24;
    private static final Color TIME = new Color(0xf2ece0), ENDING = new Color(0xffdd00);
    private static final int TIME_HEIGHT = 12, GAP = HudMath.GAP;
    // A timer turns yellow for its last five seconds, rounded up to whole ticks.
    private static final int WARNING_TICKS = 9;

    private final ImmersiveUIPlugin plugin;
    private final Client client;
    private final ImmersiveUIConfig config;
    private final GameHud hud;
    private final StatusEffects effects;
    private final GameSprites sprites;
    // Resized icons for each size in use.
    private final Map<Integer, Map<BufferedImage, BufferedImage>> icons = new HashMap<>();

    DebuffIcons(ImmersiveUIPlugin plugin, Client client, ImmersiveUIConfig config, GameHud hud, StatusEffects effects,
        GameSprites sprites)
    {
        super(plugin);
        this.plugin = plugin;
        this.client = client;
        this.config = config;
        this.hud = hud;
        this.effects = effects;
        this.sprites = sprites;
        // Below the overheads, so hitpoints bars, hits and prayer icons stay readable.
        setLayer(OverlayLayer.ABOVE_SCENE);
        setPosition(OverlayPosition.DYNAMIC);
    }

    /** Draws the icons around the side panel. */
    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (!config.sideIcons() && !config.panelPreview() || client.getGameState() != GameState.LOGGED_IN || plugin.paused
            || MapWidgets.current(client) == null) return null;
        List<Effect> active = active();
        if (active.isEmpty()) return null;
        PanelSide position = config.iconSide();
        boolean column = position == PanelSide.LEFT || position == PanelSide.RIGHT;
        Rectangle side = column ? hud.orbs.columnBorder() : hud.orbs.sidePanel();
        if (side == null) return null;
        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setFont(FontManager.getRunescapeSmallFont());
            int time = timeWidth(g.getFontMetrics()), step = SIZE + GAP;
            Dimension size = column ? new Dimension(SIZE + (time == 0 ? 0 : time + GAP), active.size() * step - GAP)
                : new Dimension(active.size() * cellWidth(SIZE, time), rowHeight(SIZE, time));
            // As far away as the status orbs, and outside them on the same side.
            Rectangle box = HudMath.beside(side, size, position, Math.max(0, config.orbInset()), hud.besidePanel(),
                client.getCanvasWidth(), client.getCanvasHeight());
            boolean mirrored = column && box.getCenterX() < side.getCenterX();
            if (column) drawColumn(g, active, box, mirrored);
            else drawRow(g, active, box.x, box.y, SIZE);
            // Away from the side panel.
            drawPreview(g, mirrored ? box.x + box.width : box.x,
                box.y >= side.y + side.height ? box.y + box.height + TIME_HEIGHT : box.y - GAP, mirrored);
        }
        finally
        {
            g.dispose();
        }
        return null;
    }

    /** Draws the icons to the right of the overhead bars. The space is that of the bars, which never move for them. */
    void drawBeside(Graphics2D g, Rectangle bars, int twoBars)
    {
        List<Effect> active = active();
        if (active.isEmpty()) return;
        int size = Math.max(CharacterBars.HEIGHT, Math.min(LARGEST, twoBars));
        // Level with the top of the bars, or around the middle of a single one.
        int y = bars.y + Math.min(0, (bars.height - size) / 2);
        g.setFont(FontManager.getRunescapeSmallFont());
        drawRow(g, active, bars.x + bars.width + GAP, y, size);
        drawPreview(g, bars.x + bars.width + GAP, y - GAP, false);
    }

    private List<Effect> active()
    {
        List<Effect> active = new ArrayList<>();
        for (Effect effect : Effect.values()) if (effects.active(effect)) active.add(effect);
        return active;
    }

    private void drawRow(Graphics2D g, List<Effect> active, int x, int y, int size)
    {
        FontMetrics font = g.getFontMetrics();
        int width = cellWidth(size, timeWidth(font));
        for (Effect effect : active)
        {
            drawIcon(g, effect, x + (width - size) / 2, y, size);
            String time = time(effect);
            if (time != null)
            {
                // Digits have different widths. Centre them all like zeros, so the number does not shift each second.
                int wide = font.stringWidth(time.replaceAll("[0-9]", "0"));
                CharacterBars.drawText(g, time, x + (width - wide + 1) / 2, y + size + TIME_HEIGHT - 1, colour(effect));
            }
            x += width;
        }
    }

    // On the left, the icons are on the right. The numbers are then on the outside on both sides.
    private void drawColumn(Graphics2D g, List<Effect> active, Rectangle box, boolean mirrored)
    {
        int x = mirrored ? box.x + box.width - SIZE : box.x, y = box.y;
        for (Effect effect : active)
        {
            drawIcon(g, effect, x, y, SIZE);
            String time = time(effect);
            if (time != null)
                CharacterBars.drawText(g, time, mirrored ? x - GAP - g.getFontMetrics().stringWidth(time) : x + SIZE + GAP,
                    y + SIZE / 2 + 6, colour(effect));
            y += SIZE + GAP;
        }
    }

    // Marks the examples, so they are not mistaken for real debuffs.
    private void drawPreview(Graphics2D g, int x, int y, boolean endsAt)
    {
        if (!effects.preview()) return;
        String text = "Preview";
        CharacterBars.drawText(g, text, endsAt ? x - g.getFontMetrics().stringWidth(text) : x, y, ENDING);
    }

    private void drawIcon(Graphics2D g, Effect effect, int x, int y, int size)
    {
        BufferedImage sprite = sprites.get(effect.icon);
        if (sprite == null) return;
        BufferedImage icon = icons.computeIfAbsent(size, key -> new WeakHashMap<>()).computeIfAbsent(sprite, key -> fit(key, size));
        g.drawImage(icon, x + (size - icon.getWidth()) / 2, y + (size - icon.getHeight()) / 2, null);
    }

    // Every size comes from the settings and not from the times, so nothing moves as they count down.
    private int timeWidth(FontMetrics font)
    {
        EffectTimer unit = config.panelTimer();
        return unit == EffectTimer.OFF ? 0 : font.stringWidth(unit == EffectTimer.TICKS ? "000" : "0:00") + 2;
    }

    private static int cellWidth(int size, int time)
    {
        return Math.max(size + 2, time + 1);
    }

    private static int rowHeight(int size, int time)
    {
        return size + (time == 0 ? 0 : TIME_HEIGHT);
    }

    private Color colour(Effect effect)
    {
        return effects.ending(effect, WARNING_TICKS) ? ENDING : TIME;
    }

    // Disease has nothing to count.
    private String time(Effect effect)
    {
        return effect == Effect.DISEASE ? null : time(effects.remaining(effect), config.panelTimer());
    }

    static String time(int ticks, EffectTimer unit)
    {
        if (unit == EffectTimer.OFF) return null;
        if (ticks < 0) return "?";
        if (unit == EffectTimer.TICKS) return Integer.toString(ticks);
        int seconds = (int) Math.ceil(ticks * Constants.GAME_TICK_LENGTH / 1000.0);
        if (seconds < 60) return Integer.toString(seconds);
        return seconds / 60 + (seconds % 60 < 10 ? ":0" : ":") + seconds % 60;
    }

    /** The picture without its empty border, averaged down to the given size. Enlarging uses whole steps to stay sharp. */
    static BufferedImage fit(BufferedImage image, int size)
    {
        BufferedImage source = trim(image);
        if (source == null) return image;
        int width = source.getWidth(), height = source.getHeight(), longest = Math.max(width, height);
        double scale = size >= longest ? size / longest : size / (double) longest;
        int w = Math.max(1, (int) Math.round(width * scale)), h = Math.max(1, (int) Math.round(height * scale));
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                result.setRGB(x, y, average(source, x * (double) width / w, y * (double) height / h,
                    (x + 1.0) * width / w, (y + 1.0) * height / h));
        return result;
    }

    // Each pixel counts for the part of it inside the area. Transparent ones add no colour.
    private static int average(BufferedImage image, double left, double top, double right, double bottom)
    {
        double alpha = 0, red = 0, green = 0, blue = 0;
        for (int y = (int) top; y < Math.min(image.getHeight(), Math.ceil(bottom)); y++)
        {
            for (int x = (int) left; x < Math.min(image.getWidth(), Math.ceil(right)); x++)
            {
                int rgb = image.getRGB(x, y);
                double part = (Math.min(right, x + 1) - Math.max(left, x)) * (Math.min(bottom, y + 1) - Math.max(top, y))
                    * (rgb >>> 24);
                alpha += part;
                red += part * (rgb >> 16 & 255);
                green += part * (rgb >> 8 & 255);
                blue += part * (rgb & 255);
            }
        }
        if (alpha <= 0) return 0;
        int opacity = (int) Math.round(alpha / ((right - left) * (bottom - top)));
        return opacity << 24 | (int) Math.round(red / alpha) << 16 | (int) Math.round(green / alpha) << 8
            | (int) Math.round(blue / alpha);
    }

    // Sprites have empty borders of different sizes.
    static BufferedImage trim(BufferedImage image)
    {
        Rectangle used = null;
        for (int y = 0; y < image.getHeight(); y++)
        {
            for (int x = 0; x < image.getWidth(); x++)
            {
                if (image.getRGB(x, y) >>> 24 == 0) continue;
                if (used == null) used = new Rectangle(x, y, 1, 1);
                else used.add(new Rectangle(x, y, 1, 1));
            }
        }
        return used == null ? null : image.getSubimage(used.x, used.y, used.width, used.height);
    }
}
