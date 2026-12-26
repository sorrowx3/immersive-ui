package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.EffectPosition;
import com.immersiveui.StatusEffects.Effect;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.IntFunction;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameState;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.api.SkullIcon;
import net.runelite.api.SpritePixels;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Black cells stacked above the player's own character, with optional status effects. */
final class CharacterBars extends Overlay
{
    static final int WIDTH = 54, HEIGHT = 12;
    private static final int ICON = 20;
    // Height of a standing character. It does not change with equipment or animations.
    static final int HEAD = 200;
    // The game draws its hitpoints bar this far above the model, with 25 pixels for each icon over it.
    private static final int NATIVE_OFFSET = 15, NATIVE_BAR = 6, NATIVE_ICON = 25;
    private static final Color GOLD = new Color(0xe1c079);
    private static final Color LOW = new Color(0xee673e);
    private static final Color STAMINA = new Color(0xc8691e);

    private final ImmersiveUIPlugin plugin;
    private final Client client;
    private final ImmersiveUIConfig config;
    private final GameHud hud;
    private final StatusEffects effects;
    private final IntFunction<? extends Image> items;
    private final Map<Integer, BufferedImage> sprites = new HashMap<>();
    // Resource packs replace their sprite objects when they load or change.
    private final Map<SpritePixels, BufferedImage> packSprites = new WeakHashMap<>();
    private final Map<BufferedImage, Color> colours = new WeakHashMap<>();
    private int lift, liftFor, liftScale;

    CharacterBars(ImmersiveUIPlugin plugin, Client client, ImmersiveUIConfig config, GameHud hud,
        StatusEffects effects, IntFunction<? extends Image> items)
    {
        super(plugin);
        this.plugin = plugin;
        this.client = client;
        this.config = config;
        this.hud = hud;
        this.effects = effects;
        this.items = items;
        // Above the game's own overhead bars, below every interface.
        setLayer(OverlayLayer.UNDER_WIDGETS);
        setPosition(OverlayPosition.DYNAMIC);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (client.getGameState() != GameState.LOGGED_IN || plugin.paused || MapWidgets.current(client) == null) return null;
        boolean showBars = config.characterBars(), showEffects = config.effectIcons() || config.effectTimers();
        if (!showBars && !showEffects) return null;
        if (config.characterCombat() && !hud.combat.visible(1 + Math.max(0, config.combatLinger()))) return null;
        Player player = client.getLocalPlayer();
        LocalPoint location = player == null ? null : player.getLocalLocation();
        if (location == null) return null;

        List<Bar> bars = showBars ? bars() : List.of();
        List<Cell> cells = showEffects ? cells() : List.of();
        if (bars.isEmpty() && cells.isEmpty()) return null;
        int step = HEIGHT + gap();
        int height = bars.isEmpty() ? 0 : HEIGHT + step * (bars.size() - 1);
        Point top = project(player, location, HEAD);
        if (top == null) return null;
        int bottom = bottom(player, location, top.getY(), height);

        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setFont(FontManager.getRunescapeSmallFont());
            int x = top.getX() - WIDTH / 2, y = bottom - height;
            for (Bar bar : bars)
            {
                bar.draw(g, x, y);
                y += step;
            }
            if (!cells.isEmpty()) drawCells(g, cells, player, location, top, bottom, bars.isEmpty());
        }
        finally
        {
            g.dispose();
        }
        return null;
    }

    // At zero, neighbouring cells share one black line.
    private int gap()
    {
        return Math.max(0, config.characterGap()) - 1;
    }

    private Point project(Player player, LocalPoint location, int height)
    {
        int ground = Perspective.getFootprintTileHeight(client, location, player.getWorldView().getPlane(), player.getFootprintSize());
        return Perspective.localToCanvas(client, player.getWorldView().getId(), location.getX(), location.getY(), ground - height);
    }

    private int bottom(Player player, LocalPoint location, int head, int height)
    {
        int model = player.getLogicalHeight() + player.getAnimationHeightOffset();
        Point overhead = project(player, location, model + NATIVE_OFFSET);
        int anchor = overhead == null ? head : overhead.getY();
        // The stack covers the game's hitpoints bar when it shows the same value.
        int reserve = config.characterBars() && config.characterHp() || player.getHealthRatio() < 0 ? 0 : NATIVE_BAR;
        if (player.getOverheadIcon() != null) reserve += NATIVE_ICON;
        if (player.getSkullIcon() != SkullIcon.NONE) reserve += NATIVE_ICON;
        int adjust = config.characterHeight();
        int clear = reserve == 0 ? anchor + NATIVE_BAR / 2 : anchor - reserve - 2;
        if (!config.characterFixed()) return clear - adjust;

        int fixed = head - 2 - adjust;
        // Never cover an overhead prayer or skull. Keep the raised position while
        // they show, so the bars do not follow the icons as the model animates.
        if (liftFor != reserve || liftScale != client.getScale())
        {
            lift = 0;
            liftFor = reserve;
            liftScale = client.getScale();
        }
        int bottom = fixed - lift;
        if (reserve > 0 && bottom > anchor - reserve && bottom - Math.max(height, HEIGHT) < anchor) lift = fixed - clear;
        return fixed - lift;
    }

    private List<Bar> bars()
    {
        List<Bar> bars = new ArrayList<>(4);
        boolean states = config.characterStates();
        if (config.characterHp())
        {
            int sprite = SpriteID.OrbFiller.HITPOINTS;
            Color fallback = new Color(0xb01810);
            if (states && effects.active(Effect.VENOM))
            {
                sprite = SpriteID.OrbFiller.HITPOINTS_VENOM;
                fallback = new Color(0x1e5a2a);
            }
            else if (states && effects.active(Effect.POISON))
            {
                sprite = SpriteID.OrbFiller.HITPOINTS_POISON;
                fallback = new Color(0x2f9a2a);
            }
            else if (states && effects.active(Effect.DISEASE))
            {
                sprite = SpriteID.OrbFiller.HITPOINTS_DISEASE;
                fallback = new Color(0xb08a2a);
            }
            bars.add(skill(Skill.HITPOINTS, colour(sprite, fallback)));
        }
        if (config.characterPrayer())
        {
            boolean on = states && (client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE) != 0
                || client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE_RUINOUS) != 0);
            bars.add(skill(Skill.PRAYER, on ? colour(SpriteID.OrbFiller.PRAYER_ACTIVATED, new Color(0x4aa0b8))
                : colour(SpriteID.OrbFiller.PRAYER, new Color(0x5c4896))));
        }
        if (config.characterRun())
        {
            boolean on = states && client.getVarpValue(VarPlayerID.OPTION_RUN) == 1;
            Color colour = states && effects.active(Effect.STAMINA) ? STAMINA
                : on ? colour(SpriteID.OrbFiller.RUN_ACTIVATED, new Color(0xbe960a))
                : colour(SpriteID.OrbFiller.RUN, new Color(0x8a7434));
            int energy = client.getEnergy();
            bars.add(new Bar(energy / 100, energy / 10000.0, colour, false));
        }
        if (config.characterSpecial())
        {
            boolean on = states && client.getVarpValue(VarPlayerID.SA_ATTACK) == 1;
            int energy = client.getVarpValue(VarPlayerID.SA_ENERGY);
            bars.add(new Bar(energy / 10, energy / 1000.0, on
                ? colour(SpriteID.OrbFiller.SPECIAL_ACTIVATED, new Color(0x5fb44a))
                : colour(SpriteID.OrbFiller.SPECIAL, new Color(0x30829b)), false));
        }
        return bars;
    }

    private Bar skill(Skill skill, Color colour)
    {
        int value = client.getBoostedSkillLevel(skill);
        double fraction = value / (double) Math.max(1, client.getRealSkillLevel(skill));
        return new Bar(value, fraction, colour, fraction <= .25);
    }

    private List<Cell> cells()
    {
        List<Cell> cells = new ArrayList<>();
        for (Effect effect : Effect.values())
        {
            int ticks = effects.remaining(effect);
            if (ticks == StatusEffects.INACTIVE) continue;
            String time = config.effectTimers() && ticks != StatusEffects.UNTIMED ? time(ticks) : null;
            Image icon = !config.effectIcons() ? null
                : effect.item ? items.apply(effects.icon(effect)) : sprite(effects.icon(effect));
            if (icon != null || time != null) cells.add(new Cell(effect, icon, time));
        }
        return cells;
    }

    static String time(int ticks)
    {
        int seconds = (int) Math.ceil(ticks * Constants.GAME_TICK_LENGTH / 1000.0);
        return seconds / 60 + (seconds % 60 < 10 ? ":0" : ":") + seconds % 60;
    }

    private void drawCells(Graphics2D g, List<Cell> cells, Player player, LocalPoint location, Point head,
        int bottom, boolean alone)
    {
        FontMetrics font = g.getFontMetrics();
        int iconWidth = 0, timeWidth = 0, height = 1;
        for (Cell cell : cells)
        {
            if (cell.icon != null) iconWidth = ICON;
            if (cell.time != null) timeWidth = Math.max(timeWidth, font.stringWidth(cell.time) + 6);
            height += cell.height() - 1;
        }
        int width = iconWidth + timeWidth;
        int x, y;
        if (config.effectPosition() == EffectPosition.BARS)
        {
            x = alone ? head.getX() - width / 2 : head.getX() + WIDTH / 2 + 3;
            y = bottom - height;
        }
        else
        {
            // Measure from the tile, so the column stays put while the model moves.
            Point feet = project(player, location, 0), middle = project(player, location, HEAD / 2);
            if (feet == null || middle == null) return;
            int side = Math.max(40, Math.abs(feet.getY() - head.getY()) / 4);
            x = config.effectPosition() == EffectPosition.LEFT ? middle.getX() - side - width : middle.getX() + side;
            y = middle.getY() - height / 2;
        }
        for (Cell cell : cells)
        {
            cell.draw(g, new Rectangle(x, y, width, cell.height()), iconWidth);
            // Neighbouring cells share one black line.
            y += cell.height() - 1;
        }
    }

    private BufferedImage sprite(int id)
    {
        SpritePixels pack = client.getSpriteOverrides().get(id);
        if (pack != null) return packSprites.computeIfAbsent(pack, SpritePixels::toBufferedImage);
        return sprites.computeIfAbsent(id, key ->
        {
            SpritePixels[] data = client.getSprites(client.getIndexSprites(), key, 0);
            return data == null || data.length == 0 || data[0] == null ? null : data[0].toBufferedImage();
        });
    }

    private Color colour(int id, Color fallback)
    {
        BufferedImage sprite = sprite(id);
        return sprite == null ? fallback : colours.computeIfAbsent(sprite, StatusCells::meterColour);
    }

    private static void drawText(Graphics2D g, String text, int x, int baseline, Color colour)
    {
        g.setColor(Color.BLACK);
        g.drawString(text, x - 1, baseline);
        g.drawString(text, x + 1, baseline);
        g.drawString(text, x, baseline - 1);
        g.drawString(text, x, baseline + 1);
        g.setColor(colour);
        g.drawString(text, x, baseline);
    }

    private static final class Bar
    {
        final int value;
        final double fraction;
        final Color colour;
        final boolean low;

        Bar(int value, double fraction, Color colour, boolean low)
        {
            this.value = value;
            this.fraction = fraction;
            this.colour = colour;
            this.low = low;
        }

        void draw(Graphics2D g, int x, int y)
        {
            g.setColor(Color.BLACK);
            g.fillRect(x, y, WIDTH, HEIGHT);
            g.setColor(StatusCells.darken(colour));
            g.fillRect(x + 1, y + 1, StatusCells.level(fraction, WIDTH - 2), HEIGHT - 2);
            String text = Integer.toString(value);
            drawText(g, text, x + (WIDTH - g.getFontMetrics().stringWidth(text) + 1) / 2, y + 11, low ? LOW : GOLD);
        }
    }

    private static final class Cell
    {
        final Effect effect;
        final Image icon;
        final String time;

        Cell(Effect effect, Image icon, String time)
        {
            this.effect = effect;
            this.icon = icon;
            this.time = time;
        }

        int height()
        {
            return icon == null ? HEIGHT : ICON;
        }

        void draw(Graphics2D g, Rectangle r, int iconWidth)
        {
            g.setColor(Color.BLACK);
            // An effect without a timer only needs the space for its icon.
            g.fillRect(r.x, r.y, time == null ? iconWidth : r.width, r.height);
            if (icon != null)
            {
                if (effect == Effect.DISEASE)
                {
                    // The heart is the hitpoints icon, so the cell carries the colour.
                    g.setColor(StatusCells.darken(effect.colour));
                    g.fillRect(r.x + 1, r.y + 1, ICON - 2, ICON - 2);
                }
                drawIcon(g, r.x + 1, r.y + 1);
            }
            if (time != null)
                drawText(g, time, r.x + iconWidth + 3, r.y + r.height / 2 + 5, icon == null ? effect.colour : GOLD);
        }

        private void drawIcon(Graphics2D g, int x, int y)
        {
            int w = icon.getWidth(null), h = icon.getHeight(null), box = ICON - 2;
            if (w <= 0 || h <= 0) return;
            double scale = Math.min(1, Math.min(box / (double) w, box / (double) h));
            int width = (int) Math.round(w * scale), height = (int) Math.round(h * scale);
            Object hint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(icon, x + (box - width) / 2, y + (box - height) / 2, width, height, null);
            if (hint != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
        }
    }
}
