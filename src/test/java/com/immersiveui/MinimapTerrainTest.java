package com.immersiveui;

import com.immersiveui.MinimapTerrain.Renderer;
import com.immersiveui.ImmersiveUIConfig.MinimapStyle;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Rasterizer;
import net.runelite.api.SceneTileModel;
import net.runelite.api.SceneTilePaint;
import net.runelite.api.Tile;
import net.runelite.api.TileFunction;
import net.runelite.api.gameval.InterfaceID;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MinimapTerrainTest
{
    private final Client client = mock(Client.class);
    private final Rasterizer raster = mock(Rasterizer.class);
    private final ImmersiveUIConfig config = mock(ImmersiveUIConfig.class);
    private final MinimapTerrain terrain = new MinimapTerrain(client, config);

    @Before
    public void setup()
    {
        when(client.getRasterizer()).thenReturn(raster);
        when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
        when(client.isResized()).thenReturn(true);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_PRE_EOC);
        when(config.minimapStyle()).thenReturn(MinimapStyle.DARK);
        when(config.terrainBrightness()).thenReturn(40);
        when(config.terrainSaturation()).thenReturn(65);
    }

    @Test
    public void nativeFixedAndUnknownLayoutsLeaveTheRendererAlone()
    {
        when(config.minimapStyle()).thenReturn(MinimapStyle.NATIVE);
        terrain.update(0);
        when(config.minimapStyle()).thenReturn(MinimapStyle.OLED);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL);
        terrain.update(1);
        when(client.getTopLevelInterfaceId()).thenReturn(-1);
        terrain.update(2);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        when(client.isResized()).thenReturn(false);
        terrain.update(3);
        terrain.stop();
        verify(client, never()).setMinimapTileDrawer(any());
        verify(client, never()).setGameState(any());
    }

    @Test
    public void bothResizableLayoutsRestoreOnStyleChangeFixedAndShutdown()
    {
        terrain.update(0);
        terrain.update(1);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        terrain.update(2);
        verify(client, times(1)).setMinimapTileDrawer(any(TileFunction.class));
        when(config.minimapStyle()).thenReturn(MinimapStyle.OLED);
        terrain.update(3);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL);
        terrain.update(4);
        terrain.update(5);
        verify(client).setMinimapTileDrawer(null);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        terrain.update(6);
        when(config.minimapStyle()).thenReturn(MinimapStyle.NATIVE);
        terrain.update(7);
        when(config.minimapStyle()).thenReturn(MinimapStyle.DARK);
        terrain.update(8);
        terrain.stop();
        terrain.stop();
        verify(client, times(4)).setMinimapTileDrawer(any(TileFunction.class));
        verify(client, times(3)).setMinimapTileDrawer(null);
        verify(client, times(7)).setGameState(GameState.LOADING);
    }

    @Test
    public void hdMinimapTakesPriorityAndIsNeverCleared()
    {
        terrain.setHdMinimap(true);
        terrain.update(0);
        verify(client, never()).setMinimapTileDrawer(any());
        terrain.setHdMinimap(false);
        terrain.update(1);
        terrain.setHdMinimap(true);
        terrain.update(2);
        terrain.stop();
        verify(client, never()).setMinimapTileDrawer(null);
        terrain.setHdMinimap(false);
        terrain.update(3);
        verify(client, times(2)).setMinimapTileDrawer(any(TileFunction.class));
    }

    @Test
    public void slidersRefreshOnlyAfterSettlingAndClampInvalidValues()
    {
        terrain.update(0);
        when(config.terrainBrightness()).thenReturn(10);
        terrain.update(10_000_000);
        when(config.terrainSaturation()).thenReturn(-4);
        when(config.terrainBrightness()).thenReturn(104);
        terrain.update(200_000_000);
        terrain.update(490_000_000);
        verify(client).setGameState(GameState.LOADING);
        terrain.update(501_000_000);
        terrain.update(900_000_000);
        ArgumentCaptor<Renderer> drawers = ArgumentCaptor.forClass(Renderer.class);
        verify(client, times(2)).setMinimapTileDrawer(drawers.capture());
        verify(client, times(2)).setGameState(GameState.LOADING);
        assertEquals(0x363636, drawers.getValue().colour(0xff0000));
        when(client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
        terrain.stop();
        verify(client, times(2)).setGameState(GameState.LOADING);
    }

    @Test
    public void darkPreservesHueAtFullSaturationAndCanGoGreyscale()
    {
        assertEquals(0x3e5331, new Renderer(client, MinimapStyle.DARK, 100, 100).colour(0x3e5331));
        assertEquals(0x326469, new Renderer(client, MinimapStyle.DARK, 50, 100).colour(0x64c8d2));
        assertEquals(0x666666, new Renderer(client, MinimapStyle.DARK, 40, 65).colour(0xffffff));
        assertEquals(0, new Renderer(client, MinimapStyle.DARK, 0, 100).colour(0xffffff));
        assertEquals(0x363636, new Renderer(client, MinimapStyle.DARK, 100, 0).colour(0xff0000));
    }

    @Test
    public void oledBlacksOutGrassAndKeepsSubduedStreetAndWaterDetail()
    {
        Renderer oled = new Renderer(client, MinimapStyle.OLED, 40, 65);
        assertEquals(0, oled.colour(0x3e5331));
        assertEquals(0x181818, oled.colour(0x646464));
        assertNotEquals(0, oled.colour(0x736545));
        assertNotEquals(0, oled.colour(0x56688c));
        Renderer grey = new Renderer(client, MinimapStyle.OLED, 40, 0);
        int water = grey.colour(0x56688c);
        assertEquals(water >> 16, water & 255);
        assertNotEquals(water, oled.colour(0x56688c));
    }

    @Test
    public void paintedTilesUseCallbackBoundsAndKeepMissingTilesTransparent()
    {
        Tile tile = mock(Tile.class);
        SceneTilePaint paint = mock(SceneTilePaint.class);
        when(tile.getSceneTilePaint()).thenReturn(paint);
        Renderer oled = new Renderer(client, MinimapStyle.OLED, 40, 65);
        oled.drawTile(null, 0, 0, 1, 2, 5, 6);
        oled.drawTile(tile, 0, 0, 1, 2, 5, 6);
        when(paint.getRBG()).thenReturn(0x3e5331);
        oled.drawTile(tile, 0, 0, 1, 2, 1, 6);
        verifyNoInteractions(raster);
        oled.drawTile(tile, 0, 0, 1, 2, 8, 6);
        verify(raster).fillRectangle(1, 2, 7, 4, 0);
        verifyNoMoreInteractions(raster);
    }

    @Test
    public void diagonalTileProjectsBothColoursAndSkipsMissingUnderlay()
    {
        Tile tile = mock(Tile.class);
        SceneTileModel model = mock(SceneTileModel.class);
        when(tile.getSceneTileModel()).thenReturn(model);
        when(model.getShape()).thenReturn(2);
        when(model.getModelUnderlay()).thenReturn(0x3e5331);
        when(model.getModelOverlay()).thenReturn(0x646464);
        when(model.getVertexX()).thenReturn(new int[]{256, 384, 384, 256});
        when(model.getVertexZ()).thenReturn(new int[]{384, 384, 512, 512});
        when(model.getFaceX()).thenReturn(new int[]{1, 0});
        when(model.getFaceY()).thenReturn(new int[]{2, 1});
        when(model.getFaceZ()).thenReturn(new int[]{3, 3});
        Renderer oled = new Renderer(client, MinimapStyle.OLED, 40, 65);
        oled.drawTile(tile, 2, 3, 10, 20, 18, 24);
        verify(raster).rasterFlat(24, 20, 20, 18, 18, 10, 0);
        verify(raster).rasterFlat(24, 24, 20, 10, 18, 10, 0x181818);
        when(model.getModelUnderlay()).thenReturn(0);
        oled.drawTile(tile, 2, 3, 10, 20, 18, 24);
        verify(raster, times(2)).rasterFlat(24, 24, 20, 10, 18, 10, 0x181818);
        verifyNoMoreInteractions(raster);
    }
}
