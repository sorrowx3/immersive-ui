package com.immersiveui;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public final class ImmersiveUILauncher
{
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(ImmersiveUIPlugin.class);
        RuneLite.main(args);
    }
}
