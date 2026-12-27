package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.Meter;
import com.immersiveui.ImmersiveUIConfig.OrbStyle;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.InterfaceID.Orbs;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.Text;

/** Draw the orbs as rectangular cells, retaining their native buttons and game actions. */
final class OrbCells
{
    private static final Color GOLD = new Color(0xe1c079);
    private static final Color LOW = new Color(0xee673e);

    private enum Kind
    {
        HP(Meter.HITPOINTS, Orbs.ORB_HEALTH, Orbs.HEALTH_BACKING, Orbs.HEALTHBUTTON, Orbs.HEALTH_TEXT,
            Orbs.HEALTH_INDICATOR, Orbs.ORB_HEALTH_HEART_ICON, Orbs.ORB_HEALTH_EMPTY),
        PRAYER(Meter.PRAYER, Orbs.ORB_PRAYER, Orbs.PRAYER_BACKING, Orbs.PRAYERBUTTON, Orbs.PRAYER_TEXT,
            Orbs.PRAYER_INDICATOR, Orbs.PRAYER_ICON, Orbs.ORB_PRAYER_EMPTY),
        RUN(Meter.RUN, Orbs.ORB_RUNENERGY, Orbs.RUNENERGY_BACKING, Orbs.RUNBUTTON, Orbs.RUNENERGY_TEXT,
            Orbs.RUNENERGY_INDICATOR, Orbs.RUNENERGY_ICON, Orbs.ORB_RUNENERGY_EMPTY),
        SPECIAL(Meter.SPECIAL, Orbs.ORB_SPECENERGY, Orbs.SPECENERGY_BACKING, Orbs.SPECBUTTON, Orbs.SPECENERGY_TEXT,
            Orbs.SPECENERGY_INDICATOR, Orbs.SPECENERGY_ICON, Orbs.ORB_SPECENERGY_EMPTY);

        final Meter meter;
        final int root, frame, button, text, indicator, icon, empty;

        Kind(Meter meter, int root, int frame, int button, int text, int indicator, int icon, int empty)
        {
            this.meter = meter;
            this.root = root;
            this.frame = frame;
            this.button = button;
            this.text = text;
            this.indicator = indicator;
            this.icon = icon;
            this.empty = empty;
        }
    }

    private final Client client;
    private final WidgetChanges changes;
    private final Map<Integer, Face> faces = new HashMap<>();
    private final Map<Integer, BufferedImage> sprites = new HashMap<>();
    // Resource packs replace their sprite objects when they load or change.
    private final Map<SpritePixels, BufferedImage> packSprites = new WeakHashMap<>();
    private final Map<Kind, OrbDigits.Hold> times = new EnumMap<>(Kind.class);
    private OrbDigits digits;
    private int brightness, alpha;
    // Null while the game draws its own orbs.
    private OrbStyle style;

    OrbCells(Client client, WidgetChanges changes)
    {
        this.client = client;
        this.changes = changes;
    }

    void clear()
    {
        style = null;
        faces.clear();
    }

    OrbStyle style()
    {
        return style;
    }

    boolean active(int id)
    {
        return faces.containsKey(id);
    }

    Rectangle bounds(Widget orb)
    {
        Face face = faces.get(orb.getId());
        return face == null ? changes.original(orb) : new Rectangle(face.bounds);
    }

    private boolean buttonAllowsStyle(Kind kind, Widget button)
    {
        // The game hides Cure and Special Attack independently of their visible orbs.
        return button != null && (kind == Kind.HP || kind == Kind.SPECIAL || !changes.hidden(button));
    }

    void prepare(ImmersiveUIConfig.OrbSide side, int percent, int transparency, OrbStyle style)
    {
        this.style = style;
        alpha = StatusCells.alpha(transparency);
        brightness = Math.max(20, Math.min(100, percent));
        Dimension size = StatusCells.size(style, side.column());
        int width = size.width, height = size.height;
        for (Kind kind : Kind.values())
        {
            Widget root = client.getWidget(kind.root);
            if (changes.hidden(root)) continue;
            Widget frame = client.getWidget(kind.frame);
            Widget button = client.getWidget(kind.button);
            Widget text = client.getWidget(kind.text);
            Widget indicator = client.getWidget(kind.indicator);
            Widget icon = client.getWidget(kind.icon);
            if (changes.hidden(frame) || !buttonAllowsStyle(kind, button) || changes.hidden(text)
                || changes.hidden(indicator) || changes.hidden(icon) || text.getText() == null) continue;

            // A missing sprite must leave the entire native control untouched.
            Face face = new Face(kind, root, frame, button, text, icon, indicator);
            if (face.icon == null || face.fill == null || (face.extra != null && face.poison == null)) continue;

            if (digits == null) digits = new OrbDigits(client, GOLD, LOW);
            Rectangle box = face.bounds;
            Rectangle original = changes.original(indicator);
            int dx = width / 2 - original.x - original.width / 2;
            int dy = height / 2 - original.y - original.height / 2;
            box.translate(-dx, -dy);
            box.setSize(width, height);
            changes.place(root, box);
            Rectangle target = new Rectangle(0, 0, width, height);
            changes.place(frame, target);
            if (!changes.hidden(button)) changes.place(button, target);
            changes.transparent(frame);
            changes.transparent(text);
            // Keep the game indicators, empty masks and regen anchors together.
            move(indicator, dx, dy);
            move(icon, dx, dy);
            move(client.getWidget(kind.empty), dx, dy);
            if (kind == Kind.HP)
            {
                move(client.getWidget(Orbs.HEALTH_REGEN), dx, dy);
                move(client.getWidget(Orbs.HEALTH_EXTRAPOISONHALF), dx, dy);
            }
            if (kind == Kind.SPECIAL) move(client.getWidget(Orbs.SPEC_REGEN), dx, dy);
            // A solid stone cell covers the native orb. It would show through any other cell.
            if (style == OrbStyle.BLACK_CELLS || alpha < 255)
            {
                fade(indicator);
                fade(icon);
                fade(client.getWidget(kind.empty));
                if (kind == Kind.HP)
                {
                    fade(client.getWidget(Orbs.HEALTH_REGEN));
                    fade(client.getWidget(Orbs.HEALTH_EXTRAPOISONHALF));
                }
                if (kind == Kind.SPECIAL) fade(client.getWidget(Orbs.SPEC_REGEN));
            }
            faces.put(kind.root, face);
        }
    }

    // A layer does not pass its opacity on to the widgets inside it.
    private void fade(Widget widget)
    {
        if (widget == null) return;
        changes.transparent(widget);
        fade(widget.getStaticChildren());
        fade(widget.getDynamicChildren());
        fade(widget.getNestedChildren());
    }

    private void fade(Widget[] children)
    {
        if (children == null) return;
        for (Widget child : children) fade(child);
    }

    private void move(Widget widget, int dx, int dy)
    {
        if (widget == null) return;
        Rectangle box = changes.original(widget);
        box.translate(dx, dy);
        changes.place(widget, box);
    }

    private BufferedImage sprite(Widget widget)
    {
        int id = widget.getSpriteId();
        if (id < 0) return null;
        SpritePixels pack = client.getWidgetSpriteOverrides().get(widget.getId());
        if (pack == null) pack = client.getSpriteOverrides().get(id);
        if (pack != null) return packSprites.computeIfAbsent(pack, SpritePixels::toBufferedImage);
        return sprites.computeIfAbsent(id, key ->
        {
            SpritePixels[] data = client.getSprites(client.getIndexSprites(), key, 0);
            return data == null || data.length == 0 || data[0] == null ? null : data[0].toBufferedImage();
        });
    }

    private Widget poisonLayer(Kind kind)
    {
        if (kind != Kind.HP) return null;
        Widget extra = client.getWidget(Orbs.HEALTH_EXTRAPOISONHALF_CONTENTS);
        return changes.hidden(extra) ? null : extra;
    }

    private double fraction(Kind kind)
    {
        if (kind == Kind.RUN) return client.getEnergy() / 10000.0;
        if (kind == Kind.SPECIAL) return client.getVarpValue(VarPlayerID.SA_ENERGY) / 1000.0;
        Skill skill = kind == Kind.HP ? Skill.HITPOINTS : Skill.PRAYER;
        return client.getBoostedSkillLevel(skill) / (double) Math.max(1, client.getRealSkillLevel(skill));
    }

    private boolean unchanged(Widget part)
    {
        return client.getWidget(part.getId()) == part && !changes.hidden(part);
    }

    void draw(Graphics2D g, MeterColours colours)
    {
        if (faces.isEmpty() || MapWidgets.current(client) == null) return;
        if (style == OrbStyle.STRIP) drawFrame(g);
        for (Face face : faces.values())
        {
            if (!face.current()) continue;
            Rectangle box = face.root.getBounds();
            if (box.isEmpty()) continue;
            double fraction = fraction(face.kind);
            Color fill = dim(colours.of(face.kind.meter));
            if (style == OrbStyle.STRIP)
                StatusCells.drawStone(g, box, face.icon, fill, fraction, on(face.kind), alpha);
            else StatusCells.drawBlack(g, box, face.icon, fill, fraction, on(face.kind), alpha);
            drawValue(g, face, fraction, StatusCells.valueX(box), StatusCells.valueTop(box));
        }
    }

    private void drawValue(Graphics2D g, Face face, double fraction, int x, int top)
    {
        boolean low = (face.kind == Kind.HP || face.kind == Kind.PRAYER) && fraction <= .25;
        if (digits.draw(g, face.text, x, top, low)) return;
        g.setFont(FontManager.getRunescapeSmallFont());
        int left = x - g.getFontMetrics().stringWidth(face.text) / 2;
        int baseline = top + 8;
        g.setColor(Color.BLACK);
        g.drawString(face.text, left - 1, baseline);
        g.drawString(face.text, left + 1, baseline);
        g.drawString(face.text, left, baseline - 1);
        g.drawString(face.text, left, baseline + 1);
        g.setColor(low ? LOW : GOLD);
        g.drawString(face.text, left, baseline);
    }

    private void drawFrame(Graphics2D g)
    {
        Rectangle group = null;
        List<Rectangle> cells = new ArrayList<>();
        for (Kind kind : Kind.values())
        {
            Widget root = client.getWidget(kind.root);
            if (changes.hidden(root)) continue;
            Face face = faces.get(kind.root);
            // Leave the frame out if a native orb is inside it.
            if (face == null || !face.current())
            {
                group = null;
                break;
            }
            Rectangle cell = root.getBounds();
            cells.add(cell);
            if (group == null) group = new Rectangle(cell);
            else group.add(cell);
        }
        if (group != null && !group.isEmpty()) StatusCells.drawFrame(g, group, cells, alpha);
    }

    private Color dim(Color colour)
    {
        return new Color(colour.getRed() * brightness / 100, colour.getGreen() * brightness / 100,
            colour.getBlue() * brightness / 100, colour.getAlpha());
    }

    private boolean on(Kind kind)
    {
        if (kind == Kind.PRAYER) return client.getVarbitValue(VarbitID.QUICKPRAYER_ACTIVE) == 1;
        if (kind == Kind.RUN) return client.getVarpValue(VarPlayerID.OPTION_RUN) == 1;
        return kind == Kind.SPECIAL && client.getVarpValue(VarPlayerID.SA_ATTACK) == 1;
    }

    private final class Face
    {
        final Kind kind;
        final Widget root, frame, button, label, iconWidget, indicator, extra;
        final int iconId, fillId, poisonId;
        final Rectangle bounds;
        final BufferedImage icon, fill, poison;
        final String text;

        Face(Kind kind, Widget root, Widget frame, Widget button, Widget label, Widget iconWidget, Widget indicator)
        {
            this.kind = kind;
            this.root = root;
            this.frame = frame;
            this.button = button;
            this.label = label;
            this.iconWidget = iconWidget;
            this.indicator = indicator;
            extra = poisonLayer(kind);
            iconId = iconWidget.getSpriteId();
            fillId = indicator.getSpriteId();
            poisonId = extra == null ? -1 : extra.getSpriteId();
            icon = sprite(iconWidget);
            fill = sprite(indicator);
            poison = extra == null ? null : sprite(extra);
            bounds = changes.original(root);
            text = times.computeIfAbsent(kind, key -> new OrbDigits.Hold())
                .show(Text.removeTags(label.getText()), client.getTickCount());
        }

        // Scripts can replace widgets or clear their sprites after layout
        // without changing the hidden flag. Never paint the old artwork.
        boolean current()
        {
            return unchanged(root) && unchanged(frame) && unchanged(label)
                && client.getWidget(kind.button) == button && buttonAllowsStyle(kind, button)
                && unchanged(iconWidget) && unchanged(indicator)
                && iconWidget.getSpriteId() == iconId && indicator.getSpriteId() == fillId
                && poisonLayer(kind) == extra && (extra == null || extra.getSpriteId() == poisonId);
        }
    }
}
