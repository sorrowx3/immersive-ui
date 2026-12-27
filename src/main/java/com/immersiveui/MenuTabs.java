package com.immersiveui;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID.ToplevelOsrsStretch;
import net.runelite.api.gameval.InterfaceID.ToplevelPreEoc;
import net.runelite.api.widgets.Widget;

/** Only hide tab buttons and artwork. SIDE0..SIDE13 host the actual panels. */
final class MenuTabs
{
    private static final Row MODERN_TOP = new Row(ToplevelPreEoc.SIDE_MOVABLE_LAYER,
        ToplevelPreEoc.SIDE_MOVABLE_BACKGROUND, ToplevelPreEoc.STONE0);
    private static final Row MODERN_BOTTOM = new Row(ToplevelPreEoc.SIDE_STATIC_LAYER,
        ToplevelPreEoc.SIDE_STATIC_BACKGROUND, ToplevelPreEoc.STONE7);
    private static final Row CLASSIC_TOP = new Row(ToplevelOsrsStretch.SIDE_TOP,
        ToplevelOsrsStretch.SIDE_MENU_GRAPHIC5, ToplevelOsrsStretch.STONE0);
    private static final Row CLASSIC_BOTTOM = new Row(ToplevelOsrsStretch.SIDE_BOTTOM,
        ToplevelOsrsStretch.SIDE_MENU_GRAPHIC3, ToplevelOsrsStretch.STONE7);

    private final Client client;
    private final ImmersiveUIConfig config;
    private final WidgetChanges changes;

    MenuTabs(Client client, ImmersiveUIConfig config, WidgetChanges changes)
    {
        this.client = client;
        this.config = config;
        this.changes = changes;
    }

    /** Resizable Modern only. Classic keeps its own rows. */
    void update(boolean closed, boolean fighting)
    {
        if (config.combatTabs().hide(closed, fighting))
        {
            hide(MODERN_TOP);
            fitSocialBackground();
        }
        if (config.socialTabs().hide(closed, fighting)) hide(MODERN_BOTTOM);
    }

    private void hide(Row row)
    {
        changes.hide(client.getWidget(row.background));
        changes.hide(client.getWidget(row.container));
    }

    /** The canvas area of each row of buttons that still shows. */
    List<Rectangle> visible(boolean modern)
    {
        List<Rectangle> groups = new ArrayList<>(3);
        for (Row row : modern ? new Row[]{MODERN_TOP, MODERN_BOTTOM} : new Row[]{CLASSIC_TOP, CLASSIC_BOTTOM})
        {
            Rectangle group = null;
            for (int i = 0; i < row.count(); i++)
            {
                Widget stone = client.getWidget(row.stone + i);
                Rectangle box = changes.hidden(stone) ? null : stone.getBounds();
                if (box == null || box.isEmpty()) continue;
                if (group == null) group = new Rectangle(box);
                else group.add(box);
            }
            if (group != null) groups.add(group);
        }
        return groups;
    }

    private void fitSocialBackground()
    {
        // Modern tiles a seven-slot background behind six social buttons.
        // The combat row normally covers the spare tile in single-row mode.
        Widget strip = client.getWidget(ToplevelPreEoc.SIDE_STATIC_BACKGROUND);
        Widget buttons = client.getWidget(ToplevelPreEoc.SIDE_STATIC);
        if (strip == null || buttons == null || buttons.getWidth() <= 0
            || strip.getParent() != buttons.getParent()) return;
        Rectangle bounds = changes.original(strip);
        if (bounds.width <= buttons.getWidth()) return;
        bounds.x = buttons.getRelativeX();
        bounds.width = buttons.getWidth();
        changes.place(strip, bounds);
    }

    private static final class Row
    {
        final int container, background, stone;

        Row(int container, int background, int stone)
        {
            this.container = container;
            this.background = background;
            this.stone = stone;
        }

        // Modern puts logout at the minimap.
        int count() { return this == MODERN_BOTTOM ? 6 : 7; }
    }
}
