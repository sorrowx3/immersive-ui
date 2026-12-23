package com.immersiveui;

import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InterfaceID.ToplevelOsrsStretch;
import net.runelite.api.gameval.InterfaceID.ToplevelPreEoc;

/** The rotating compass, its click target and the shared frame are separate widgets. */
enum MapWidgets
{
    MODERN(ToplevelPreEoc.MINIMAP, ToplevelPreEoc.MAP_MINIMAP_GRAPHIC6,
        ToplevelPreEoc.COMPASSCLICK, ToplevelPreEoc.MAP_MINIMAP_GRAPHIC9),
    CLASSIC(ToplevelOsrsStretch.MINIMAP, ToplevelOsrsStretch.MAP_MINIMAP_GRAPHIC6,
        ToplevelOsrsStretch.COMPASSCLICK, ToplevelOsrsStretch.MAP_MINIMAP_GRAPHIC9);

    final int minimap, compass, compassClick, frame;

    MapWidgets(int minimap, int compass, int compassClick, int frame)
    {
        this.minimap = minimap;
        this.compass = compass;
        this.compassClick = compassClick;
        this.frame = frame;
    }

    // The resize flag and top-level widget can change on different client ticks.
    static MapWidgets current(Client client)
    {
        return client.isResized() ? forLayout(client.getTopLevelInterfaceId()) : null;
    }

    static MapWidgets forLayout(int top)
    {
        switch (top)
        {
            case InterfaceID.TOPLEVEL_PRE_EOC: return MODERN;
            case InterfaceID.TOPLEVEL_OSRS_STRETCH: return CLASSIC;
            default: return null;
        }
    }
}
