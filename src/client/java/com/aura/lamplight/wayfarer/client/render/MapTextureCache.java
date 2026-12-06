package com.aura.lamplight.wayfarer.client.render;

import com.aura.lamplight.wayfarer.Wayfarer;
import com.aura.lamplight.wayfarer.client.storage.MapRegionData;
import com.aura.lamplight.wayfarer.client.storage.RegionFileStorage;
import com.aura.lamplight.wayfarer.client.storage.RegionPos;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MapTextureCache {
    private static final int MAX_CREATES_PER_FRAME = 3;
    private static final int MAX_UPDATES_PER_FRAME = 4;
    private static final long UNUSED_FRAMES_BEFORE_RELEASE = 600;
    private static final int SIZE = RegionPos.REGION_PIXEL_SIZE;

    private static final ExecutorService LOADER = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "wayfarer-region-loader");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });

    private final RegionFileStorage storage;
    private final String namespace;
    private final Map<RegionPos, Entry> entries = new HashMap<>();
    private final Set<RegionPos> pendingLoad = new HashSet<>();
    private final int[] scratch = new int[SIZE * SIZE];
    private final BitSet changedTiles = new BitSet(MapRegionData.TILE_COUNT);
    private int createsThisFrame;
    private int updatesThisFrame;
    private long frameId;

    private static final class Entry {
        final DynamicTexture texture;
        final Identifier id;
        MapRegionData data;
        long version;
        long lastUsedFrame;

        Entry(DynamicTexture texture, Identifier id, MapRegionData data, long version, long frame) {
            this.texture = texture;
            this.id = id;
            this.data = data;
            this.version = version;
            this.lastUsedFrame = frame;
        }
    }

    public MapTextureCache(RegionFileStorage storage) {
        this(storage, "map");
    }

    public MapTextureCache(RegionFileStorage storage, String namespace) {
        this.storage = storage;
        this.namespace = namespace;
    }

    public void beginFrame() {
        createsThisFrame = 0;
        updatesThisFrame = 0;
        frameId++;
    }

    public void reserve(int visibleRegions) {
        storage.ensureCapacity(visibleRegions + 24);
    }

    public void endFrame() {
        if ((frameId & 63) != 0) return;
        for (Iterator<Map.Entry<RegionPos, Entry>> it = entries.entrySet().iterator(); it.hasNext(); ) {
            Entry e = it.next().getValue();
            if (frameId - e.lastUsedFrame > UNUSED_FRAMES_BEFORE_RELEASE) {
                release(e);
                it.remove();
            }
        }
    }

    public Identifier getOrUpload(RegionPos pos) {
        Entry e = entries.get(pos);
        MapRegionData data = storage.getIfCached(pos);
        if (data == null) {
            if (!storage.isKnownAbsent(pos)) requestLoadAsync(pos);
            if (e == null) return null;
            e.lastUsedFrame = frameId;
            return e.id;
        }

        if (e == null) {
            if (createsThisFrame >= MAX_CREATES_PER_FRAME) return null;
            createsThisFrame++;
            DynamicTexture tex = new DynamicTexture(() -> "wayfarer region", SIZE, SIZE, true);
            Identifier id = Wayfarer.id(namespace + "/r_" + pos.rx() + "_" + pos.rz());
            Minecraft.getInstance().getTextureManager().register(id, tex);
            e = new Entry(tex, id, data, -1, frameId);
            entries.put(pos, e);
            sync(e, data, true);
            return e.id;
        }

        e.lastUsedFrame = frameId;
        boolean replaced = e.data != data;
        if ((replaced || data.version() != e.version) && updatesThisFrame < MAX_UPDATES_PER_FRAME) {
            updatesThisFrame++;
            sync(e, data, replaced);
        }
        return e.id;
    }

    private void sync(Entry e, MapRegionData data, boolean full) {
        NativeImage img = e.texture.getPixels();
        if (img == null) return;
        long since = full ? -1L : e.version;
        long newVersion = data.syncInto(since, scratch, changedTiles);
        if (full) {
            for (int y = 0; y < SIZE; y++) {
                int row = y * SIZE;
                for (int x = 0; x < SIZE; x++) {
                    img.setPixelABGR(x, y, abgrFromArgb(scratch[row + x]));
                }
            }
        } else {
            if (changedTiles.isEmpty()) {
                e.version = newVersion;
                return;
            }
            for (int idx = changedTiles.nextSetBit(0); idx >= 0; idx = changedTiles.nextSetBit(idx + 1)) {
                int basePx = (idx % RegionPos.REGION_CHUNK_SIZE) * 16;
                int basePz = (idx / RegionPos.REGION_CHUNK_SIZE) * 16;
                for (int dz = 0; dz < 16; dz++) {
                    int row = (basePz + dz) * SIZE + basePx;
                    for (int dx = 0; dx < 16; dx++) {
                        img.setPixelABGR(basePx + dx, basePz + dz, abgrFromArgb(scratch[row + dx]));
                    }
                }
            }
        }
        try {
            e.texture.upload();
            e.version = newVersion;
            e.data = data;
        } catch (Exception ex) {
            Wayfarer.LOGGER.warn("[wayfarer] map texture upload failed for {}", e.id, ex);
        }
    }

    private void requestLoadAsync(RegionPos pos) {
        synchronized (pendingLoad) {
            if (!pendingLoad.add(pos)) return;
        }
        LOADER.execute(() -> {
            try {
                storage.loadExisting(pos);
            } catch (Throwable t) {
                Wayfarer.LOGGER.warn("[wayfarer] region load failed {}", pos, t);
            } finally {
                synchronized (pendingLoad) {
                    pendingLoad.remove(pos);
                }
            }
        });
    }

    public void close() {
        for (Entry e : entries.values()) release(e);
        entries.clear();
    }

    private static void release(Entry e) {
        var tm = Minecraft.getInstance().getTextureManager();
        try { tm.release(e.id); } catch (Exception ignored) {}
    }

    private static int abgrFromArgb(int argb) {
        int a = (argb >> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return (a << 24) | (b << 16) | (g << 8) | r;
    }
}
