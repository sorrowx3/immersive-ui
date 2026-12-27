package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.OrbSide;
import com.immersiveui.ImmersiveUIConfig.PanelSide;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class HudMath
{
    // Space between the orbs, tabs and icons that share a side.
    static final int GAP = 3;

    private HudMath() {}

    static int fit(int pos, int size, int canvas)
    {
        return Math.max(0, Math.min(pos, canvas - size));
    }

    static List<String> order(String input)
    {
        List<String> standard = List.of("hp", "prayer", "run", "spec");
        Set<String> result = new LinkedHashSet<>();
        for (String name : input.toLowerCase(Locale.ROOT).split("[,\\s]+"))
        {
            if (standard.contains(name)) result.add(name);
        }
        result.addAll(standard);
        return List.copyOf(result);
    }

    static Point slot(OrbSide side, int index, int count, int width, int height, int gap)
    {
        int cols = side.column() ? 1 : side == OrbSide.TWO_ROWS ? Math.min(count, 2) : count;
        return new Point(index % cols * (width + gap), index / cols * (height + gap));
    }

    // Step outwards past the orbs and tabs. Use the opposite side if the canvas ends first.
    static Rectangle beside(Rectangle side, Dimension size, PanelSide position, int gap, List<Rectangle> obstacles,
        int canvasWidth, int canvasHeight)
    {
        Rectangle canvas = new Rectangle(canvasWidth, canvasHeight);
        Rectangle box = step(side, size, position, gap, obstacles, canvas);
        if (canvas.contains(box)) return box;
        Rectangle opposite = step(side, size, position.opposite(), gap, obstacles, canvas);
        if (canvas.contains(opposite)) return opposite;
        box.setLocation(fit(box.x, box.width, canvasWidth), fit(box.y, box.height, canvasHeight));
        return box;
    }

    private static Rectangle step(Rectangle side, Dimension size, PanelSide position, int gap, List<Rectangle> obstacles,
        Rectangle canvas)
    {
        Rectangle box = new Rectangle(size);
        // Start at the border's top left corner.
        box.setLocation(fit(side.x, size.width, canvas.width), fit(side.y, size.height, canvas.height));
        // Clear everything along the whole border, so that a longer column does not have to move.
        boolean row = position == PanelSide.ABOVE || position == PanelSide.BELOW;
        Rectangle strip = box.union(row ? new Rectangle(side.x, box.y, side.width, box.height)
            : new Rectangle(box.x, side.y, box.width, side.height));
        away(strip, side, position, gap);
        // Each pass clears at least one obstacle for good.
        for (int i = 0; i < obstacles.size(); i++)
        {
            for (Rectangle obstacle : obstacles) if (obstacle.intersects(strip)) away(strip, obstacle, position, GAP);
        }
        if (row) box.y = strip.y;
        else box.x = strip.x;
        return box;
    }

    private static void away(Rectangle box, Rectangle from, PanelSide position, int gap)
    {
        switch (position)
        {
            case LEFT:
                box.x = from.x - gap - box.width;
                break;
            case RIGHT:
                box.x = from.x + from.width + gap;
                break;
            case ABOVE:
                box.y = from.y - gap - box.height;
                break;
            default:
                box.y = from.y + from.height + gap;
        }
    }
}
