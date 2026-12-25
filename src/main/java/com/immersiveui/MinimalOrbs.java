package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.OrbValues;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.InterfaceID.Orbs;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.Text;

/** Reskin the existing orb widgets, retaining their native buttons and game actions. */
final class MinimalOrbs
{
    private static final int FILL = 32;
    private static final Color GOLD = new Color(0xe1c079);
    private static final Color LOW = new Color(0xee673e);

    private enum Kind
    {
        HP(Orbs.ORB_HEALTH, Orbs.HEALTH_BACKING, Orbs.HEALTHBUTTON, Orbs.HEALTH_TEXT,
            Orbs.HEALTH_INDICATOR, Orbs.ORB_HEALTH_HEART_ICON, Orbs.ORB_HEALTH_EMPTY),
        PRAYER(Orbs.ORB_PRAYER, Orbs.PRAYER_BACKING, Orbs.PRAYERBUTTON, Orbs.PRAYER_TEXT,
            Orbs.PRAYER_INDICATOR, Orbs.PRAYER_ICON, Orbs.ORB_PRAYER_EMPTY),
        RUN(Orbs.ORB_RUNENERGY, Orbs.RUNENERGY_BACKING, Orbs.RUNBUTTON, Orbs.RUNENERGY_TEXT,
            Orbs.RUNENERGY_INDICATOR, Orbs.RUNENERGY_ICON, Orbs.ORB_RUNENERGY_EMPTY),
        SPECIAL(Orbs.ORB_SPECENERGY, Orbs.SPECENERGY_BACKING, Orbs.SPECBUTTON, Orbs.SPECENERGY_TEXT,
            Orbs.SPECENERGY_INDICATOR, Orbs.SPECENERGY_ICON, Orbs.ORB_SPECENERGY_EMPTY);

        final int root, frame, button, text, indicator, icon, empty;

        Kind(int root, int frame, int button, int text, int indicator, int icon, int empty)
        {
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
    private final Map<BufferedImage, BufferedImage> fills = new WeakHashMap<>();
    private OrbDigits digits;
    private int brightness;
    private static final BufferedImage CURVED = disc(34);
    private static final BufferedImage DETACHED = disc(36);

    private static BufferedImage disc(int size)
    {
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++)
                if (Math.hypot(x + .5 - size / 2, y + .5 - size / 2) <= size / 2)
                    result.setRGB(x, y, Color.BLACK.getRGB());
        return result;
    }

    MinimalOrbs(Client client, WidgetChanges changes)
    {
        this.client = client;
        this.changes = changes;
    }

    void clear()
    {
        faces.clear();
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

    void prepare(ImmersiveUIConfig.Layout layout, int percent)
    {
        if (brightness != percent)
        {
            brightness = Math.max(20, Math.min(100, percent));
            fills.clear();
        }
        // The curved OSRS layout has centres just 34 pixels apart.
        int size = layout == ImmersiveUIConfig.Layout.NATIVE ? 34 : 36;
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
            int dx = size / 2 - original.x - original.width / 2;
            int dy = size / 2 - original.y - original.height / 2;
            box.translate(-dx, -dy);
            box.setSize(size, size);
            changes.place(root, box);
            Rectangle target = new Rectangle(0, 0, size, size);
            changes.place(frame, target);
            if (!changes.hidden(button)) changes.place(button, target);
            changes.transparent(frame);
            changes.transparent(text);
            // Keep the game indicators, empty masks and regen anchors together.
            // The opaque disc covers these layers, including at zero energy.
            move(indicator, dx, dy);
            move(icon, dx, dy);
            move(client.getWidget(kind.empty), dx, dy);
            if (kind == Kind.HP)
            {
                move(client.getWidget(Orbs.HEALTH_REGEN), dx, dy);
                move(client.getWidget(Orbs.HEALTH_EXTRAPOISONHALF), dx, dy);
            }
            if (kind == Kind.SPECIAL) move(client.getWidget(Orbs.SPEC_REGEN), dx, dy);
            faces.put(kind.root, face);
        }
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

    private BufferedImage fill(Widget widget)
    {
        BufferedImage source = sprite(widget);
        return source == null ? null : fills.computeIfAbsent(source, key -> shade(key, brightness));
    }

    static BufferedImage shade(BufferedImage source, int percent)
    {
        BufferedImage result = new BufferedImage(FILL, FILL, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < FILL; ++y)
        {
            for (int x = 0; x < FILL; ++x)
            {
                double dx = x + .5 - FILL / 2, dy = y + .5 - FILL / 2;
                if (dx * dx + dy * dy > FILL * FILL / 4) continue;
                int rgb = source.getRGB((2 * x + 1) * source.getWidth() / (2 * FILL),
                    (2 * y + 1) * source.getHeight() / (2 * FILL));
                int r = ((rgb >> 16 & 255) * percent + 50) / 100;
                int g = ((rgb >> 8 & 255) * percent + 50) / 100;
                int b = ((rgb & 255) * percent + 50) / 100;
                result.setRGB(x, y, (rgb & 0xff000000) | r << 16 | g << 8 | b);
            }
        }
        return result;
    }

    private double fraction(Kind kind)
    {
        if (kind == Kind.RUN) return client.getEnergy() / 10000.0;
        if (kind == Kind.SPECIAL) return client.getVarpValue(VarPlayerID.SA_ENERGY) / 1000.0;
        Skill skill = kind == Kind.HP ? Skill.HITPOINTS : Skill.PRAYER;
        return client.getBoostedSkillLevel(skill) / (double) Math.max(1, client.getRealSkillLevel(skill));
    }

    static int level(double fraction)
    {
        if (fraction <= 0) return 0;
        if (fraction >= 1) return FILL;
        return Math.max(1, Math.min(FILL - 1, (int) Math.round(FILL * fraction)));
    }

    private boolean unchanged(Widget part)
    {
        return client.getWidget(part.getId()) == part && !changes.hidden(part);
    }

    void draw(Graphics2D g, OrbValues values)
    {
        if (faces.isEmpty() || MapWidgets.current(client) == null) return;
        Point mouse = values == OrbValues.ON_MOUSEOVER ? client.getMouseCanvasPosition() : null;
        for (Face face : faces.values())
        {
            if (!face.current()) continue;
            Rectangle box = face.root.getBounds();
            if (box.isEmpty()) continue;
            double fraction = fraction(face.kind);
            int x = box.x + box.width / 2, y = box.y + box.height / 2;
            g.drawImage(face.bounds.width == 34 ? CURVED : DETACHED, box.x, box.y, null);
            int top = FILL - level(fraction);
            if (top < FILL)
            {
                drawFill(g, face.fill, x, y, top, FILL);
                if (face.poison != null) drawFill(g, face.poison, x, y, top, FILL / 2);
            }
            // Use the same pixel centres as the disc, excluding the transparent corners.
            boolean show = values == OrbValues.ALWAYS || mouse != null
                && Math.hypot(mouse.getX() + .5 - x, mouse.getY() + .5 - y) <= face.bounds.width / 2;
            int iconY = y - (show ? 5 : 0);
            g.drawImage(face.icon, x - face.icon.getWidth() / 2, iconY - face.icon.getHeight() / 2, null);
            if (!show) continue;
            boolean low = (face.kind == Kind.HP || face.kind == Kind.PRAYER) && fraction <= .25;
            if (digits.draw(g, face.text, x, y + 5, low)) continue;
            g.setFont(FontManager.getRunescapeSmallFont());
            int left = x - g.getFontMetrics().stringWidth(face.text) / 2;
            int baseline = y + 13;
            g.setColor(Color.BLACK);
            g.drawString(face.text, left - 1, baseline);
            g.drawString(face.text, left + 1, baseline);
            g.drawString(face.text, left, baseline - 1);
            g.drawString(face.text, left, baseline + 1);
            g.setColor(low ? LOW : GOLD);
            g.drawString(face.text, left, baseline);
        }
    }

    private static void drawFill(Graphics2D g, BufferedImage image, int x, int y, int top, int width)
    {
        int left = x - FILL / 2;
        g.drawImage(image, left, y - FILL / 2 + top, left + width, y + FILL / 2,
            0, top, width, FILL, null);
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
            fill = fill(indicator);
            poison = extra == null ? null : fill(extra);
            bounds = changes.original(root);
            text = Text.removeTags(label.getText());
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
