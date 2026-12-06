package com.aura.lamplight.wayfarer.client.minimap;

import com.aura.lamplight.wayfarer.client.config.WayfarerConfig;

public record MinimapLayout(int x, int y, int size) {
    public static final int MARGIN = 8;
    public static final int MIN_SIZE = 64;
    public static final int MAX_SIZE = 384;
    private static final int LABEL_ROOM = 14;

    public static int maxSizeFor(int screenW, int screenH) {
        int fit = Math.min(screenW, screenH) - 2 * MARGIN - LABEL_ROOM;
        return Math.max(MIN_SIZE, Math.min(MAX_SIZE, fit));
    }

    public static int clampSize(int size, int screenW, int screenH) {
        return Math.max(MIN_SIZE, Math.min(maxSizeFor(screenW, screenH), size));
    }

    public static MinimapLayout compute(WayfarerConfig cfg, int screenW, int screenH) {
        int size = clampSize(cfg.minimapSize, screenW, screenH);
        int freeW = Math.max(0, screenW - size - 2 * MARGIN);
        int freeH = Math.max(0, screenH - size - 2 * MARGIN - LABEL_ROOM);
        int x = MARGIN + (int) Math.round(clamp01(cfg.minimapPosX) * freeW);
        int y = MARGIN + (int) Math.round(clamp01(cfg.minimapPosY) * freeH);
        return new MinimapLayout(x, y, size);
    }

    public static void store(WayfarerConfig cfg, int x, int y, int size, int screenW, int screenH) {
        size = clampSize(size, screenW, screenH);
        int freeW = Math.max(0, screenW - size - 2 * MARGIN);
        int freeH = Math.max(0, screenH - size - 2 * MARGIN - LABEL_ROOM);
        cfg.minimapSize = size;
        cfg.minimapPosX = freeW == 0 ? 0.0 : clamp01((x - MARGIN) / (double) freeW);
        cfg.minimapPosY = freeH == 0 ? 0.0 : clamp01((y - MARGIN) / (double) freeH);
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
