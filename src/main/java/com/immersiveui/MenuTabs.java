package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.TabPreset;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID.ToplevelOsrsStretch;
import net.runelite.api.gameval.InterfaceID.ToplevelPreEoc;
import net.runelite.api.widgets.Widget;

/** Only move tab buttons and artwork. SIDE0..SIDE13 host the actual panels. */
final class MenuTabs
{
    private static final Row MODERN_TOP = new Row(ToplevelPreEoc.SIDE_MOVABLE_LAYER,
        ToplevelPreEoc.SIDE_MOVABLE_BACKGROUND, ToplevelPreEoc.STONE0, ToplevelPreEoc.ICON0);
    private static final Row MODERN_BOTTOM = new Row(ToplevelPreEoc.SIDE_STATIC_LAYER,
        ToplevelPreEoc.SIDE_STATIC_BACKGROUND, ToplevelPreEoc.STONE7, ToplevelPreEoc.ICON7);
    private static final Row CLASSIC_TOP = new Row(ToplevelOsrsStretch.SIDE_TOP,
        ToplevelOsrsStretch.SIDE_MENU_GRAPHIC5, ToplevelOsrsStretch.STONE0, ToplevelOsrsStretch.ICON0);
    private static final Row CLASSIC_BOTTOM = new Row(ToplevelOsrsStretch.SIDE_BOTTOM,
        ToplevelOsrsStretch.SIDE_MENU_GRAPHIC3, ToplevelOsrsStretch.STONE7, ToplevelOsrsStretch.ICON7);

    private final Client client;
    private final ImmersiveUIConfig config;
    private final WidgetChanges changes;
    final VerticalTabs vertical;
    private final boolean[] hidden = new boolean[14];
    private final Rectangle[] gaps = new Rectangle[7];

    MenuTabs(Client client, ImmersiveUIConfig config, WidgetChanges changes)
    {
        this.client = client;
        this.config = config;
        this.changes = changes;
        vertical = new VerticalTabs(client, changes);
    }

    void update(boolean modern, boolean closed, boolean fighting, boolean idleHide, boolean show)
    {
        TabPreset preset = idleHide ? TabPreset.HIDE_ALL : show ? TabPreset.NATIVE : config.tabPreset();
        boolean combat = preset == TabPreset.HIDE_ALL || preset == TabPreset.HIDE_COMBAT;
        boolean social = preset == TabPreset.HIDE_ALL || preset == TabPreset.HIDE_SOCIAL;
        hidden[0] = combat || config.combatTab().hide(closed, fighting);
        hidden[1] = combat || config.skillsTab().hide(closed, fighting);
        hidden[2] = combat || config.questsTab().hide(closed, fighting);
        hidden[3] = combat || config.inventoryTab().hide(closed, fighting);
        hidden[4] = combat || config.equipmentTab().hide(closed, fighting);
        hidden[5] = combat || config.prayerTab().hide(closed, fighting);
        hidden[6] = combat || config.spellbookTab().hide(closed, fighting);
        hidden[7] = social || config.clanTab().hide(closed, fighting);
        hidden[8] = social || config.accountTab().hide(closed, fighting);
        hidden[9] = social || config.friendsTab().hide(closed, fighting);
        hidden[10] = social; // Only Classic has a logout tab in this row.
        hidden[11] = social || config.settingsTab().hide(closed, fighting);
        hidden[12] = social || config.emotesTab().hide(closed, fighting);
        hidden[13] = social || config.musicTab().hide(closed, fighting);
        Row top = modern ? MODERN_TOP : CLASSIC_TOP;
        Row bottom = modern ? MODERN_BOTTOM : CLASSIC_BOTTOM;
        if (config.tabLayout() != ImmersiveUIConfig.TabLayout.NATIVE && !idleHide)
        {
            vertical.prepare(top, bottom, modern, hidden, config);
        }
        row(top, 0, modern);
        row(bottom, 7, modern);
    }

    /** The canvas area of each row or column of buttons that still shows. */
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

    private void row(Row row, int first, boolean rightAligned)
    {
        int count = row.count();
        int removed = 0;
        // STONE and ICON are consecutive within each row. Modern puts
        // logout at the minimap, so the last three buttons skip slot 10.
        for (int i = 0; i < count; i++)
        {
            if (hidden[row.slot(first, i)]) removed++;
        }
        if (removed == 0 && !vertical.active()) return;
        // The row background is a single strip. Leaving it visible would
        // leave empty stone artwork behind the removed buttons.
        changes.hide(client.getWidget(row.background));
        if (removed == count)
        {
            changes.hide(client.getWidget(row.container));
            if (row == MODERN_TOP && !vertical.active()) fitSocialBackground();
            return;
        }
        int gapCount = 0;
        boolean close = !vertical.active() && config.closeTabGaps();
        for (int i = 0; i < count; i++)
        {
            if (!hidden[row.slot(first, i)]) continue;
            Widget stone = client.getWidget(row.stone + i);
            changes.hide(stone);
            changes.hide(client.getWidget(row.icon + i));
            if (close && stone != null) gaps[gapCount++] = changes.original(stone);
        }
        if (gapCount == 0) return;
        for (int i = 0; i < count; i++)
        {
            if (hidden[row.slot(first, i)]) continue;
            Widget stone = client.getWidget(row.stone + i);
            if (stone == null) continue;
            // The physical order of the social buttons can differ from
            // their widget IDs. Only remove gaps on the anchored side.
            Rectangle original = changes.original(stone);
            int shift = 0;
            for (int j = 0; j < gapCount; j++)
            {
                Rectangle gap = gaps[j];
                if (rightAligned && gap.x > original.x) shift += gap.width;
                if (!rightAligned && gap.x < original.x) shift -= gap.width;
            }
            if (shift == 0) continue;
            original.x += shift;
            changes.place(stone, original);
            Widget icon = client.getWidget(row.icon + i);
            if (icon != null && icon.getParent() != stone) translate(icon, shift);
        }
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

    private void translate(Widget widget, int shift)
    {
        if (widget == null) return;
        Rectangle original = changes.original(widget);
        original.x += shift;
        changes.place(widget, original);
    }

    static final class Row
    {
        final int container, background, stone, icon;

        int count() { return this == MODERN_BOTTOM ? 6 : 7; }

        int slot(int first, int index)
        {
            return first + index + (this == MODERN_BOTTOM && index >= 3 ? 1 : 0);
        }

        Row(int container, int background, int stone, int icon)
        {
            this.container = container;
            this.background = background;
            this.stone = stone;
            this.icon = icon;
        }
    }
}
