package com.immersiveui;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** RuneLite owns dragging, canvas-relative position storage and Alt-right-click reset. */
final class OrbGroupOverlay extends Overlay
{
    static final String OFFSET_KEY = "orbPanelDragOffset";
    private final OrbLayout layout;
    private final ConfigManager settings;
    private Point lastDrag;
    private Point offset;
    private boolean changed;
    private volatile boolean reload = true;

    OrbGroupOverlay(ImmersiveUIPlugin plugin, OrbLayout layout, ConfigManager settings)
    {
        super(plugin);
        this.layout = layout;
        this.settings = settings;
        setPosition(OverlayPosition.DYNAMIC);
        setMovable(true);
        setSnappable(true);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
    }

    @Override
    public String getName()
    {
        return "MinimalOSOrbGroup"; // RuneLite keys the saved drag position by this name.
    }

    @Override
    public void revalidate()
    {
        // RuneLite calls this after loading a profile or resetting an overlay.
        reload = true;
    }

    void saveOffset()
    {
        if (reload || !changed) return;
        changed = false;
        if (offset == null) settings.unsetConfiguration(ImmersiveUIConfig.GROUP, OFFSET_KEY);
        else settings.setConfiguration(ImmersiveUIConfig.GROUP, OFFSET_KEY, offset);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        Rectangle group = layout.groupBounds();
        if (group == null) return null;
        Point drag = getPreferredLocation();
        if (reload)
        {
            reload = false;
            changed = false;
            offset = settings.getConfiguration(ImmersiveUIConfig.GROUP, OFFSET_KEY, Point.class);
            lastDrag = offset == null || drag == null ? null : new Point(drag);
        }

        if (getPreferredPosition() != null || drag == null || !layout.followsPanel())
        {
            // A snap zone supplies a canvas position even though its free
            // location is null. Follow that position as the zone stacks.
            lastDrag = null;
            if (offset != null)
            {
                offset = null;
                changed = true;
            }
            if (getPreferredPosition() != null || drag != null)
            {
                layout.setManualLocation(getBounds().getLocation());
            }
            else
            {
                layout.setManualLocation(null);
                getBounds().setLocation(group.getLocation());
            }
        }
        else
        {
            // Only a new drag changes the offset. A moving panel, changed
            // canvas size or clamped position must never feed back into it.
            Point anchor = layout.panelAnchor(group);
            if (anchor != null && !drag.equals(lastDrag))
            {
                lastDrag = new Point(drag);
                offset = getBounds().getLocation();
                offset.translate(-anchor.x, -anchor.y);
                changed = true;
            }
            else getBounds().setLocation(group.getLocation());
            layout.setPanelOffset(offset);
        }
        return group.getSize();
    }
}
