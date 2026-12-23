package com.immersiveui;

import java.awt.Dimension;
import java.awt.Graphics2D;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Bracket native widget overlays within UNDER_WIDGETS. Low priority dynamic
 * overlays run before the map at highest priority in Canvas Top Right (or an
 * earlier snap position). Restore clipping after it and before game drawing.
 */
final class MapBoundsPass extends Overlay
{
    private final GameHud hud;
    private final boolean before;

    MapBoundsPass(ImmersiveUIPlugin plugin, GameHud hud, boolean before)
    {
        super(plugin);
        this.hud = hud;
        this.before = before;
        setPosition(before ? OverlayPosition.DYNAMIC : OverlayPosition.CANVAS_TOP_RIGHT);
        setPriority(PRIORITY_LOW);
        setLayer(OverlayLayer.UNDER_WIDGETS);
        setMovable(false);
        setSnappable(false);
    }

    @Override
    public String getName()
    {
        return before ? "OledBuddyMapBegin" : "OledBuddyMapEnd";
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (!hud.supported()) return null;
        hud.menuTabs.vertical.overlayBounds(before);
        if (before) hud.orbs.beforeMapLayout();
        else
        {
            hud.orbs.afterMapLayout();
            // A native drag or revalidation can rewrite a masked position.
            hud.changes.applyMasks();
        }
        return null;
    }
}
