package com.aura.lamplight.wayfarer.client.minimap;

import com.aura.lamplight.wayfarer.Wayfarer;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public final class MinimapTextureCache {
    private static final int MAX_CREATES_PER_FRAME = 6;
    private static final int MAX_UPDATES_PER_FRAME = 8;
    private static final int TEX_SIZE = MinimapChunkData.SIZE;

    private final MinimapDataStore store;
    private final int[] scratch = new int[TEX_SIZE * TEX_SIZE];

    private static final class Entry {
        final DynamicTexture texture;
        final Identifier id;
        MinimapChunkData data;
        long version;

        Entry(DynamicTexture texture, Identifier id, MinimapChunkData data, long version) {
            this.texture = texture;
            this.id = id;
            this.data = data;
            this.version = version;
        }
    }

    private final Map<MinimapChunkKey, Entry> entries = new HashMap<>();
    private int createsThisFrame;
    private int updatesThisFrame;

    public MinimapTextureCache(MinimapDataStore store) {
        this.store = store;
    }

    public void beginFrame() {
        createsThisFrame = 0;
        updatesThisFrame = 0;
    }

    public Identifier getOrUpload(MinimapChunkKey key) {
        store.requestHydrate(key);

        MinimapChunkData data = store.getIfPresent(key);
        Entry e = entries.get(key);
        if (data == null || !data.hasSomething()) {
            return e != null ? e.id : null;
        }

        if (e == null) {
            if (createsThisFrame >= MAX_CREATES_PER_FRAME) return null;
            createsThisFrame++;
            DynamicTexture tex = new DynamicTexture(() -> "wayfarer minimap chunk", TEX_SIZE, TEX_SIZE, true);
            Identifier id = Wayfarer.id("minimap/c_" + key.mx() + "_" + key.mz());
            Minecraft.getInstance().getTextureManager().register(id, tex);
            e = new Entry(tex, id, data, -1);
            entries.put(key, e);
            refresh(e, data);
            return e.id;
        }

        if ((e.data != data || e.version != data.version()) && updatesThisFrame < MAX_UPDATES_PER_FRAME) {
            updatesThisFrame++;
            refresh(e, data);
        }
        return e.id;
    }

    private void refresh(Entry e, MinimapChunkData data) {
        try {
            NativeImage img = e.texture.getPixels();
            if (img == null) return;
            long v = data.copyPixels(scratch);
            for (int y = 0; y < TEX_SIZE; y++) {
                int row = y * TEX_SIZE;
                for (int x = 0; x < TEX_SIZE; x++) {
                    img.setPixelABGR(x, y, abgrFromArgb(scratch[row + x]));
                }
            }
            e.texture.upload();
            e.version = v;
            e.data = data;
        } catch (Exception ex) {
            Wayfarer.LOGGER.warn("[wayfarer] minimap chunk upload failed", ex);
        }
    }

    public void prune(MinimapProcessor.ChunkRange visible) {
        entries.entrySet().removeIf(en -> {
            MinimapChunkKey k = en.getKey();
            boolean outside = k.mx() < visible.minMx() - 1 || k.mx() > visible.maxMx() + 1
                    || k.mz() < visible.minMz() - 1 || k.mz() > visible.maxMz() + 1;
            if (outside) release(en.getValue());
            return outside;
        });
    }

    public void clear() {
        for (Entry e : entries.values()) release(e);
        entries.clear();
    }

    private static void release(Entry e) {
        try { Minecraft.getInstance().getTextureManager().release(e.id); } catch (Exception ignored) {}
    }

    private static int abgrFromArgb(int argb) {
        int a = (argb >> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return (a << 24) | (b << 16) | (g << 8) | r;
    }
}
