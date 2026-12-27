package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.EffectTimer;
import com.immersiveui.ImmersiveUIConfig.IconAnchor;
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
    // Around the side panel. The game's own icons are 20 to 25 pixels.
    static final int SIZE = 19;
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
        if (!shown(IconAnchor.SIDE_PANEL) || client.getGameState() != GameState.LOGGED_IN || plugin.paused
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
            else drawRow(g, active, box.x, box.y);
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

    /** Draws a row at the overhead bars, as tall as the first two of them, with each time beside its icon.
     *  The bars never move for it. The space is that of the bars together with the game's icons above or below them. */
    void drawOverhead(Graphics2D graphics, Rectangle bars, Rectangle space, int barHeight)
    {
        List<Effect> active = shown(IconAnchor.OVERHEAD_BARS) ? active() : List.of();
        if (active.isEmpty()) return;
        PanelSide side = config.iconSide();
        boolean large = CharacterBars.large(barHeight), left = side == PanelSide.LEFT;
        // Two bars without a gap share a line. Leave some space above and below.
        int size = 2 * barHeight - 1 - barHeight / 3;
        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setFont(large ? FontManager.getRunescapeFont() : FontManager.getRunescapeSmallFont());
            FontMetrics font = g.getFontMetrics();
            int total = -GAP;
            for (Effect effect : active) total += width(font, effect, size) + GAP;
            // A single bar has the icons around its middle.
            int x = bars.x + bars.width + GAP, middle = bars.y + Math.floorDiv(bars.height - size, 2), y = middle;
            if (left) x = bars.x - GAP;
            else if (side != PanelSide.RIGHT) x = bars.x + Math.floorDiv(bars.width - total, 2);
            if (side == PanelSide.ABOVE) y = space.y - GAP - size;
            else if (side == PanelSide.BELOW) y = space.y + space.height + GAP;
            int start = x, baseline = CharacterBars.baseline(bars.y, bars.height, large) + y - middle;
            for (Effect effect : active)
            {
                // On the left, the first one stays next to the bars and the others follow outwards.
                int width = width(font, effect, size);
                if (left) x -= width;
                drawIcon(g, effect, x, y, size);
                String time = time(effect);
                if (time != null) drawTime(g, time, x + size + GAP - 1, baseline, colour(effect));
                x += left ? -GAP : width + GAP;
            }
            g.setFont(FontManager.getRunescapeSmallFont());
            drawPreview(g, start, side == PanelSide.BELOW ? y + size + TIME_HEIGHT : y - GAP, left);
        }
        finally
        {
            g.dispose();
        }
    }

    // Most times have one or two digits and only a teleblock lasts for minutes. The space stays the same as they count down.
    private int room(FontMetrics font, Effect effect, String time)
    {
        String usual = effect != Effect.TELEBLOCK ? "00" : config.panelTimer() == EffectTimer.TICKS ? "000" : "0:00";
        return Math.max(font.stringWidth(usual), font.stringWidth(time));
    }

    // The icon and the time beside it.
    private int width(FontMetrics font, Effect effect, int size)
    {
        String time = time(effect);
        return size + (time == null ? 0 : GAP + room(font, effect, time));
    }

    // The example plays outside combat too.
    private boolean shown(IconAnchor place)
    {
        return config.debuffIcons() && config.iconAnchor() == place
            && !config.iconVisibility().hide(hud.sidePanelClosed(), effects.preview() || hud.fighting());
    }

    // Each effect has a fixed place in the order.
    private List<Effect> active()
    {
        List<Effect> active = new ArrayList<>();
        for (Effect effect : Effect.values()) if (effects.active(effect)) active.add(effect);
        return active;
    }

    private void drawRow(Graphics2D g, List<Effect> active, int x, int y)
    {
        FontMetrics font = g.getFontMetrics();
        int width = cellWidth(SIZE, timeWidth(font));
        for (Effect effect : active)
        {
            drawIcon(g, effect, x + (width - SIZE) / 2, y, SIZE);
            String time = time(effect);
            if (time != null)
            {
                // Digits have different widths. Centre them all like zeros, so the number does not shift each second.
                int wide = font.stringWidth(time.replaceAll("[0-9]", "0"));
                drawTime(g, time, x + (width - wide + 1) / 2, y + SIZE + TIME_HEIGHT - 1, colour(effect));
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
                drawTime(g, time, mirrored ? x - GAP - g.getFontMetrics().stringWidth(time) : x + SIZE + GAP,
                    y + SIZE / 2 + 6, colour(effect));
            y += SIZE + GAP;
        }
    }

    // Nothing is behind the timers, so the outline also fills the corners that the numbers on bars leave open.
    private static void drawTime(Graphics2D g, String time, int x, int baseline, Color colour)
    {
        g.setColor(Color.BLACK);
        for (int dx = -1; dx <= 1; dx += 2)
            for (int dy = -1; dy <= 1; dy += 2) g.drawString(time, x + dx, baseline + dy);
        CharacterBars.drawText(g, time, x, baseline, colour);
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

    private String time(Effect effect)
    {
        return time(effects.remaining(effect), config.panelTimer());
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

    /** The picture without its empty border, averaged to the given size. */
    static BufferedImage fit(BufferedImage image, int size)
    {
        BufferedImage source = trim(image);
        if (source == null) return image;
        int width = source.getWidth(), height = source.getHeight();
        double scale = size / (double) Math.max(width, height);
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
