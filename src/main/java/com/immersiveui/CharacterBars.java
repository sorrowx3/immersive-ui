package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.Meter;
import com.immersiveui.ImmersiveUIConfig.PrayerFlick;
import com.immersiveui.StatusEffects.Effect;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.api.SkullIcon;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Bars stacked above the player's own character. */
final class CharacterBars extends Overlay
{
    static final int WIDTH = 54, HEIGHT = 12;
    // The lowest bar that fits a number, and the lowest that fits the larger font.
    private static final int NUMBER = 10, LARGE = 18;
    // Height of a standing character. It does not change with equipment or animations.
    static final int HEAD = 200;
    // The game draws its hitpoints bar this far above the model, with 25 pixels for each icon over it.
    private static final int NATIVE_OFFSET = 15, NATIVE_BAR = 6;
    static final int NATIVE_ICON = 25;
    // Ten seconds, for prayers that go on and off.
    private static final int HOLD = 17;
    private static final Color GOLD = new Color(0xe1c079);
    private static final Color LOW = new Color(0xee673e);
    // The game only turns the run icon orange, and the bars have no icons.
    private static final Color STAMINA = new Color(0xc8691e);

    private final ImmersiveUIPlugin plugin;
    private final Client client;
    private final ImmersiveUIConfig config;
    private final GameHud hud;
    private final StatusEffects effects;
    private final GameSprites sprites;
    private final Map<BufferedImage, Color> colours = new WeakHashMap<>();
    private int lift, liftFor, liftScale;
    // Icons that the panels leave room for, how far they raised the bars, and when they last showed.
    private int heldIcons, heldRaise, heldTick;

    CharacterBars(ImmersiveUIPlugin plugin, Client client, ImmersiveUIConfig config, GameHud hud,
        StatusEffects effects, GameSprites sprites)
    {
        super(plugin);
        this.plugin = plugin;
        this.client = client;
        this.config = config;
        this.hud = hud;
        this.effects = effects;
        this.sprites = sprites;
        // Above the game's own overhead bars, below every interface.
        setLayer(OverlayLayer.UNDER_WIDGETS);
        setPosition(OverlayPosition.DYNAMIC);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (client.getGameState() != GameState.LOGGED_IN || plugin.paused || MapWidgets.current(client) == null) return null;
        if (!shown()) return null;
        Player player = client.getLocalPlayer();
        LocalPoint location = player == null ? null : player.getLocalLocation();
        if (location == null) return null;

        List<Bar> bars = bars();
        if (bars.isEmpty()) return null;
        int width = width(), tall = tall(), step = tall + gap(), height = height(bars.size());
        Point head = project(player, location, HEAD);
        if (head == null) return null;
        int bottom = bottom(player, location, head.getY(), height);

        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setFont(FontManager.getRunescapeSmallFont());
            int x = head.getX() - width / 2, y = bottom - height;
            if (config.characterGlow()) glow(g, bars, x, y, width, tall, step);
            Rectangle covered = config.characterHp() && !config.replaceBars() ? nativeBar(player, location) : null;
            for (int i = 0; i < bars.size(); i++)
            {
                bars.get(i).draw(g, x, y, width, tall, i > 0 && step < tall, covered, config.characterText(), backdrop());
                if (bars.get(i).meter == Meter.PRAYER && flicking()) drawFlick(g, x, y, width, tall);
                y += step;
            }
        }
        finally
        {
            g.dispose();
        }
        return null;
    }

    // Halos first, and only around the bars, so that one bar never tints another.
    private void glow(Graphics2D g, List<Bar> bars, int x, int y, int width, int tall, int step)
    {
        Graphics2D halo = null;
        double position = hud.glow.position(client);
        for (int i = 0; i < bars.size(); i++)
        {
            Bar bar = bars.get(i);
            if (bar.meter == null || !BarGlow.reached(config, bar.meter, bar.value, bar.maximum)) continue;
            if (halo == null)
            {
                halo = (Graphics2D) g.create();
                Rectangle around = new Rectangle(x, y, width, height(bars.size()));
                around.grow(BarGlow.MAX_RADIUS, BarGlow.MAX_RADIUS);
                Area outside = new Area(around);
                for (int j = 0; j < bars.size(); j++) outside.subtract(new Area(new Rectangle(x, y + j * step, width, tall)));
                halo.clip(outside);
            }
            // The fills are too dark to see as a thin halo, so it uses the same hue at full brightness.
            Color fill = bar.colour;
            float[] hue = Color.RGBtoHSB(fill.getRed(), fill.getGreen(), fill.getBlue(), null);
            Color pulse = BarGlow.draw(halo, config, Color.getHSBColor(hue[0], hue[1], 1), position,
                x - 1, y + i * step - 1, width + 2, tall + 2);
            bar.colour = new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), fill.getAlpha() * pulse.getAlpha() / 255);
        }
        if (halo != null) halo.dispose();
    }

    private boolean flicking()
    {
        return config.characterFlick() == PrayerFlick.ALWAYS || config.characterFlick() == PrayerFlick.PRAYING && praying();
    }

    private boolean praying()
    {
        return client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE) != 0
            || client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE_RUINOUS) != 0;
    }

    // Starts at the left edge on each game tick and slows towards both ends, like RuneLite's own prayer flick helper.
    private void drawFlick(Graphics2D g, int x, int y, int width, int tall)
    {
        int line = Math.max(1, tall / NUMBER), travel = width - 2 - line;
        double done = (1 - Math.cos(hud.glow.tick(client) * Math.PI)) / 2;
        g.setColor(config.characterFlickColor());
        g.fillRect(x + 1 + (int) Math.round(done * travel), y + 1, line, tall - 2);
    }

    private boolean shown()
    {
        return config.characterBars()
            && (!config.characterCombat() || hud.combat.visible(1 + Math.max(0, config.combatLinger())));
    }

    private int height(int bars)
    {
        return tall() + (tall() + gap()) * (bars - 1);
    }

    private int width()
    {
        return Math.max(32, Math.min(200, config.characterWidth()));
    }

    // The height of one bar.
    private int tall()
    {
        return Math.max(8, Math.min(40, config.characterBarHeight()));
    }

    // At zero, neighbouring cells share one line.
    private int gap()
    {
        return Math.max(0, config.characterGap()) - 1;
    }

    private Point project(Player player, LocalPoint location, int height)
    {
        return project(client, player, location, height);
    }

    static Point project(Client client, Actor actor, LocalPoint location, int height)
    {
        int ground = Perspective.getFootprintTileHeight(client, location, actor.getWorldView().getPlane(), actor.getFootprintSize());
        return Perspective.localToCanvas(client, actor.getWorldView().getId(), location.getX(), location.getY(), ground - height);
    }

    /** The middle of the game's own hitpoints bar. */
    static Point overhead(Client client, Actor actor, LocalPoint location)
    {
        return project(client, actor, location, actor.getLogicalHeight() + actor.getAnimationHeightOffset() + NATIVE_OFFSET);
    }

    /** Whether the stack above the player includes hitpoints right now. */
    boolean showsHitpoints()
    {
        return shown() && config.characterHp();
    }

    /** The highest point of the stack above the player and the game's icons over it, or null while it is hidden. */
    Integer top()
    {
        int bars = count();
        Player player = client.getLocalPlayer();
        LocalPoint location = player == null ? null : player.getLocalLocation();
        Point head = bars == 0 || location == null || !shown() ? null : project(player, location, HEAD);
        if (head == null) return null;
        int height = height(bars), top = bottom(player, location, head.getY(), height) - height;
        Point overhead = overhead(client, player, location);
        // Icons are above the bars, or below them where they would overlap.
        return icons(player) == 0 || overhead == null ? top
            : Math.min(top, overhead.getY() - NATIVE_BAR - icons(player) * NATIVE_ICON);
    }

    /** Just above the player's head, bars and icons. It ignores the model, combat and prayers that go on and off. */
    Integer clear(Player player, LocalPoint location)
    {
        int icons = icons(player), tick = client.getTickCount();
        if (icons >= heldIcons || tick < heldTick || tick - heldTick > HOLD)
        {
            heldIcons = icons;
            heldRaise = 0;
            heldTick = tick;
        }
        Point head = project(player, location, HEAD), overhead = project(player, location, HEAD + NATIVE_OFFSET);
        if (head == null || overhead == null) return null;
        int clear = overhead.getY() - NATIVE_BAR - heldIcons * NATIVE_ICON, bars = config.characterBars() ? count() : 0;
        if (bars == 0) return clear;
        // Bars move above the icons where they would overlap.
        int height = height(bars), stack = Math.min(head.getY() - 2 - config.characterHeight(), heldIcons == 0 ? Integer.MAX_VALUE : clear - 2);
        clear = Math.min(clear, stack - height);
        // A tall model can raise the bars further.
        Integer top = top();
        if (top != null) heldRaise = Math.max(heldRaise, clear - top);
        return clear - heldRaise;
    }

    private int count()
    {
        return (config.characterHp() ? 1 : 0) + (config.characterPrayer() ? 1 : 0) + (config.characterRun() ? 1 : 0)
            + (config.characterSpecial() ? 1 : 0);
    }

    /** How many icons the game shows above this player's hitpoints bar. */
    static int icons(Player player)
    {
        return (player.getOverheadIcon() == null ? 0 : 1) + (player.getSkullIcon() == SkullIcon.NONE ? 0 : 1);
    }

    // Where the game draws its own hitpoints bar, or null while it shows none.
    private Rectangle nativeBar(Player player, LocalPoint location)
    {
        if (player.getHealthRatio() < 0) return null;
        Point centre = overhead(client, player, location);
        return centre == null ? null : new Rectangle(centre.getX() - 16, centre.getY() - 4, 32, 8);
    }

    private int bottom(Player player, LocalPoint location, int head, int height)
    {
        Point overhead = overhead(client, player, location);
        int anchor = overhead == null ? head : overhead.getY();
        // The stack covers the game's hitpoints bar when it shows the same value.
        int reserve = config.characterHp() || player.getHealthRatio() < 0 ? 0 : NATIVE_BAR;
        reserve += icons(player) * NATIVE_ICON;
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
        if (reserve > 0 && bottom > anchor - reserve && bottom - height < anchor) lift = fixed - clear;
        return fixed - lift;
    }

    private List<Bar> bars()
    {
        List<Bar> bars = new ArrayList<>(4);
        boolean states = config.characterStates();
        if (config.characterHp())
        {
            int sprite = -1;
            Color fallback = null;
            if (states && effects.active(Effect.VENOM))
            {
                sprite = SpriteID.OrbFiller.HITPOINTS_VENOM;
                fallback = new Color(0x1c4530);
            }
            else if (states && effects.active(Effect.POISON))
            {
                sprite = SpriteID.OrbFiller.HITPOINTS_POISON;
                fallback = new Color(0x13aa00);
            }
            else if (states && effects.active(Effect.DISEASE))
            {
                sprite = SpriteID.OrbFiller.HITPOINTS_DISEASE;
                fallback = new Color(0xc5b54f);
            }
            bars.add(skill(Skill.HITPOINTS, Meter.HITPOINTS, fallback == null ? hitpointsColour() : colour(sprite, fallback)));
        }
        if (config.characterPrayer())
        {
            boolean on = states && praying();
            bars.add(skill(Skill.PRAYER, Meter.PRAYER, on ? colour(SpriteID.OrbFiller.PRAYER_ACTIVATED, new Color(0x6a69a5))
                : colour(config.characterPrayerColor(), SpriteID.OrbFiller.PRAYER, new Color(0x3b2b58))));
        }
        if (config.characterRun())
        {
            boolean on = states && client.getVarpValue(VarPlayerID.OPTION_RUN) == 1;
            Color colour = states && effects.stamina() ? STAMINA
                : on ? colour(SpriteID.OrbFiller.RUN_ACTIVATED, new Color(0xd2aa00))
                : colour(config.characterRunColor(), SpriteID.OrbFiller.RUN, new Color(0x919185));
            int energy = client.getEnergy();
            bars.add(new Bar(null, energy / 100, 100, energy / 10000.0, colour, false));
        }
        if (config.characterSpecial())
        {
            boolean on = states && client.getVarpValue(VarPlayerID.SA_ATTACK) == 1;
            int energy = client.getVarpValue(VarPlayerID.SA_ENERGY);
            bars.add(new Bar(null, energy / 10, 100, energy / 1000.0, on
                ? colour(SpriteID.OrbFiller.SPECIAL_ACTIVATED, new Color(0x97a5a9))
                : colour(config.characterSpecialColor(), SpriteID.OrbFiller.SPECIAL, new Color(0x279cb9)), false));
        }
        return bars;
    }

    private Bar skill(Skill skill, Meter meter, Color colour)
    {
        int value = client.getBoostedSkillLevel(skill), maximum = Math.max(1, client.getRealSkillLevel(skill));
        double fraction = value / (double) maximum;
        return new Bar(meter, value, maximum, fraction, colour, fraction <= .25);
    }

    Color hitpointsColour()
    {
        return colour(config.characterHpColor(), SpriteID.OrbFiller.HITPOINTS, new Color(0x980502));
    }

    /** How solid the background of every bar is. */
    int backdrop()
    {
        return StatusCells.alpha(config.characterTransparency());
    }

    private Color colour(Color chosen, int id, Color fallback)
    {
        return chosen == null ? colour(id, fallback) : chosen;
    }

    // The fallbacks are the colours of the game's own orbs.
    private Color colour(int id, Color fallback)
    {
        BufferedImage sprite = sprites.get(id);
        return sprite == null ? fallback : colours.computeIfAbsent(sprite, StatusCells::meterColour);
    }

    static void drawText(Graphics2D g, String text, int x, int baseline, Color colour)
    {
        g.setColor(Color.BLACK);
        g.drawString(text, x - 1, baseline);
        g.drawString(text, x + 1, baseline);
        g.drawString(text, x, baseline - 1);
        g.drawString(text, x, baseline + 1);
        g.setColor(colour);
        g.drawString(text, x, baseline);
    }

    static void drawBar(Graphics2D g, int x, int y, int width, int height, double fraction, Color colour, String text, boolean low,
        boolean joined, int backdrop)
    {
        StatusCells.drawBackdrop(g, x, y, width, height, joined, backdrop);
        g.setColor(colour);
        g.fillRect(x + 1, y + 1, StatusCells.level(fraction, width - 2), height - 2);
        if (text == null || height < NUMBER) return;
        boolean large = height >= LARGE;
        // Digits stand on a line three pixels above the baseline of either font.
        int digit = large ? 10 : 8, baseline = y + (height - digit) / 2 + digit + 2;
        g.setFont(large ? FontManager.getRunescapeFont() : FontManager.getRunescapeSmallFont());
        drawText(g, text, x + (width - g.getFontMetrics().stringWidth(text) + 1) / 2, baseline, low ? LOW : GOLD);
    }

    private static final class Bar
    {
        // Set for the bars that can glow.
        final Meter meter;
        final int value, maximum;
        final double fraction;
        Color colour;
        final boolean low;

        Bar(Meter meter, int value, int maximum, double fraction, Color colour, boolean low)
        {
            this.meter = meter;
            this.maximum = maximum;
            this.value = value;
            this.fraction = fraction;
            this.colour = colour;
            this.low = low;
        }

        void draw(Graphics2D g, int x, int y, int width, int height, boolean joined, Rectangle covered, boolean number, int backdrop)
        {
            // Hide the game's own bar, which would show through.
            int shared = joined ? 1 : 0;
            Rectangle cell = new Rectangle(x, y + shared, width, height - shared);
            if (covered != null && covered.intersects(cell))
            {
                g.setColor(StatusCells.STONE);
                g.fill(covered.intersection(cell));
            }
            drawBar(g, x, y, width, height, fraction, colour, number ? Integer.toString(value) : null, low, joined, backdrop);
        }
    }
}
