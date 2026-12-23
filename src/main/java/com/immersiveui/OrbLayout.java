package com.immersiveui;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InterfaceID.Orbs;
import net.runelite.api.widgets.Widget;

/** Keep native hit targets, numbers, menus and sprite replacements together. */
final class OrbLayout
{
    static final Map<String, Integer> IDS = Map.of(
        "hp", Orbs.ORB_HEALTH, "prayer", Orbs.ORB_PRAYER,
        "run", Orbs.ORB_RUNENERGY, "spec", Orbs.ORB_SPECENERGY);

    private final Client client;
    private final ImmersiveUIConfig config;
    private final WidgetChanges changes;
    private final VerticalTabs tabs;
    final MinimalOrbs minimal;
    final FreeGroupOverlay.Placement freeGroup = new FreeGroupOverlay.Placement(true, this::visibleOrbs);
    private String lastOrder;
    private List<String> order;
    private Widget activeMap;
    private Rectangle expandedMap;
    private Rectangle nativeMap;
    private Rectangle group;
    private Point manual;
    private Point panelOffset;

    OrbLayout(Client client, ImmersiveUIConfig config, WidgetChanges changes, VerticalTabs tabs)
    {
        this.client = client;
        this.config = config;
        this.changes = changes;
        this.tabs = tabs;
        minimal = new MinimalOrbs(client, changes);
    }

    void clear()
    {
        minimal.clear();
        activeMap = null;
        group = null;
        freeGroup.clear();
    }

    boolean freeMovement()
    {
        return config.anchor() == ImmersiveUIConfig.Anchor.FREE_MOVEMENT;
    }

    Rectangle groupBounds()
    {
        return group == null ? null : new Rectangle(group);
    }

    void setManualLocation(Point location)
    {
        manual = location;
        panelOffset = null;
    }

    void setPanelOffset(Point offset)
    {
        manual = null;
        panelOffset = offset;
    }

    boolean followsPanel()
    {
        return config.anchor() == ImmersiveUIConfig.Anchor.SIDE_PANEL;
    }

    Point panelAnchor(Rectangle box)
    {
        Widget side = client.getWidget(client.getTopLevelInterfaceId() == InterfaceID.TOPLEVEL_PRE_EOC
            ? InterfaceID.ToplevelPreEoc.SIDE_BACKGROUND : InterfaceID.ToplevelOsrsStretch.SIDE_MENU);
        if (side == null || side.getWidth() <= 0) return null;
        Rectangle panel = tabs.classicPanel();
        Point anchor = panel == null ? origin(side) : panel.getLocation();
        int width = panel == null ? side.getWidth() : panel.width;
        anchor.translate((width - box.width) / 2 + config.offsetX(), -box.height - config.offsetY());
        return anchor;
    }

    // Only the game renderer and hit testing need the expanded clipping bounds.
    // Give RuneLite's native minimap overlay the real map rectangle during
    // overlay layout so its Alt-drag target never includes the detached orbs.
    void beforeMapLayout()
    {
        if (activeMap != null)
        {
            changes.place(activeMap, changes.sampleGeometry(activeMap));
        }
    }

    void afterMapLayout()
    {
        if (activeMap == null) return;
        Rectangle current = changes.sampleGeometry(activeMap);
        if (current.equals(nativeMap))
        {
            changes.place(activeMap, expandedMap);
        }
        else
        {
            // Native minimap drag or reset. Relocate its children in this frame.
            position(activeMap);
        }
    }

    // Use the live canvas rectangles for the Alt outline. RuneLite can resolve a
    // new drag or snap position after the game has already drawn these widgets.
    private Rectangle visibleOrbs()
    {
        Rectangle visible = null;
        for (int id : IDS.values())
        {
            Widget orb = client.getWidget(id);
            if (changes.hidden(orb)) continue;
            Rectangle bounds = orb.getBounds();
            if (bounds == null || bounds.isEmpty()) continue;
            if (visible == null) visible = new Rectangle(bounds);
            else visible.add(bounds);
        }
        return visible;
    }

    private Point mapAnchor(List<Widget> path, Rectangle box)
    {
        Widget map = path.get(path.size() - 1);
        Point point = origin(map.getParent());
        Rectangle bounds = changes.original(map);
        if (config.layout() != ImmersiveUIConfig.Layout.NATIVE)
        {
            point.translate(bounds.x + (bounds.width - box.width) / 2 + config.offsetX(),
                bounds.y + bounds.height + config.offsetY());
            return point;
        }

        // The curved slots are local to the orb root. Use the original ancestor
        // rectangles so expanding their clipping area never shifts the next frame.
        for (Widget layer : path)
        {
            Rectangle local = changes.original(layer);
            point.translate(local.x - layer.getScrollX(), local.y - layer.getScrollY());
        }
        point.translate(box.x, box.y);
        return point;
    }

    void position(Widget map)
    {
        Widget root = client.getWidget(Orbs.UNIVERSE);
        if (map == null || changes.hidden(root)) return;
        if (!config.order().equals(lastOrder))
        {
            lastOrder = config.order();
            order = HudMath.order(lastOrder);
        }

        int count = 0;
        int width = 0;
        int height = 0;
        List<Widget> slots = new ArrayList<>(4);
        for (String name : order)
        {
            Widget w = client.getWidget(IDS.get(name));
            if (!changes.hidden(w))
            {
                Rectangle size = minimal.bounds(w);
                width = Math.max(width, size.width);
                height = Math.max(height, size.height);
                slots.add(w);
                count++;
            }
            else if (config.keepSlots() && config.layout() != ImmersiveUIConfig.Layout.NATIVE)
            {
                slots.add(null);
            }
        }
        if (count == 0) return;

        int cw = client.getCanvasWidth();
        int ch = client.getCanvasHeight();
        List<Rectangle> targets = new ArrayList<>();
        Rectangle needed = null;
        for (int i = 0; i < slots.size(); i++)
        {
            Rectangle cell;
            if (config.layout() == ImmersiveUIConfig.Layout.NATIVE)
            {
                // Native + Free movement preserves the game's curved arrangement.
                cell = minimal.bounds(slots.get(i));
            }
            else
            {
                Point p = HudMath.slot(config.layout(), i, slots.size(), width, height, config.gap());
                cell = new Rectangle(p.x, p.y, width, height);
            }
            targets.add(cell);
            if (needed == null) needed = new Rectangle(cell);
            else needed.add(cell);
        }

        // The client clips children at every ancestor. Enlarge just the path
        // from the map to the orbs, keeping other branches in canvas coordinates.
        List<Widget> path = new ArrayList<>();
        for (Widget w = root; w != null && path.size() < 6; w = w.getParent())
        {
            // Expanding a blocking ancestor would also block the gap to the map.
            // The game owns click protection. Retry the saved layout next tick.
            if (w.getNoClickThrough()) return;
            path.add(w);
            if (w == map) break;
        }
        if (path.get(path.size() - 1) != map) return;

        Point start = needed.getLocation();
        needed.setLocation(mapAnchor(path, needed));
        if (freeMovement())
        {
            freeGroup.place(needed, cw, ch);
        }
        else
        {
            if (followsPanel())
            {
                Point panel = panelAnchor(needed);
                if (manual != null) needed.setLocation(manual);
                else if (panel != null)
                {
                    needed.setLocation(panel);
                    if (panelOffset != null) needed.translate(panelOffset.x, panelOffset.y);
                }
            }
            needed.setLocation(HudMath.fit(needed.x, needed.width, cw), HudMath.fit(needed.y, needed.height, ch));
            group = needed;
        }
        for (Rectangle cell : targets) cell.translate(needed.x - start.x, needed.y - start.y);
        activeMap = map;
        nativeMap = changes.original(map);
        Point parent = origin(map.getParent());
        Point oldParent = new Point(parent);
        for (int i = path.size() - 1; i >= 0; i--)
        {
            Widget layer = path.get(i);
            Rectangle old = changes.original(layer);
            old.translate(oldParent.x, oldParent.y);
            oldParent = old.getLocation();
            Rectangle expanded = old.union(needed);
            Rectangle local = new Rectangle(expanded);
            local.translate(-parent.x, -parent.y);
            if (layer == map) expandedMap = local;
            changes.place(layer, local);

            Widget next = i > 0 ? path.get(i - 1) : null;
            int dx = old.x - expanded.x;
            int dy = old.y - expanded.y;
            offsetOthers(layer.getStaticChildren(), next, dx, dy);
            offsetOthers(layer.getDynamicChildren(), next, dx, dy);
            offsetOthers(layer.getNestedChildren(), next, dx, dy);
            parent = expanded.getLocation();
        }

        for (int i = 0; i < slots.size(); i++)
        {
            Widget orb = slots.get(i);
            if (orb == null) continue;
            Rectangle target = targets.get(i);
            Rectangle r = minimal.bounds(orb);
            r.x = target.x - parent.x + (target.width - r.width) / 2;
            r.y = target.y - parent.y + (target.height - r.height) / 2;
            changes.place(orb, r);
        }
    }

    private void offsetOthers(Widget[] children, Widget next, int dx, int dy)
    {
        if (children == null) return;
        for (Widget child : children)
        {
            if (child == null || child == next || IDS.containsValue(child.getId())) continue;
            Rectangle r = changes.original(child);
            r.translate(dx, dy);
            changes.place(child, r);
        }
    }

    static Point origin(Widget w)
    {
        Point p = new Point();
        for (int depth = 0; w != null && depth < 16; depth++, w = w.getParent())
        {
            p.translate(w.getRelativeX() - w.getScrollX(), w.getRelativeY() - w.getScrollY());
        }
        return p;
    }
}
