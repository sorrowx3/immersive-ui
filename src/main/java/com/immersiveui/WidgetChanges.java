package com.immersiveui;

import java.awt.Rectangle;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import net.runelite.api.widgets.Widget;

/**
 * Temporary client-thread overrides. Track the last value we wrote so a fresh
 * layout from a game script becomes the new baseline for subsequent placement.
 */
final class WidgetChanges
{
    private final Map<Widget, Change> widgets = new IdentityHashMap<>();
    // A game script can hide an already hidden widget without notifying us.
    // Leave the native flag alone. Clip our branches outside the canvas after
    // layout, saving only the computed coordinate we temporarily replace.
    private static final int OFF_SCREEN = -32768;
    private final Map<Widget, Integer> masks = new IdentityHashMap<>();
    private int pass;

    void begin()
    {
        ++pass;
    }

    private Change touch(Widget widget)
    {
        Change change = widgets.computeIfAbsent(widget, Change::new);
        if (change.pass != pass)
        {
            change.pass = pass;
            change.refresh();
        }
        return change;
    }

    void hide(Widget widget)
    {
        if (widget != null) masks.putIfAbsent(widget, null);
    }

    boolean hidden(Widget widget)
    {
        if (widget == null || widget.isHidden()) return true;
        if (masks.isEmpty()) return false;
        for (int depth = 0; widget != null && depth < 16; depth++, widget = widget.getParent())
        {
            if (masks.containsKey(widget)) return true;
        }
        return false;
    }

    @SuppressWarnings("deprecation")
    void applyMasks()
    {
        for (Map.Entry<Widget, Integer> entry : masks.entrySet())
        {
            Widget widget = entry.getKey();
            if (widget.isHidden()) continue;
            int x = widget.getRelativeX();
            if (x != OFF_SCREEN)
            {
                entry.setValue(x);
                widget.setRelativeX(OFF_SCREEN);
            }
        }
    }

    @SuppressWarnings("deprecation")
    void clearMasks()
    {
        for (Map.Entry<Widget, Integer> entry : masks.entrySet())
        {
            Widget widget = entry.getKey();
            // Preserve newer positions written by the game or a native drag.
            if (entry.getValue() != null && widget.getRelativeX() == OFF_SCREEN)
                widget.setRelativeX(entry.getValue());
        }
        masks.clear();
    }

    // Leave the widget and its menu actions available while the overlay paints it.
    void transparent(Widget widget)
    {
        Change change = touch(widget);
        change.transparent = true;
        if (widget.getOpacity() != 255)
        {
            change.opacity = widget.getOpacity();
            widget.setOpacity(255);
        }
    }

    Rectangle original(Widget widget)
    {
        return new Rectangle(touch(widget).base);
    }

    // RuneLite can update a widget's forced location between client ticks.
    Rectangle sampleGeometry(Widget widget)
    {
        Change change = touch(widget);
        change.readGeometry();
        return new Rectangle(change.base);
    }

    void place(Widget widget, Rectangle bounds)
    {
        Change change = touch(widget);
        change.placed = true;
        change.write(bounds);
    }

    void finish()
    {
        Iterator<Change> iterator = widgets.values().iterator();
        while (iterator.hasNext())
        {
            Change change = iterator.next();
            boolean expired = change.pass != pass;
            if (expired)
            {
                change.refresh();
            }
            if (!change.transparent && change.opacity >= 0)
            {
                if (change.widget.getOpacity() == 255) change.widget.setOpacity(change.opacity);
                change.opacity = -1;
            }
            if (!change.placed)
            {
                change.write(change.base);
            }
            if (expired)
            {
                iterator.remove();
            }
        }
    }

    void restore()
    {
        clearMasks();
        begin();
        finish();
    }

    private static final class Change
    {
        final Widget widget;
        final Rectangle base = new Rectangle();
        final Rectangle last = new Rectangle();
        int pass = -1;
        int opacity = -1;
        boolean transparent, placed;

        Change(Widget widget)
        {
            this.widget = widget;
        }

        void refresh()
        {
            transparent = placed = false;
            readGeometry();
        }

        void readGeometry()
        {
            if (widget.getRelativeX() != last.x) base.x = widget.getRelativeX();
            if (widget.getRelativeY() != last.y) base.y = widget.getRelativeY();
            if (widget.getWidth() != last.width) base.width = widget.getWidth();
            if (widget.getHeight() != last.height) base.height = widget.getHeight();
        }

        // Intentionally only adjust computed geometry. Never change original
        // script layout modes or RuneLite's saved Alt-drag positions.
        @SuppressWarnings("deprecation")
        void write(Rectangle r)
        {
            if (widget.getRelativeX() != r.x) widget.setRelativeX(r.x);
            if (widget.getRelativeY() != r.y) widget.setRelativeY(r.y);
            if (widget.getWidth() != r.width) widget.setWidth(r.width);
            if (widget.getHeight() != r.height) widget.setHeight(r.height);
            last.setBounds(r);
        }
    }
}
