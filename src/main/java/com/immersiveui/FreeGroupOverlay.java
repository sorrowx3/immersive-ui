package com.immersiveui;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.function.Supplier;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** An independent RuneLite drag handle for a group of native widgets. */
final class FreeGroupOverlay extends Overlay
{
    private final String name;
    private final Placement placement;

    FreeGroupOverlay(ImmersiveUIPlugin plugin, String name, Placement placement)
    {
        super(plugin);
        this.name = name;
        this.placement = placement;
        setPosition(OverlayPosition.DYNAMIC);
        setMovable(true);
        setSnappable(placement.snappable);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
    }

    @Override public String getName() { return name; }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        Rectangle group = placement.bounds;
        if (group == null) return null;
        // RuneLite resolves profile coordinates to canvas coordinates before render.
        // Snapping clears the free location. RuneLite then supplies the group's
        // position in the zone on each frame as neighbouring overlays move.
        placement.drag = getPreferredPosition() != null || getPreferredLocation() != null
            ? getBounds().getLocation() : null;
        // Save RuneLite's destination first, then outline the widgets where
        // they actually rendered this frame. The next client tick moves them.
        if (placement.visibleBounds != null)
        {
            Rectangle drawn = placement.visibleBounds.get();
            if (drawn == null) return null;
            getBounds().setBounds(drawn);
            return drawn.getSize();
        }
        if (placement.drag == null) getBounds().setLocation(group.getLocation());
        return group.getSize();
    }

    static final class Placement
    {
        private final boolean snappable;
        private final Supplier<Rectangle> visibleBounds;
        private Rectangle bounds;
        private Point drag;

        Placement(boolean snappable)
        {
            this(snappable, null);
        }

        Placement(boolean snappable, Supplier<Rectangle> visibleBounds)
        {
            this.snappable = snappable;
            this.visibleBounds = visibleBounds;
        }

        // A hidden group loses its hitbox, but retains its last drag.
        void clear() { bounds = null; }

        void place(Rectangle box, int cw, int ch)
        {
            if (drag != null) box.setLocation(drag);
            box.setLocation(HudMath.fit(box.x, box.width, cw), HudMath.fit(box.y, box.height, ch));
            bounds = new Rectangle(box);
        }
    }
}
