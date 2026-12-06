package com.aura.lamplight.wayfarer.client.minimap;

import java.util.Arrays;

public final class MinimapChunkData {
    public static final int SIZE = 64;
    private static final int PER_SIDE = MinimapChunkKey.CHUNKS_PER_MINIMAP_CHUNK;
    public static final int ALL_TILES = (1 << (PER_SIDE * PER_SIDE)) - 1;

    private final MinimapChunkKey key;
    private final int[] pixels = new int[SIZE * SIZE];
    private long version;
    private int populatedMask;

    public MinimapChunkData(MinimapChunkKey key) {
        this.key = key;
        Arrays.fill(pixels, 0x00000000);
    }

    public MinimapChunkKey key() { return key; }

    private static int bit(int chunkX, int chunkZ) {
        int lx = Math.floorMod(chunkX, PER_SIDE);
        int lz = Math.floorMod(chunkZ, PER_SIDE);
        return 1 << (lz * PER_SIDE + lx);
    }

    private void blit(int chunkX, int chunkZ, int[] tile16) {
        int basePx = Math.floorMod(chunkX, PER_SIDE) * 16;
        int basePz = Math.floorMod(chunkZ, PER_SIDE) * 16;
        for (int z = 0; z < 16; z++) {
            System.arraycopy(tile16, z * 16, pixels, (basePz + z) * SIZE + basePx, 16);
        }
        populatedMask |= bit(chunkX, chunkZ);
        version++;
    }

    public synchronized void putChunkTile(int chunkX, int chunkZ, int[] tile16) {
        blit(chunkX, chunkZ, tile16);
    }

    public synchronized boolean putChunkTileIfAbsent(int chunkX, int chunkZ, int[] tile16) {
        if ((populatedMask & bit(chunkX, chunkZ)) != 0) return false;
        blit(chunkX, chunkZ, tile16);
        return true;
    }

    public synchronized boolean hasChunkTile(int chunkX, int chunkZ) {
        return (populatedMask & bit(chunkX, chunkZ)) != 0;
    }

    public synchronized int populatedMask() { return populatedMask; }

    public synchronized boolean hasSomething() { return populatedMask != 0; }

    public synchronized long version() { return version; }

    public synchronized long copyPixels(int[] dst) {
        System.arraycopy(pixels, 0, dst, 0, pixels.length);
        return version;
    }
}
