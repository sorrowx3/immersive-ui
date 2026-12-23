package com.immersiveui;

import java.awt.Point;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import com.immersiveui.ImmersiveUIConfig.Anchor;
import com.immersiveui.ImmersiveUIConfig.Layout;

final class HudMath
{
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

    static Point slot(Layout layout, Anchor anchor, int index, int count,
        int width, int height, int gap, int dx, int dy, int canvasWidth, int canvasHeight)
    {
        int cols = layout == Layout.COLUMN ? 1 : layout == Layout.TWO_ROWS ? Math.min(count, 2) : count;
        int rows = (count + cols - 1) / cols;
        int groupWidth = cols * (width + gap) - gap;
        int groupHeight = rows * (height + gap) - gap;
        int x;
        switch (anchor)
        {
            case TOP_RIGHT:
            case BOTTOM_RIGHT:
                x = canvasWidth - groupWidth - dx;
                break;
            case TOP_CENTER:
            case BOTTOM_CENTER:
                x = (canvasWidth - groupWidth) / 2 + dx;
                break;
            default:
                x = dx;
        }
        boolean bottom = anchor == Anchor.BOTTOM_RIGHT || anchor == Anchor.BOTTOM_LEFT || anchor == Anchor.BOTTOM_CENTER;
        int y = bottom ? canvasHeight - groupHeight - dy : dy;
        return new Point(fit(x, groupWidth, canvasWidth) + index % cols * (width + gap),
            fit(y, groupHeight, canvasHeight) + index / cols * (height + gap));
    }
}
