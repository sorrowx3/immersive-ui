package com.immersiveui;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.SpritePixels;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class NativeHealthBarTest
{
    private final Client client = mock(Client.class);
    private final SpritePixels blank = mock(SpritePixels.class), pack = mock(SpritePixels.class);
    private final Map<Integer, SpritePixels> overrides = new HashMap<>();
    private final NativeHealthBar bar = new NativeHealthBar(client);

    @Before
    public void setup()
    {
        when(client.getSpriteOverrides()).thenReturn(overrides);
        when(client.createSpritePixels(any(), eq(1), eq(1))).thenReturn(blank);
    }

    @Test
    public void hidingIsUndoneAndKeepsTheResourcePack()
    {
        overrides.put(NativeHealthBar.SPRITES[0], pack);
        overrides.put(1, pack);
        Map<Integer, SpritePixels> before = new HashMap<>(overrides);
        bar.update(false);
        verify(client, never()).resetHealthBarCaches();
        bar.update(true);
        bar.update(true);
        for (int id : NativeHealthBar.SPRITES) assertSame(blank, overrides.get(id));
        assertSame(pack, overrides.get(1));
        verify(client, times(1)).resetHealthBarCaches();
        bar.update(false);
        bar.update(false);
        assertEquals(before, overrides);
        verify(client, times(2)).resetHealthBarCaches();
    }

    @Test
    public void hidingSurvivesSceneLoadsAndPackChanges()
    {
        bar.sceneLoaded();
        bar.update(true);
        bar.sceneLoaded();
        bar.update(true);
        verify(client, times(2)).resetHealthBarCaches();
        // A resource pack loads while the bar is hidden.
        overrides.put(NativeHealthBar.SPRITES[1], pack);
        bar.update(true);
        assertSame(blank, overrides.get(NativeHealthBar.SPRITES[1]));
        // Another one loads just before the bar returns.
        SpritePixels newer = mock(SpritePixels.class);
        overrides.put(NativeHealthBar.SPRITES[0], newer);
        bar.show();
        assertSame(newer, overrides.get(NativeHealthBar.SPRITES[0]));
        assertSame(pack, overrides.get(NativeHealthBar.SPRITES[1]));
        assertEquals(2, overrides.size());
    }
}
