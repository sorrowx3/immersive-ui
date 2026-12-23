package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.MinimapStyle;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Perspective;
import net.runelite.api.Rasterizer;
import net.runelite.api.SceneTileModel;
import net.runelite.api.SceneTilePaint;
import net.runelite.api.Tile;
import net.runelite.api.TileFunction;

/** Owns only the terrain pass. RuneLite still draws the map objects, dots and icons. */
final class MinimapTerrain
{
    private static final long SETTLE_NANOS = 300_000_000L;
    private final Client client;
    private final ImmersiveUIConfig config;
    private volatile boolean hdMinimap;
    private Renderer installed;
    private int pendingBrightness = -1;
    private int pendingSaturation = -1;
    private long changedAt;

    MinimapTerrain(Client client, ImmersiveUIConfig config)
    {
        this.client = client;
        this.config = config;
    }

    void setHdMinimap(boolean active)
    {
        hdMinimap = active;
    }

    void update(long now)
    {
        MinimapStyle style = config.minimapStyle();
        if (hdMinimap || style == MinimapStyle.NATIVE || MapWidgets.current(client) == null)
        {
            stop();
            return;
        }

        int brightness = clamp(config.terrainBrightness());
        int saturation = clamp(config.terrainSaturation());
        if (brightness != pendingBrightness || saturation != pendingSaturation)
        {
            pendingBrightness = brightness;
            pendingSaturation = saturation;
            changedAt = now;
        }
        if (installed != null && installed.style == style)
        {
            if (installed.brightness == brightness && installed.saturation == saturation) return;
            // Avoid reloading the scene for every intermediate slider position.
            if (now - changedAt < SETTLE_NANOS) return;
        }
        installed = new Renderer(client, style, brightness, saturation);
        client.setMinimapTileDrawer(installed);
        refresh();
    }

    void stop()
    {
        if (installed == null) return;
        installed = null;
        // HD Minimap installs its own drawer at startup. Never clear its callback.
        if (hdMinimap) return;
        client.setMinimapTileDrawer(null);
        refresh();
    }

    private void refresh()
    {
        // The client caches minimap terrain for the current scene.
        if (client.getGameState() == GameState.LOGGED_IN)
            client.setGameState(GameState.LOADING);
    }

    private static int clamp(int percent)
    {
        return Math.max(0, Math.min(100, percent));
    }

    /** Immutable settings for a whole terrain pass. No config lookups or allocations per tile. */
    static final class Renderer implements TileFunction
    {
        private final Client client;
        private final MinimapStyle style;
        private final int brightness, saturation;

        Renderer(Client client, MinimapStyle style, int brightness, int saturation)
        {
            this.client = client;
            this.style = style;
            this.brightness = brightness;
            this.saturation = saturation;
        }

        @Override
        public void drawTile(Tile tile, int tileX, int tileY, int x0, int y0, int x1, int y1)
        {
            if (tile == null || x1 <= x0 || y1 <= y0) return;
            Rasterizer raster = client.getRasterizer();
            if (raster == null) return;
            SceneTilePaint paint = tile.getSceneTilePaint();
            if (paint != null)
            {
                int rgb = paint.getRBG();
                if (rgb != 0) raster.fillRectangle(x0, y0, x1 - x0, y1 - y0, colour(rgb));
                return;
            }

            SceneTileModel model = tile.getSceneTileModel();
            if (model == null) return;
            int underlay = model.getModelUnderlay();
            int overlay = model.getModelOverlay();
            if (underlay == 0 && overlay == 0) return;
            int base = colour(underlay);
            int detail = colour(overlay);
            if (underlay != 0 && overlay != 0 && base == detail)
            {
                raster.fillRectangle(x0, y0, x1 - x0, y1 - y0, base);
                return;
            }

            // The model already contains the rotated corners of paths and shores.
            // Project those local coordinates into this tile's minimap rectangle.
            int[] vx = model.getVertexX(), vz = model.getVertexZ();
            int[] a = model.getFaceX(), b = model.getFaceY(), c = model.getFaceZ();
            int west = tileX * Perspective.LOCAL_TILE_SIZE;
            int north = (tileY + 1) * Perspective.LOCAL_TILE_SIZE;
            int width = x1 - x0, height = y1 - y0;
            for (int face = 0; face < a.length; face++)
            {
                boolean upper = isOverlay(model.getShape(), face);
                // An absent source layer is transparent. An OLED black pixel is opaque.
                if ((upper ? overlay : underlay) == 0) continue;
                raster.rasterFlat(
                    y0 + (north - vz[a[face]]) * height / Perspective.LOCAL_TILE_SIZE,
                    y0 + (north - vz[b[face]]) * height / Perspective.LOCAL_TILE_SIZE,
                    y0 + (north - vz[c[face]]) * height / Perspective.LOCAL_TILE_SIZE,
                    x0 + (vx[a[face]] - west) * width / Perspective.LOCAL_TILE_SIZE,
                    x0 + (vx[b[face]] - west) * width / Perspective.LOCAL_TILE_SIZE,
                    x0 + (vx[c[face]] - west) * width / Perspective.LOCAL_TILE_SIZE,
                    upper ? detail : base);
            }
        }

        // Each OSRS tile shape has a fixed ordering of underlay and overlay faces.
        private static boolean isOverlay(int shape, int face)
        {
            switch (shape)
            {
                case 1: return true;
                case 2:
                case 5:
                case 6:
                case 9: return face >= 1;
                case 3:
                case 4:
                case 7: return face >= 2;
                case 8:
                case 10: return face >= 3;
                case 11: return face < 3;
                case 12: return face < 2;
                default: return false;
            }
        }

        int colour(int rgb)
        {
            int red = rgb >> 16 & 255, green = rgb >> 8 & 255, blue = rgb & 255;
            int luma = (54 * red + 183 * green + 19 * blue + 128) >> 8;
            int light = brightness;
            if (style == MinimapStyle.OLED)
            {
                // Terrain has colour information, not road labels. Keep pale paving,
                // earth-toned paths and water distinct against black ground.
                int chroma = Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue));
                if (luma >= 80 && chroma <= 25) light = brightness * 3 / 5;
                else if (red > green && green > blue && luma >= 72) light = brightness / 3;
                else if (blue > red + 20 && blue > green) light = brightness / 4;
                else return 0;
            }
            return channel(red, luma, light) << 16 | channel(green, luma, light) << 8 | channel(blue, luma, light);
        }

        private int channel(int value, int luma, int light)
        {
            return ((luma * (100 - saturation) + value * saturation) * light + 5000) / 10000;
        }
    }
}
