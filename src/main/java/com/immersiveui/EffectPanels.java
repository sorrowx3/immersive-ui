package com.immersiveui;

import com.immersiveui.BuffTracker.Buff;
import com.immersiveui.BuffTracker.State;
import com.immersiveui.ImmersiveUIConfig.EffectTimer;
import com.immersiveui.ImmersiveUIConfig.PanelAnchor;
import com.immersiveui.ImmersiveUIConfig.PanelSide;
import com.immersiveui.ImmersiveUIConfig.PanelVisibility;
import com.immersiveui.StatusEffects.Effect;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameState;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.util.AsyncBufferedImage;

/** Two groups of icons and timers, for the player's own buffs and for what is harming them. */
final class EffectPanels extends Overlay
{
    // The colours of the game's buff bar: red for harm, green for help and yellow for a warning.
    private static final Color HARM = new Color(0xdd0000), HELP = new Color(0x00bb00), ENDING = new Color(0xffdd00);
    private static final Color COOLDOWN = new Color(0xc8c8c8);
    private static final int TIME_HEIGHT = 12;
    private static final int GAP = 3;
    // The side of the player's tile, and the pixels from there to a panel. Only the first follows the zoom.
    private static final int REACH = 64, CLEARANCE = 20;
    // Measure that distance this many times over, for a fraction of a pixel.
    private static final int SPAN = 24;

    private final ImmersiveUIPlugin plugin;
    private final Client client;
    private final ImmersiveUIConfig config;
    private final GameHud hud;
    private final CharacterBars bars;
    private final StatusEffects effects;
    private final BuffTracker buffs;
    private final ItemManager items;
    private final GameSprites sprites;
    private final PanelPreview example = new PanelPreview();
    // Resized icons, bright and dimmed.
    private final Map<BufferedImage, BufferedImage> icons = new WeakHashMap<>(), dimmed = new WeakHashMap<>();
    private int iconSize, reach;
    private boolean heartRequested;
    // Item images load in the background.
    private volatile BufferedImage heart;

    EffectPanels(ImmersiveUIPlugin plugin, Client client, ImmersiveUIConfig config, GameHud hud, CharacterBars bars,
        StatusEffects effects, BuffTracker buffs, ItemManager items, GameSprites sprites)
    {
        super(plugin);
        this.plugin = plugin;
        this.client = client;
        this.config = config;
        this.hud = hud;
        this.bars = bars;
        this.effects = effects;
        this.buffs = buffs;
        this.items = items;
        this.sprites = sprites;
        // Below the overheads, so hitpoints bars, hits and prayer icons stay readable.
        setLayer(OverlayLayer.ABOVE_SCENE);
        setPosition(OverlayPosition.DYNAMIC);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        boolean preview = config.panelPreview();
        example.update(preview, client.getTickCount());
        if (!preview && !config.buffPanel() && !config.debuffPanel()) return null;
        if (client.getGameState() != GameState.LOGGED_IN || plugin.paused || MapWidgets.current(client) == null) return null;
        if (!config.panelIcons() && config.panelTimer() == EffectTimer.OFF) return null;
        // The preview shows outside combat too.
        if (config.panelVisibility().hide(hud.sidePanelClosed(),
            preview || hud.combat.visible(1 + Math.max(0, config.combatLinger())))) return null;
        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setFont(FontManager.getRunescapeSmallFont());
            // Buffs go first. Debuffs move further out when both share a place.
            Rectangle first = preview || config.buffPanel()
                ? draw(g, buffCells(), config.buffAnchor(), config.buffSide(), config.buffDistance(), null) : null;
            Rectangle second = preview || config.debuffPanel()
                ? draw(g, debuffCells(), config.debuffAnchor(), config.debuffSide(), config.debuffDistance(), first) : null;
            if (preview)
            {
                label(g, first, config.buffSide(), second);
                label(g, second, config.debuffSide(), first);
            }
        }
        finally
        {
            g.dispose();
        }
        return null;
    }

    private List<Cell> buffCells()
    {
        List<Cell> cells = new ArrayList<>();
        boolean preview = config.panelPreview();
        int ready = ticks(config.panelReady()), warning = ticks(config.panelWarning());
        for (Buff buff : Buff.values())
        {
            State state = !shown(buff) ? State.NONE : preview ? example.state(buff, ready) : buffs.state(buff, ready);
            if (state == State.NONE) continue;
            boolean active = state == State.ACTIVE;
            int left = preview ? example.remaining(buff) : buffs.remaining(buff);
            boolean ending = preview ? example.ending(buff, warning) : buffs.ending(buff, warning);
            // Vengeance lasts until something hits you.
            String time = state == State.READY || active && buff == Buff.VENGEANCE ? null : time(left);
            Color colour = !active ? COOLDOWN : ending ? ENDING
                : config.panelIcons() ? HELP : buff.colour;
            add(cells, icon(buff, state), time, colour);
        }
        if (config.effectImmunity())
        {
            for (Effect effect : new Effect[]{Effect.FREEZE_IMMUNITY, Effect.TELEBLOCK_IMMUNITY})
            {
                int left = remaining(effect);
                if (left != StatusEffects.INACTIVE)
                    add(cells, resized(sprites.get(effect.icon), false), time(left), config.panelIcons() ? HELP : effect.colour);
            }
        }
        return cells;
    }

    private List<Cell> debuffCells()
    {
        List<Cell> cells = new ArrayList<>();
        for (Effect effect : Effect.values())
        {
            int left = shown(effect) ? remaining(effect) : StatusEffects.INACTIVE;
            if (left == StatusEffects.INACTIVE) continue;
            // Disease has nothing to count.
            String text = effect == Effect.DISEASE ? null : time(left);
            Color colour = left >= 0 && left <= ticks(config.panelWarning()) ? ENDING : config.panelIcons() ? HARM : effect.colour;
            add(cells, resized(sprites.get(effect.icon), false), text, colour);
            // Written on the hitsplat, like the hits in the game.
            int amount = config.panelPreview() ? example.amount(effect) : effects.amount(effect);
            if (amount > 0 && text != null) cells.get(cells.size() - 1).amount = Integer.toString(amount);
        }
        return cells;
    }

    private int remaining(Effect effect)
    {
        return config.panelPreview() ? example.remaining(effect) : effects.remaining(effect);
    }

    private void add(List<Cell> cells, BufferedImage icon, String time, Color colour)
    {
        BufferedImage shown = config.panelIcons() ? icon : null;
        if (shown != null || time != null) cells.add(new Cell(shown, time, colour));
    }

    private boolean shown(Buff buff)
    {
        switch (buff)
        {
            case THRALL: return config.buffThrall();
            case VENGEANCE: return config.buffVengeance();
            case DEATH_CHARGE: return config.buffDeathCharge();
            case MARK_OF_DARKNESS: return config.buffMark();
            case CORRUPTION: return config.buffCorruption();
            case WARD_OF_ARCEUUS: return config.buffWard();
            default: return config.buffHeart();
        }
    }

    private boolean shown(Effect effect)
    {
        switch (effect.group)
        {
            case FREEZE: return config.effectFreeze();
            case TELEBLOCK: return config.effectTeleblock();
            case PRAYER_LOCK: return config.effectPrayerLock();
            case CORRUPTION: return config.effectCorruption();
            case POISON: return config.effectPoison();
            case BURN: return config.effectBurn();
            // Immunities help, so they are buffs.
            default: return false;
        }
    }

    private BufferedImage icon(Buff buff, State state)
    {
        // The white skull of Vengeance Other stands for a spent Vengeance.
        if (buff == Buff.VENGEANCE)
            return resized(sprites.get(state == State.ACTIVE ? buff.icon : SpriteID.LunarMagicOn.VENGEANCE_OTHER), false);
        BufferedImage icon = buff == Buff.HEART ? heart() : sprites.get(buff.icon);
        // Mark of Darkness has no cooldown. Dim it once it fades.
        boolean dim = state == State.COOLDOWN || state == State.READY && buff == Buff.MARK_OF_DARKNESS;
        return resized(icon, dim);
    }

    private BufferedImage resized(BufferedImage icon, boolean dim)
    {
        int size = Math.max(10, Math.min(60, config.panelSize()));
        if (size != iconSize)
        {
            icons.clear();
            dimmed.clear();
            iconSize = size;
        }
        if (icon == null) return null;
        BufferedImage small = icons.computeIfAbsent(icon, key -> fit(key, size));
        return dim ? dimmed.computeIfAbsent(icon, key -> dim(small)) : small;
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

    private BufferedImage heart()
    {
        if (!heartRequested && items != null)
        {
            heartRequested = true;
            AsyncBufferedImage image = items.getImage(ItemID.IMBUED_HEART);
            if (image != null) image.onLoaded(() -> heart = image);
        }
        return heart;
    }

    // Sprites and item images have empty borders of different sizes.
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

    private static BufferedImage dim(BufferedImage icon)
    {
        BufferedImage dark = new BufferedImage(icon.getWidth(), icon.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < icon.getHeight(); y++)
        {
            for (int x = 0; x < icon.getWidth(); x++)
            {
                int rgb = icon.getRGB(x, y);
                int r = (rgb >> 16 & 255) * 2 / 5, green = (rgb >> 8 & 255) * 2 / 5, b = (rgb & 255) * 2 / 5;
                dark.setRGB(x, y, rgb & 0xff000000 | r << 16 | green << 8 | b);
            }
        }
        return dark;
    }

    private static int ticks(int seconds)
    {
        return (int) Math.ceil(Math.max(0, seconds) * 1000.0 / Constants.GAME_TICK_LENGTH);
    }

    private String time(int ticks)
    {
        EffectTimer unit = config.panelTimer();
        return ticks < 0 && unit != EffectTimer.OFF ? "?" : time(ticks, unit);
    }

    static String time(int ticks, EffectTimer unit)
    {
        if (unit == EffectTimer.OFF) return null;
        if (unit == EffectTimer.TICKS) return Integer.toString(ticks);
        int seconds = (int) Math.ceil(ticks * Constants.GAME_TICK_LENGTH / 1000.0);
        if (seconds < 60) return Integer.toString(seconds);
        return seconds / 60 + (seconds % 60 < 10 ? ":0" : ":") + seconds % 60;
    }

    private Rectangle draw(Graphics2D g, List<Cell> cells, PanelAnchor anchor, PanelSide position, int distance,
        Rectangle other)
    {
        if (cells.isEmpty()) return null;
        boolean row = position == PanelSide.ABOVE || position == PanelSide.BELOW;
        FontMetrics font = g.getFontMetrics();
        int iconWidth = 0, iconHeight = 0;
        // Always leave room for the longest usual time, so nothing moves as the numbers change.
        EffectTimer unit = config.panelTimer();
        int timeWidth = unit == EffectTimer.OFF ? 0 : font.stringWidth(unit == EffectTimer.TICKS ? "000" : "0:00") + 6;
        for (Cell cell : cells)
        {
            if (cell.icon != null || cell.amount != null)
            {
                // Without icons, the amount takes their place.
                cell.iconWidth = cell.icon == null ? Math.max(font.stringWidth(cell.amount), font.stringWidth("00")) + 6 : Math.max(iconSize, cell.icon.getWidth()) + 2;
                cell.iconHeight = cell.icon == null ? TIME_HEIGHT : Math.max(iconSize, cell.icon.getHeight()) + 2;
                iconWidth = Math.max(iconWidth, cell.iconWidth);
                iconHeight = Math.max(iconHeight, cell.iconHeight);
            }
            if (cell.time != null) timeWidth = Math.max(timeWidth, font.stringWidth(cell.time) + 6);
        }
        // Neighbouring cells share one line.
        int width = 1, height = 1;
        for (Cell cell : cells)
        {
            if (row)
            {
                cell.width = Math.max(iconWidth, timeWidth);
                cell.height = height = iconHeight + (timeWidth == 0 ? 0 : TIME_HEIGHT - (iconHeight > 0 ? 1 : 0));
                width += cell.width - 1;
            }
            else
            {
                cell.width = width = iconWidth + timeWidth;
                cell.height = Math.max(cell.iconHeight, TIME_HEIGHT);
                height += cell.height - 1;
            }
        }
        Rectangle box = place(new Dimension(width, height), anchor, position, distance, other);
        if (box == null) return null;
        if (config.panelBackground()) StatusCells.drawBackdrop(g, box.x, box.y, width, height, false);
        int x = box.x, y = box.y;
        for (Cell cell : cells)
        {
            cell.draw(g, x, y, iconWidth, iconHeight, row);
            if (row) x += cell.width - 1;
            else y += cell.height - 1;
        }
        return box;
    }

    // Outside the panel, on the side away from the side panel or character. Panels that touch share the outer label.
    private void label(Graphics2D g, Rectangle box, PanelSide position, Rectangle other)
    {
        if (box == null) return;
        String text = "Preview";
        boolean under = position == PanelSide.BELOW || box.y < TIME_HEIGHT;
        Rectangle area = new Rectangle(box.x, under ? box.y + box.height : box.y - TIME_HEIGHT,
            g.getFontMetrics().stringWidth(text) + 2, TIME_HEIGHT);
        if (other == null || !other.intersects(area)) CharacterBars.drawText(g, text, area.x + 1, area.y + 10, ENDING);
    }

    private Rectangle place(Dimension size, PanelAnchor anchor, PanelSide position, int distance, Rectangle other)
    {
        Dimension canvas = new Dimension(client.getCanvasWidth(), client.getCanvasHeight());
        if (anchor == PanelAnchor.SIDE_PANEL)
        {
            Rectangle side = hud.orbs.sidePanel();
            if (side == null) return null;
            List<Rectangle> obstacles = hud.besidePanel();
            if (other != null) obstacles.add(other);
            // The side panel would cover anything closer.
            return beside(side, size, position, Math.max(0, GAP + distance), obstacles, canvas.width, canvas.height);
        }
        Player player = client.getLocalPlayer();
        LocalPoint location = player == null ? null : player.getLocalLocation();
        if (location == null) return null;
        // Measure from the tile, so the panels stay put while the model moves.
        Point middle = CharacterBars.project(client, player, location, CharacterBars.HEAD / 2);
        // Share the column of the bars above the character, so both move as one.
        Point head = CharacterBars.project(client, player, location, CharacterBars.HEAD);
        Point feet = CharacterBars.project(client, player, location, 0);
        Integer top = bars.clear(player, location);
        if (middle == null || head == null || feet == null || top == null) return null;
        int reach = reach(player, location);
        Rectangle box = new Rectangle(head.getX() - size.width / 2, middle.getY() - size.height / 2, size.width, size.height);
        switch (position)
        {
            case LEFT:
                box.x = head.getX() - reach - CLEARANCE - distance - box.width;
                break;
            case RIGHT:
                box.x = head.getX() + reach + CLEARANCE + distance;
                break;
            case ABOVE:
                // Clear of the bars and icons above the head.
                box.y = top - GAP - distance - box.height;
                break;
            default:
                box.y = feet.getY() + reach + GAP + distance;
        }
        fit(box, canvas);
        if (other != null && other.intersects(box))
        {
            Rectangle moved = new Rectangle(box);
            away(moved, other, position, GAP);
            // At the edge of the screen, the free side of the other panel is towards the character.
            if (!new Rectangle(canvas).contains(moved)) away(moved, other, position.opposite(), GAP);
            box = moved;
        }
        return box;
    }

    private static void fit(Rectangle box, Dimension canvas)
    {
        box.setLocation(HudMath.fit(box.x, box.width, canvas.width), HudMath.fit(box.y, box.height, canvas.height));
    }

    // The width of REACH on screen. Measuring across the view keeps it right at any zoom, camera angle or window size.
    private int reach(Player player, LocalPoint location)
    {
        int yaw = client.getCameraYaw() & 16383;
        int across = Perspective.COSINE14[yaw] * REACH * SPAN >> 16, along = Perspective.SINE14[yaw] * REACH * SPAN >> 16;
        int ground = Perspective.getFootprintTileHeight(client, location, player.getWorldView().getPlane(), player.getFootprintSize());
        int view = player.getWorldView().getId(), height = ground - CharacterBars.HEAD / 2;
        Point one = Perspective.localToCanvas(client, view, location.getX() + across, location.getY() + along, height);
        Point other = Perspective.localToCanvas(client, view, location.getX() - across, location.getY() - along, height);
        if (one == null || other == null) return reach;
        // Points on screen are whole pixels, so a short distance changes back and forth as the camera turns.
        double width = Math.abs(one.getX() - other.getX()) / (2.0 * SPAN);
        if (Math.abs(width - reach) > 1) reach = (int) Math.round(width);
        return reach;
    }

    // Step outwards past the orbs, the tabs and the other panel. Use the opposite side if the canvas ends first.
    static Rectangle beside(Rectangle side, Dimension size, PanelSide position, int gap, List<Rectangle> obstacles,
        int canvasWidth, int canvasHeight)
    {
        Rectangle canvas = new Rectangle(canvasWidth, canvasHeight);
        Rectangle box = step(side, size, position, gap, obstacles, canvas);
        if (canvas.contains(box)) return box;
        Rectangle opposite = step(side, size, position.opposite(), gap, obstacles, canvas);
        if (canvas.contains(opposite)) return opposite;
        fit(box, canvas.getSize());
        return box;
    }

    private static Rectangle step(Rectangle side, Dimension size, PanelSide position, int gap, List<Rectangle> obstacles,
        Rectangle canvas)
    {
        Rectangle box = new Rectangle(size);
        box.setLocation(HudMath.fit(side.x + (side.width - size.width) / 2, size.width, canvas.width),
            HudMath.fit(side.y, size.height, canvas.height));
        away(box, side, position, gap);
        // Each pass clears at least one obstacle for good.
        for (int i = 0; i < obstacles.size(); i++)
        {
            for (Rectangle obstacle : obstacles) if (obstacle.intersects(box)) away(box, obstacle, position, GAP);
        }
        return box;
    }

    private static void away(Rectangle box, Rectangle from, PanelSide position, int gap)
    {
        switch (position)
        {
            case LEFT:
                box.x = from.x - gap - box.width;
                break;
            case RIGHT:
                box.x = from.x + from.width + gap;
                break;
            case ABOVE:
                box.y = from.y - gap - box.height;
                break;
            default:
                box.y = from.y + from.height + gap;
        }
    }

    private static final class Cell
    {
        final BufferedImage icon;
        final String time;
        final Color colour;
        String amount;
        int iconWidth, iconHeight, width, height;

        Cell(BufferedImage icon, String time, Color colour)
        {
            this.icon = icon;
            this.time = time;
            this.colour = colour;
        }

        void draw(Graphics2D g, int x, int y, int columnWidth, int rowHeight, boolean row)
        {
            int space = row ? width : columnWidth, tall = row ? rowHeight : height;
            if (icon != null) g.drawImage(icon, x + (space - icon.getWidth()) / 2, y + (tall - icon.getHeight()) / 2, null);
            if (amount != null)
            {
                // A shadow like the game's hits. A full outline would hide a small icon.
                int textX = x + (space - g.getFontMetrics().stringWidth(amount) + 1) / 2, baseline = y + tall / 2 + 5;
                g.setColor(Color.BLACK);
                g.drawString(amount, textX + 1, baseline + 1);
                g.setColor(Color.WHITE);
                g.drawString(amount, textX, baseline);
            }
            if (time == null) return;
            if (row)
            {
                // Digits have different widths. Centre them all like zeros, so the number does not shift each second.
                int wide = g.getFontMetrics().stringWidth(time.replaceAll("[0-9]", "0"));
                CharacterBars.drawText(g, time, x + (width - wide + 1) / 2, y + height - 1, colour);
            }
            else CharacterBars.drawText(g, time, x + columnWidth + 3, y + height / 2 + 5, colour);
        }
    }
}
