package com.immersiveui;

import com.immersiveui.MenuTabs.Row;
import com.immersiveui.ImmersiveUIConfig.TabLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID.Chatbox;
import net.runelite.api.gameval.InterfaceID.ToplevelPreEoc;
import net.runelite.api.widgets.Widget;

/** Stack the real buttons and their artwork in Resizable Modern, leaving panel contents in place. */
final class VerticalTabs
{
    private final Client client;
    private final WidgetChanges visibility;
    private final WidgetChanges geometry = new WidgetChanges();
    private final List<Button> buttons = new ArrayList<>(14);
    private final Rectangle[] groups = {new Rectangle(), new Rectangle()};
    private final Widget[] layers = new Widget[2];
    private final Rectangle[] placed = new Rectangle[2];
    final FreeGroupOverlay.Placement combatTabs = new FreeGroupOverlay.Placement(false);
    final FreeGroupOverlay.Placement socialTabs = new FreeGroupOverlay.Placement(false);
    private boolean right, free;
    private int width;
    // Artwork around the orb widgets that the tabs should also clear.
    int orbBorder;

    VerticalTabs(Client client, WidgetChanges visibility)
    {
        this.client = client;
        this.visibility = visibility;
    }

    boolean active() { return !buttons.isEmpty(); }

    void clear()
    {
        if (active()) geometry.restore();
        combatTabs.clear();
        socialTabs.clear();
        placed[0] = placed[1] = null;
        buttons.clear();
        layers[0] = layers[1] = null;
    }

    // Each row has its own root, which RuneLite lets the player drag.
    void overlayBounds(boolean before)
    {
        if (!active()) return;
        for (int i = 0; i < layers.length; i++)
        {
            Widget root = layers[i];
            if (root == null || groups[i].height == 0) continue;
            if (before && placed[i] == null)
            {
                placed[i] = new Rectangle(root.getRelativeX(), root.getRelativeY(), root.getWidth(), root.getHeight());
                geometry.place(root, geometry.sampleGeometry(root));
            }
            else if (!before && placed[i] != null)
            {
                // Capture native drag changes for the next tick and for shutdown.
                geometry.sampleGeometry(root);
                geometry.place(root, placed[i]);
                placed[i] = null;
            }
        }
    }

    void prepare(Row top, Row bottom, boolean[] hidden, ImmersiveUIConfig config)
    {
        right = config.tabLayout() == TabLayout.VERTICAL_RIGHT;
        free = config.tabLayout() == TabLayout.FREE_MOVEMENT;
        width = 0;
        measure(top, 0, hidden, config.closeTabGaps());
        measure(bottom, 1, hidden, config.closeTabGaps());
        // Keep native rows if even a single group cannot fit at its native size.
        if (Math.max(groups[0].height, groups[1].height) > client.getCanvasHeight()
            || width * 2 > client.getCanvasWidth()) buttons.clear();
    }

    private void measure(Row row, int group, boolean[] hidden, boolean compact)
    {
        layers[group] = client.getWidget(row.container);
        Rectangle box = groups[group];
        box.setBounds(0, 0, 0, 0);
        int start = buttons.size();
        for (int i = 0; i < row.count(); i++)
        {
            Widget stone = client.getWidget(row.stone + i);
            if (stone == null || stone.getWidth() <= 0 || stone.getHeight() <= 0) continue;
            boolean skip = hidden[row.slot(7 * group, i)];
            if (skip && compact) continue;
            if (!skip) buttons.add(new Button(stone, client.getWidget(row.icon + i), group, box.height));
            box.height += stone.getHeight();
            width = Math.max(width, stone.getWidth());
        }
        if (buttons.size() == start) box.height = 0;
    }

    void position()
    {
        if (!active()) return;
        geometry.begin();
        int cw = client.getCanvasWidth(), ch = client.getCanvasHeight();
        int available = ch;
        if (!right)
        {
            Widget chat = client.getWidget(Chatbox.CHATAREA);
            if (!visibility.hidden(chat))
            {
                Rectangle area = bounds(chat);
                if (area.x < width * 2 && area.y >= Math.max(groups[0].height, groups[1].height))
                    available = Math.min(ch, area.y);
            }
        }
        boolean wrap = free || groups[0].height + groups[1].height > available;
        int height = wrap ? Math.max(groups[0].height, groups[1].height) : groups[0].height + groups[1].height;
        int edge = right ? rightEdge(cw, height) : 0;
        int x = right ? Math.max(0, edge - width) : 0;
        groups[0].setBounds(x, 0, width, groups[0].height);
        groups[1].setBounds(wrap ? x + (right ? -width : width) : x,
            wrap ? 0 : groups[0].height, width, groups[1].height);
        if (free)
        {
            if (groups[0].height > 0) combatTabs.place(groups[0], cw, ch);
            if (groups[1].height > 0) socialTabs.place(groups[1], cw, ch);
        }
        positionRows();
        Widget lastParent = null;
        for (Button button : buttons)
        {
            Rectangle box = groups[button.group];
            Widget stone = button.stone;
            Widget parent = stone.getParent();
            if (parent != null && parent != lastParent && parent != layers[button.group]) move(parent, box);
            lastParent = parent;
            Rectangle target = new Rectangle(box.x + (width - stone.getWidth()) / 2, box.y + button.y,
                stone.getWidth(), stone.getHeight());
            move(stone, target);
            if (button.icon != null && button.icon.getParent() != stone)
            {
                target.x += button.dx;
                target.y += button.dy;
                target.setSize(button.icon.getWidth(), button.icon.getHeight());
                move(button.icon, target);
            }
        }
        geometry.finish();
    }

    private int rightEdge(int canvas, int height)
    {
        int edge = canvas;
        Widget side = client.getWidget(ToplevelPreEoc.SIDE_CONTAINER);
        if (!visibility.hidden(side)) edge = avoid(edge, height, bounds(side));
        Widget map = client.getWidget(ToplevelPreEoc.MINIMAP);
        if (!visibility.hidden(map)) edge = avoid(edge, height, bounds(map));
        // The native orbs extend past the left edge of the map. Check them
        // individually since detached orbs can be anywhere on the canvas.
        for (int id : OrbLayout.IDS.values())
        {
            Widget orb = client.getWidget(id);
            if (visibility.hidden(orb)) continue;
            Rectangle box = bounds(orb);
            box.grow(orbBorder, orbBorder);
            edge = avoid(edge, height, box);
        }
        return Math.max(width * 2, edge);
    }

    private int avoid(int edge, int height, Rectangle obstacle)
    {
        return obstacle.y < height && obstacle.x + obstacle.width > edge - width * 2
            ? Math.min(edge, obstacle.x) : edge;
    }

    private void positionRows()
    {
        for (int i = 0; i < layers.length; i++)
        {
            if (groups[i].height > 0 && layers[i] != null) move(layers[i], groups[i]);
        }
    }

    private static Rectangle bounds(Widget widget)
    {
        Point p = OrbLayout.origin(widget);
        return new Rectangle(p.x, p.y, widget.getWidth(), widget.getHeight());
    }

    private void move(Widget widget, Rectangle canvas)
    {
        Point parent = OrbLayout.origin(widget.getParent());
        geometry.place(widget, new Rectangle(canvas.x - parent.x, canvas.y - parent.y, canvas.width, canvas.height));
    }

    private static final class Button
    {
        final Widget stone, icon;
        final int group, y, dx, dy;

        Button(Widget stone, Widget icon, int group, int y)
        {
            this.stone = stone;
            this.icon = icon;
            this.group = group;
            this.y = y;
            dx = icon == null ? 0 : icon.getRelativeX() - stone.getRelativeX();
            dy = icon == null ? 0 : icon.getRelativeY() - stone.getRelativeY();
        }
    }
}
