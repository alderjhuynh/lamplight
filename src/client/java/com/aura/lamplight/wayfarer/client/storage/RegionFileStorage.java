package com.aura.lamplight.wayfarer.client.storage;

import com.aura.lamplight.wayfarer.Wayfarer;
import net.fabricmc.loader.api.FabricLoader;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class RegionFileStorage {
    private static final String ROOT_DIR_NAME = "lamplight";
    private static final int MAGIC = 0x4155524D;
    private static final byte VERSION = 2;
    private static final int REGION_SIZE = RegionPos.REGION_PIXEL_SIZE;
    private static final int PIXEL_COUNT = REGION_SIZE * REGION_SIZE;

    private final Path dimRoot;
    private final boolean cave;
    private final Map<RegionPos, MapRegionData> cache = new ConcurrentHashMap<>();
    private final Map<RegionPos, Long> lastAccess = new ConcurrentHashMap<>();
    private final Set<RegionPos> knownAbsent = ConcurrentHashMap.newKeySet();
    private final Object loadLock = new Object();
    private static final int BASE_CACHED_REGIONS = 96;
    private volatile int wantedCapacity = BASE_CACHED_REGIONS;

    public RegionFileStorage(String worldId, String dimId) {
        this(worldId, dimId, false);
    }

    public RegionFileStorage(String worldId, String dimId, boolean cave) {
        this.cave = cave;
        Path gameDir = FabricLoader.getInstance().getGameDir();
        String dirName = cave ? dimId + "__cave" : dimId;
        Path root = gameDir.resolve("aura").resolve(ROOT_DIR_NAME).resolve(sanitize(worldId)).resolve(sanitize(dirName));
        this.dimRoot = root;
        try { Files.createDirectories(root); } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public boolean isCave() { return cave; }

    public Path dimRoot() { return dimRoot; }

    public MapRegionData getIfCached(RegionPos pos) {
        MapRegionData d = cache.get(pos);
        if (d != null) lastAccess.put(pos, System.nanoTime());
        return d;
    }

    public boolean isKnownAbsent(RegionPos pos) {
        return knownAbsent.contains(pos) && !cache.containsKey(pos);
    }

    public void ensureCapacity(int regions) {
        wantedCapacity = Math.max(BASE_CACHED_REGIONS, regions);
    }

    public MapRegionData loadExisting(RegionPos pos) {
        MapRegionData cached = cache.get(pos);
        if (cached != null) { lastAccess.put(pos, System.nanoTime()); return cached; }
        synchronized (loadLock) {
            cached = cache.get(pos);
            if (cached != null) { lastAccess.put(pos, System.nanoTime()); return cached; }
            MapRegionData loaded = loadFromDisk(pos);
            if (loaded == null) {
                knownAbsent.add(pos);
                return null;
            }
            cache.put(pos, loaded);
            knownAbsent.remove(pos);
            lastAccess.put(pos, System.nanoTime());
            evictIfNeeded();
            return loaded;
        }
    }

    public MapRegionData getOrLoad(RegionPos pos) {
        MapRegionData cached = cache.get(pos);
        if (cached != null) { lastAccess.put(pos, System.nanoTime()); return cached; }
        synchronized (loadLock) {
            return getOrLoadLocked(pos);
        }
    }

    private MapRegionData getOrLoadLocked(RegionPos pos) {
        MapRegionData cached = cache.get(pos);
        if (cached != null) { lastAccess.put(pos, System.nanoTime()); return cached; }
        MapRegionData region = loadFromDisk(pos);
        if (region == null) region = new MapRegionData(pos);
        cache.put(pos, region);
        knownAbsent.remove(pos);
        lastAccess.put(pos, System.nanoTime());
        evictIfNeeded();
        return region;
    }

    private void evictIfNeeded() {
        int cap = wantedCapacity;
        int guard = 0;
        while (cache.size() > cap && guard++ < 64) {
            RegionPos oldest = null;
            long oldestT = Long.MAX_VALUE;
            for (Map.Entry<RegionPos, Long> e : lastAccess.entrySet()) {
                MapRegionData d = cache.get(e.getKey());
                if (d != null && d.isDirty()) continue;
                if (e.getValue() < oldestT) { oldestT = e.getValue(); oldest = e.getKey(); }
            }
            if (oldest == null) return;
            cache.remove(oldest);
            lastAccess.remove(oldest);
        }
    }

    public void putChunkTile(int chunkX, int chunkZ, int[] tile16) {
        RegionPos rp = RegionPos.fromChunk(chunkX, chunkZ);
        synchronized (loadLock) {
            getOrLoadLocked(rp).putChunkTile(chunkX, chunkZ, tile16);
        }
    }

    public boolean readChunkTile(int chunkX, int chunkZ, int[] out16) {
        MapRegionData region = loadExisting(RegionPos.fromChunk(chunkX, chunkZ));
        return region != null && region.readChunkTile(chunkX, chunkZ, out16);
    }

    private volatile long lastFlushMs = 0;
    private static final long FLUSH_THROTTLE_MS = 12000;

    public void flushDirty() {
        long now = System.currentTimeMillis();
        if (now - lastFlushMs < FLUSH_THROTTLE_MS) return;
        flushDirtyForced();
    }

    public void flushDirtyForced() {
        for (Map.Entry<RegionPos, MapRegionData> e : cache.entrySet()) {
            flushOne(e.getValue());
        }
        lastFlushMs = System.currentTimeMillis();
    }

    private void flushOne(MapRegionData d) {
        if (!d.isDirty()) return;
        d.clearSaveFlag();
        if (!saveToDisk(d)) d.markDirty();
    }

    public void flushRegion(RegionPos pos) {
        MapRegionData d = cache.get(pos);
        if (d != null) flushOne(d);
    }

    private Path binPath(RegionPos pos) { return dimRoot.resolve("r." + pos.rx() + "." + pos.rz() + ".bin"); }
    private Path pngPath(RegionPos pos) { return dimRoot.resolve(pos.fileName()); }

    private MapRegionData loadFromDisk(RegionPos pos) {
        Path bin = binPath(pos);
        if (Files.exists(bin)) {
            try { return loadBinary(bin, pos); } catch (IOException e) {
                Wayfarer.LOGGER.warn("[wayfarer] failed to load bin {}", bin, e);
            }
        }
        Path png = pngPath(pos);
        if (Files.exists(png)) {
            try { return loadPng(png, pos); } catch (IOException e) {
                Wayfarer.LOGGER.warn("[wayfarer] failed to load png {}", png, e);
            }
        }
        return null;
    }

    private MapRegionData loadBinary(Path file, RegionPos pos) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            int magic = in.readInt();
            if (magic != MAGIC) throw new IOException("bad magic " + Integer.toHexString(magic));
            byte ver = in.readByte();
            if (ver != VERSION) throw new IOException("bad version " + ver);
            int size = in.readInt();
            if (size != REGION_SIZE) throw new IOException("bad size " + size);
            int[] pixels = new int[PIXEL_COUNT];

            byte[] bytes = new byte[PIXEL_COUNT * 4];
            in.readFully(bytes);
            ByteBuffer bb = ByteBuffer.wrap(bytes);
            for (int i = 0; i < PIXEL_COUNT; i++) pixels[i] = bb.getInt();
            return new MapRegionData(pos, pixels);
        }
    }

    private MapRegionData loadPng(Path file, RegionPos pos) throws IOException {
        BufferedImage img = ImageIO.read(file.toFile());
        if (img == null) throw new IOException("ImageIO null");
        if (img.getWidth() != REGION_SIZE || img.getHeight() != REGION_SIZE) {
            Wayfarer.LOGGER.warn("[wayfarer] unexpected png size {}x{} {}", img.getWidth(), img.getHeight(), file);
            throw new IOException("bad png size");
        }
        int[] pixels = new int[PIXEL_COUNT];
        img.getRGB(0, 0, REGION_SIZE, REGION_SIZE, pixels, 0, REGION_SIZE);

        MapRegionData data = new MapRegionData(pos, pixels);
        data.markDirty();
        return data;
    }

    private static final ThreadLocal<ByteBuffer> SAVE_BUFFER = ThreadLocal.withInitial(() -> ByteBuffer.allocate(PIXEL_COUNT * 4));
    private static final ThreadLocal<int[]> SAVE_PIXELS = ThreadLocal.withInitial(() -> new int[PIXEL_COUNT]);

    private boolean saveToDisk(MapRegionData data) {
        Path file = binPath(data.pos);
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            int[] pixels = SAVE_PIXELS.get();
            data.copyPixels(pixels);
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
                out.writeInt(MAGIC);
                out.writeByte(VERSION);
                out.writeInt(REGION_SIZE);
                ByteBuffer bb = SAVE_BUFFER.get();
                bb.clear();
                for (int p : pixels) bb.putInt(p);
                out.write(bb.array(), 0, bb.position());
                out.flush();
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            Path legacyPng = pngPath(data.pos);
            if (Files.exists(legacyPng)) {
                try { Files.deleteIfExists(legacyPng); } catch (IOException ignored) {}
            }
            return true;
        } catch (IOException e) {
            Wayfarer.LOGGER.warn("[wayfarer] failed to save bin {}", file, e);
            try { Files.deleteIfExists(tmp); } catch (IOException ignored) {}
            return false;
        }
    }

    private static String sanitize(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            if (c == '/' || c == '\\' || c == ':' || c == '*' || c == '?' || c == '"' || c == '<' || c == '>' || c == '|') sb.append('_');
            else sb.append(c);
        }
        String out = sb.toString();
        if (out.length() > 64) out = out.substring(0, 64);
        if (out.isEmpty()) out = "default";
        return out;
    }
}
