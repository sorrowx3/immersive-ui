package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.OrbSide;
import com.immersiveui.ImmersiveUIConfig.OrbStyle;
import com.immersiveui.ImmersiveUIConfig.PanelSide;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InterfaceID.Orbs;
import net.runelite.api.gameval.InterfaceID.ToplevelOsrsStretch;
import net.runelite.api.gameval.InterfaceID.ToplevelPreEoc;
import net.runelite.api.widgets.Widget;

/** Keep native hit targets, numbers, menus and sprite replacements together. */
final class OrbLayout
{
    static final Map<String, Integer> IDS = Map.of(
        "hp", Orbs.ORB_HEALTH, "prayer", Orbs.ORB_PRAYER,
        "run", Orbs.ORB_RUNENERGY, "spec", Orbs.ORB_SPECENERGY);

    // Space between the orbs and the minimap, or between Native orbs and the side panel.
    private static final int MARGIN = 12;
    // Height of the tab row above the inventory in Resizable Classic.
    private static final int CLASSIC_TABS = 37;
    // Space between the edge of Classic's tab rows and its inventory artwork.
    private static final int CLASSIC_INSET = 3;

    private final Client client;
    private final ImmersiveUIConfig config;
    private final WidgetChanges changes;
    private final MenuTabs menuTabs;
    private final VerticalTabs tabs;
    final OrbCells cells;
    final FreeGroupOverlay.Placement freeGroup = new FreeGroupOverlay.Placement(true, this::visibleOrbs);
    private String lastOrder;
    private Rectangle reserved, reservedSide;
    private List<String> order;
    private Widget activeMap;
    private Rectangle expandedMap;
    private Rectangle nativeMap;
    private Rectangle group;
    private Point manual;
    private Point panelOffset;

    OrbLayout(Client client, ImmersiveUIConfig config, WidgetChanges changes, MenuTabs menuTabs)
    {
        this.client = client;
        this.config = config;
        this.changes = changes;
        this.menuTabs = menuTabs;
        tabs = menuTabs.vertical;
        cells = new OrbCells(client, changes);
    }

    void clear()
    {
        cells.clear();
        tabs.orbBorder = 0;
        activeMap = null;
        group = null;
        freeGroup.clear();
    }

    // The curved game slots are closer together than rectangular cells.
    OrbSide side()
    {
        if (cells.style() == null || config.orbSide() != OrbSide.NATIVE) return config.orbSide();
        return followsPanel() ? OrbSide.ABOVE : OrbSide.BELOW;
    }

    void prepare(Widget map)
    {
        // Without a movable path the orbs stay in their curved slots, where
        // cells do not fit. They return with the saved layout.
        if (config.orbStyle() == OrbStyle.NATIVE || path(map) == null) return;
        cells.prepare(config.orbSide(), config.orbBrightness(), config.orbTransparency(), config.orbStyle());
        tabs.orbBorder = border();
    }

    private int cellGap()
    {
        if (cells.style() == null) return config.gap();
        return cells.style() == OrbStyle.STRIP ? 0 : 1;
    }

    // Cells touch each other, so the gap setting separates them from the panel.
    private int panelGap()
    {
        return cells.style() == null ? MARGIN : config.gap();
    }

    private int border()
    {
        return cells.style() == OrbStyle.STRIP ? StatusCells.BORDER : 0;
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

    /** The side panel on the canvas, even while it is closed. Classic includes its tab rows. */
    Rectangle sidePanel()
    {
        return sidePanel(true);
    }

    /** The border that a column beside the side panel lines up with. */
    Rectangle columnBorder()
    {
        Rectangle panel = sidePanel();
        // Classic's tab rows stick out above, below and to the sides of the inventory.
        if (panel != null && client.getTopLevelInterfaceId() != InterfaceID.TOPLEVEL_PRE_EOC) panel.grow(-CLASSIC_INSET, -CLASSIC_TABS);
        return panel;
    }

    private Rectangle sidePanel(boolean outer)
    {
        boolean modern = client.getTopLevelInterfaceId() == InterfaceID.TOPLEVEL_PRE_EOC;
        Widget side = client.getWidget(modern ? ToplevelPreEoc.SIDE_BACKGROUND : ToplevelOsrsStretch.SIDE_MENU);
        if (side == null || side.getWidth() <= 0) return null;
        if (modern && outer) side = PanelBars.panelFrame(side);
        Rectangle panel = tabs.classicPanel();
        return panel != null ? new Rectangle(panel)
            : new Rectangle(origin(side), new Dimension(side.getWidth(), side.getHeight()));
    }

    Point panelAnchor(Rectangle box)
    {
        boolean modern = client.getTopLevelInterfaceId() == InterfaceID.TOPLEVEL_PRE_EOC;
        // Cells line up with the outer frame. Orbs keep their distance from the background.
        Rectangle panel = sidePanel(cells.style() != null);
        if (panel == null) return null;
        // Classic insets the inventory's side artwork from the wider tab rows.
        if (side().column() && !modern) panel.grow(cells.style() == null ? 0 : -CLASSIC_INSET, -CLASSIC_TABS);
        // Modern's tab rows are outside the panel. Vertical tabs move around the orbs instead.
        List<Rectangle> rows = modern && !tabs.active() ? menuTabs.visible(true) : List.of();
        return beside(panel, box, side().or(PanelSide.ABOVE), panelGap(), rows);
    }

    // The same places as the buff and debuff panels, except that rows are centred.
    private Point beside(Rectangle target, Rectangle box, PanelSide side, int gap, List<Rectangle> obstacles)
    {
        Rectangle place = EffectPanels.beside(target, box.getSize(), side, gap, obstacles,
            client.getCanvasWidth(), client.getCanvasHeight());
        if (!side().column()) place.x = target.x + (target.width - box.width) / 2;
        return place.getLocation();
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
    /** The orbs beside the side panel. They keep their place while they are hidden for now, such as outside combat. */
    Rectangle reservedOrbs()
    {
        Rectangle visible = visibleOrbs(), side = followsPanel() ? sidePanel() : null;
        if (side == null)
        {
            forgetOrbs();
            return visible;
        }
        if (visible != null)
        {
            reserved = visible;
            reservedSide = side;
        }
        else if (reserved != null && !side.getSize().equals(reservedSide.getSize())) forgetOrbs();
        if (reserved == null) return null;
        Rectangle place = new Rectangle(reserved);
        place.translate(side.x - reservedSide.x, side.y - reservedSide.y);
        return place;
    }

    void forgetOrbs()
    {
        reserved = reservedSide = null;
    }

    Rectangle visibleOrbs()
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
        if (visible != null) visible.grow(border(), border());
        return visible;
    }

    private Point mapAnchor(List<Widget> path, Rectangle box)
    {
        Widget map = path.get(path.size() - 1);
        Point point = origin(map.getParent());
        Rectangle bounds = changes.original(map);
        if (side() != OrbSide.NATIVE)
        {
            bounds.translate(point.x, point.y);
            return beside(bounds, box, freeMovement() ? PanelSide.BELOW : side().or(PanelSide.BELOW), MARGIN, List.of());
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

        int width = 0;
        int height = 0;
        List<Widget> slots = new ArrayList<>(4);
        for (String name : order)
        {
            Widget w = client.getWidget(IDS.get(name));
            if (!changes.hidden(w))
            {
                Rectangle size = cells.bounds(w);
                width = Math.max(width, size.width);
                height = Math.max(height, size.height);
                slots.add(w);
            }
        }
        if (slots.isEmpty()) return;

        int cw = client.getCanvasWidth();
        int ch = client.getCanvasHeight();
        OrbSide side = side();
        List<Rectangle> targets = new ArrayList<>();
        Rectangle needed = null;
        for (int i = 0; i < slots.size(); i++)
        {
            Rectangle cell;
            if (side == OrbSide.NATIVE)
            {
                // Native + Free movement preserves the game's curved arrangement.
                cell = cells.bounds(slots.get(i));
            }
            else
            {
                Point p = HudMath.slot(side, i, slots.size(), width, height, cellGap());
                cell = new Rectangle(p.x, p.y, width, height);
            }
            targets.add(cell);
            if (needed == null) needed = new Rectangle(cell);
            else needed.add(cell);
        }

        // The client clips children at every ancestor. Enlarge just the path
        // from the map to the orbs, keeping other branches in canvas coordinates.
        List<Widget> path = path(map);
        if (path == null) return;

        needed.grow(border(), border());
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
            Rectangle target = targets.get(i);
            Rectangle r = cells.bounds(orb);
            r.x = target.x - parent.x + (target.width - r.width) / 2;
            r.y = target.y - parent.y + (target.height - r.height) / 2;
            changes.place(orb, r);
        }
    }

    private List<Widget> path(Widget map)
    {
        List<Widget> path = new ArrayList<>();
        for (Widget w = client.getWidget(Orbs.UNIVERSE); w != null && path.size() < 6; w = w.getParent())
        {
            // Expanding a blocking ancestor would also block the gap to the map.
            // The game owns click protection. Retry the saved layout next tick.
            if (w.getNoClickThrough()) return null;
            path.add(w);
            if (w == map) return path;
        }
        return null;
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
