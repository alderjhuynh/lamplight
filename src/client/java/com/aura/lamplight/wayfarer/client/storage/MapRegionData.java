package com.aura.lamplight.wayfarer.client.storage;

import java.util.Arrays;
import java.util.BitSet;

public final class MapRegionData {
    public static final int TILE_COUNT = RegionPos.REGION_CHUNK_SIZE * RegionPos.REGION_CHUNK_SIZE;

    public final RegionPos pos;
    private final int[] pixels;
    private boolean saveDirty;

    private long version;
    private final long[] tileVersion = new long[TILE_COUNT];

    public MapRegionData(RegionPos pos) {
        this.pos = pos;
        this.pixels = new int[RegionPos.REGION_PIXEL_SIZE * RegionPos.REGION_PIXEL_SIZE];
        Arrays.fill(pixels, com.aura.lamplight.wayfarer.client.render.MapPalette.UNEXPLORED);
    }

    public MapRegionData(RegionPos pos, int[] pixels) {
        this.pos = pos;
        this.pixels = pixels;
    }

    public int[] pixels() { return pixels; }

    public synchronized boolean isDirty() { return saveDirty; }
    public synchronized void markDirty() { saveDirty = true; }
    public synchronized void clearSaveFlag() { saveDirty = false; }

    public synchronized void copyPixels(int[] dst) {
        System.arraycopy(pixels, 0, dst, 0, pixels.length);
    }

    public synchronized void putChunkTile(int chunkX, int chunkZ, int[] tile16) {
        int localChunkX = Math.floorMod(chunkX, RegionPos.REGION_CHUNK_SIZE);
        int localChunkZ = Math.floorMod(chunkZ, RegionPos.REGION_CHUNK_SIZE);
        int basePx = localChunkX * 16;
        int basePz = localChunkZ * 16;
        int stride = RegionPos.REGION_PIXEL_SIZE;
        for (int z = 0; z < 16; z++) {
            System.arraycopy(tile16, z * 16, pixels, (basePz + z) * stride + basePx, 16);
        }
        saveDirty = true;
        tileVersion[localChunkZ * RegionPos.REGION_CHUNK_SIZE + localChunkX] = ++version;
    }

    public synchronized boolean readChunkTile(int chunkX, int chunkZ, int[] out16) {
        int localChunkX = Math.floorMod(chunkX, RegionPos.REGION_CHUNK_SIZE);
        int localChunkZ = Math.floorMod(chunkZ, RegionPos.REGION_CHUNK_SIZE);
        int basePx = localChunkX * 16;
        int basePz = localChunkZ * 16;
        int stride = RegionPos.REGION_PIXEL_SIZE;
        boolean explored = false;
        for (int z = 0; z < 16; z++) {
            int src = (basePz + z) * stride + basePx;
            System.arraycopy(pixels, src, out16, z * 16, 16);
            if (!explored) {
                for (int x = 0; x < 16; x++) {
                    if (out16[z * 16 + x] != com.aura.lamplight.wayfarer.client.render.MapPalette.UNEXPLORED) {
                        explored = true;
                        break;
                    }
                }
            }
        }
        return explored;
    }

    public synchronized int getPixel(int blockX, int blockZ) {
        int lx = Math.floorMod(blockX, RegionPos.REGION_BLOCK_SIZE);
        int lz = Math.floorMod(blockZ, RegionPos.REGION_BLOCK_SIZE);
        return pixels[lz * RegionPos.REGION_PIXEL_SIZE + lx];
    }

    public synchronized long version() { return version; }

    public synchronized long syncInto(long since, int[] scratch, BitSet changedTilesOut) {
        changedTilesOut.clear();
        if (since < 0) {
            System.arraycopy(pixels, 0, scratch, 0, pixels.length);
            return version;
        }
        if (version == since) return version;
        int stride = RegionPos.REGION_PIXEL_SIZE;
        for (int idx = 0; idx < TILE_COUNT; idx++) {
            if (tileVersion[idx] <= since) continue;
            int basePx = (idx % RegionPos.REGION_CHUNK_SIZE) * 16;
            int basePz = (idx / RegionPos.REGION_CHUNK_SIZE) * 16;
            for (int z = 0; z < 16; z++) {
                int off = (basePz + z) * stride + basePx;
                System.arraycopy(pixels, off, scratch, off, 16);
            }
            changedTilesOut.set(idx);
        }
        return version;
    }
}
