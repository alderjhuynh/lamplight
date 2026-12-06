package com.aura.lamplight.wayfarer.client.minimap;

import com.aura.lamplight.wayfarer.Wayfarer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MinimapDataStore {
    @FunctionalInterface
    public interface TileSource {
        boolean readChunkTile(int chunkX, int chunkZ, int[] out16);
    }

    private static final int MAX_CHUNKS = 1024;
    private static final int EVICT_BATCH = 96;

    private final ConcurrentHashMap<MinimapChunkKey, MinimapChunkData> surface = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<MinimapChunkKey, MinimapChunkData> cave = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<MinimapChunkKey, Boolean> surfaceHydrated = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<MinimapChunkKey, Boolean> caveHydrated = new ConcurrentHashMap<>();
    private volatile boolean caveActive;
    private volatile TileSource surfaceSource;
    private volatile TileSource caveSource;
    private volatile int centerMx;
    private volatile int centerMz;
    private volatile int generation;

    private final ExecutorService hydrator = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "wayfarer-minimap-hydrate");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });

    public void setCaveActive(boolean caveActive) {
        this.caveActive = caveActive;
    }

    public boolean isCaveActive() {
        return caveActive;
    }

    public void setSources(TileSource surfaceSource, TileSource caveSource) {
        this.surfaceSource = surfaceSource;
        this.caveSource = caveSource;
        generation++;
        surfaceHydrated.clear();
        caveHydrated.clear();
    }

    public void setCenter(int mx, int mz) {
        this.centerMx = mx;
        this.centerMz = mz;
    }

    private ConcurrentHashMap<MinimapChunkKey, MinimapChunkData> layer(boolean caveLayer) {
        return caveLayer ? cave : surface;
    }

    public MinimapChunkData getIfPresent(MinimapChunkKey key) {
        return layer(caveActive).get(key);
    }

    public boolean hasChunkTile(int chunkX, int chunkZ, boolean caveLayer) {
        MinimapChunkData d = layer(caveLayer).get(MinimapChunkKey.fromChunk(chunkX, chunkZ));
        return d != null && d.hasChunkTile(chunkX, chunkZ);
    }

    private MinimapChunkData getOrCreate(boolean caveLayer, MinimapChunkKey key) {
        var chunks = layer(caveLayer);
        MinimapChunkData existing = chunks.get(key);
        if (existing != null) return existing;
        MinimapChunkData fresh = new MinimapChunkData(key);
        MinimapChunkData prev = chunks.putIfAbsent(key, fresh);
        if (chunks.size() > MAX_CHUNKS) evictFar(caveLayer);
        return prev != null ? prev : fresh;
    }

    public void putChunkTile(int chunkX, int chunkZ, int[] tile16) {
        putChunkTile(chunkX, chunkZ, tile16, caveActive);
    }

    public void putChunkTile(int chunkX, int chunkZ, int[] tile16, boolean caveLayer) {
        getOrCreate(caveLayer, MinimapChunkKey.fromChunk(chunkX, chunkZ)).putChunkTile(chunkX, chunkZ, tile16);
    }

    public void requestHydrate(MinimapChunkKey key) {
        final boolean caveLayer = caveActive;
        final TileSource source = caveLayer ? caveSource : surfaceSource;
        if (source == null) return;
        var attempted = caveLayer ? caveHydrated : surfaceHydrated;
        if (attempted.putIfAbsent(key, Boolean.TRUE) != null) return;
        final int gen = generation;
        try {
            hydrator.execute(() -> hydrate(caveLayer, key, source, gen));
        } catch (RuntimeException rejected) {
            attempted.remove(key);
        }
    }

    private void hydrate(boolean caveLayer, MinimapChunkKey key, TileSource source, int gen) {
        try {
            int per = MinimapChunkKey.CHUNKS_PER_MINIMAP_CHUNK;
            int[] tmp = new int[16 * 16];
            MinimapChunkData data = layer(caveLayer).get(key);
            for (int lz = 0; lz < per; lz++) {
                for (int lx = 0; lx < per; lx++) {
                    if (gen != generation) return;
                    int cx = key.mx() * per + lx;
                    int cz = key.mz() * per + lz;
                    if (data != null && data.hasChunkTile(cx, cz)) continue;
                    if (!source.readChunkTile(cx, cz, tmp)) continue;
                    if (data == null) data = getOrCreate(caveLayer, key);
                    data.putChunkTileIfAbsent(cx, cz, tmp);
                }
            }
        } catch (Throwable t) {
            Wayfarer.LOGGER.warn("[wayfarer] minimap hydrate failed for {}", key, t);
            (caveLayer ? caveHydrated : surfaceHydrated).remove(key);
        }
    }

    public void clear() {
        generation++;
        surface.clear();
        cave.clear();
        surfaceHydrated.clear();
        caveHydrated.clear();
    }

    private void evictFar(boolean caveLayer) {
        var chunks = layer(caveLayer);
        var hydrated = caveLayer ? caveHydrated : surfaceHydrated;
        final int cmx = centerMx;
        final int cmz = centerMz;
        List<MinimapChunkKey> keys = new ArrayList<>(chunks.keySet());
        keys.sort((a, b) -> Integer.compare(dist(b, cmx, cmz), dist(a, cmx, cmz)));
        int removed = 0;
        for (MinimapChunkKey k : keys) {
            if (removed >= EVICT_BATCH) break;
            chunks.remove(k);
            hydrated.remove(k);
            removed++;
        }
    }

    private static int dist(MinimapChunkKey k, int cmx, int cmz) {
        return Math.max(Math.abs(k.mx() - cmx), Math.abs(k.mz() - cmz));
    }

    public void pruneFar(int centerMx, int centerMz, int radiusChunks) {
        pruneFar(surface, surfaceHydrated, centerMx, centerMz, radiusChunks);
        pruneFar(cave, caveHydrated, centerMx, centerMz, radiusChunks);
    }

    private static void pruneFar(ConcurrentHashMap<MinimapChunkKey, MinimapChunkData> chunks,
            ConcurrentHashMap<MinimapChunkKey, Boolean> hydrated,
            int centerMx, int centerMz, int radiusChunks) {
        for (MinimapChunkKey k : chunks.keySet()) {
            if (dist(k, centerMx, centerMz) > radiusChunks) {
                chunks.remove(k);
                hydrated.remove(k);
            }
        }
    }
}
