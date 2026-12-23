package com.immersiveui;

import java.awt.Point;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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

    static Point slot(Layout layout, int index, int count, int width, int height, int gap)
    {
        int cols = layout == Layout.COLUMN ? 1 : layout == Layout.TWO_ROWS ? Math.min(count, 2) : count;
        return new Point(index % cols * (width + gap), index / cols * (height + gap));
    }
}
