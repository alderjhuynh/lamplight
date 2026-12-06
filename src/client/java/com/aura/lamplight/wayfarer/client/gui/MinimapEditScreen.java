package com.aura.lamplight.wayfarer.client.gui;

import com.aura.lamplight.wayfarer.client.WayfarerClient;
import com.aura.lamplight.wayfarer.client.config.WayfarerConfig;
import com.aura.lamplight.wayfarer.client.input.MapKeybindings;
import com.aura.lamplight.wayfarer.client.minimap.MinimapLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class MinimapEditScreen extends Screen {
    private static final int HANDLE = 10;
    private static final int HIT = 14;

    private enum Drag { NONE, MOVE, CORNER }

    private final Screen parent;
    private final WayfarerConfig config;

    private Drag drag = Drag.NONE;
    private double grabOffsetX, grabOffsetY;
    private int anchorX, anchorY;
    private int cornerDirX, cornerDirY;

    private Button visibleButton;
    private boolean keyArmed;
    private int ticks;

    public MinimapEditScreen(Screen parent) {
        super(Component.literal("Edit Minimap"));
        this.parent = parent;
        this.config = WayfarerClient.CONFIG;
    }

    @Override
    protected void init() {
        int bw = 110;
        int gap = 6;
        int total = bw * 3 + gap * 2;
        int x = width / 2 - total / 2;
        int y = height - 28;
        visibleButton = addRenderableWidget(Button.builder(visibleLabel(), b -> {
            config.minimapEnabled = !config.minimapEnabled;
            b.setMessage(visibleLabel());
        }).bounds(x, y, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reset"), b -> resetLayout())
                .bounds(x + bw + gap, y, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x + (bw + gap) * 2, y, bw, 20).build());
    }

    private Component visibleLabel() {
        return Component.literal(config.minimapEnabled ? "Minimap: Shown" : "Minimap: Hidden");
    }

    private void resetLayout() {
        config.minimapSize = 128;
        config.minimapPosX = 0.0;
        config.minimapPosY = 0.0;
        config.minimapZoom = 1.0;
        config.minimapEnabled = true;
        if (visibleButton != null) visibleButton.setMessage(visibleLabel());
    }

    private MinimapLayout layout() {
        return MinimapLayout.compute(config, width, height);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x40000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        var mc = Minecraft.getInstance();
        MinimapLayout l = layout();

        boolean drewMap = false;
        if (config.minimapEnabled) {
            float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            try {
                if (WayfarerClient.minimapRenderer().canDraw()) {
                    WayfarerClient.minimapRenderer().draw(g, l, partial);
                    drewMap = true;
                }
            } catch (Throwable ignored) {}
        }
        if (!drewMap) {
            g.fill(l.x(), l.y(), l.x() + l.size(), l.y() + l.size(), 0x55000000);
            String ghost = config.minimapEnabled ? "Minimap" : "Hidden";
            g.centeredText(font, ghost, l.x() + l.size() / 2, l.y() + l.size() / 2 - font.lineHeight / 2, 0xFFAAAAAA);
        }

        boolean hover = inside(mouseX, mouseY, l) || drag != Drag.NONE;
        int outline = drag != Drag.NONE ? 0xFFFFE08A : hover ? 0xFFFFFFFF : 0xAAFFFFFF;
        g.outline(l.x() - 3, l.y() - 3, l.size() + 6, l.size() + 6, outline);
        drawHandles(g, l, mouseX, mouseY);

        g.centeredText(font, "Map Conf",
                width / 2, 8, 0xFFFFFFFF);
        String info = l.size() + "px   zoom " + String.format("%.2fx", config.minimapZoom);
        g.centeredText(font, info, width / 2, 20, 0xFFCCCCCC);

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void drawHandles(GuiGraphicsExtractor g, MinimapLayout l, int mx, int my) {
        int[][] corners = cornerPoints(l);
        for (int[] c : corners) {
            boolean hot = Math.abs(mx - c[0]) <= HIT / 2 && Math.abs(my - c[1]) <= HIT / 2;
            int half = HANDLE / 2;
            g.fill(c[0] - half, c[1] - half, c[0] + half, c[1] + half, hot || drag == Drag.CORNER ? 0xFFFFE08A : 0xFFFFFFFF);
            g.outline(c[0] - half, c[1] - half, HANDLE, HANDLE, 0xFF000000);
        }
    }

    private static int[][] cornerPoints(MinimapLayout l) {
        int x0 = l.x() - 2, y0 = l.y() - 2, x1 = l.x() + l.size() + 2, y1 = l.y() + l.size() + 2;
        return new int[][]{{x0, y0}, {x1, y0}, {x0, y1}, {x1, y1}};
    }

    private static boolean inside(double mx, double my, MinimapLayout l) {
        return mx >= l.x() && my >= l.y() && mx < l.x() + l.size() && my < l.y() + l.size();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (event.button() != 0) return false;
        MinimapLayout l = layout();
        double mx = event.x(), my = event.y();

        int[][] corners = cornerPoints(l);
        for (int i = 0; i < corners.length; i++) {
            if (Math.abs(mx - corners[i][0]) <= HIT / 2.0 && Math.abs(my - corners[i][1]) <= HIT / 2.0) {
                drag = Drag.CORNER;
                int opposite = 3 - i;
                anchorX = opposite % 2 == 0 ? l.x() - 2 : l.x() + l.size() + 2;
                anchorY = opposite / 2 == 0 ? l.y() - 2 : l.y() + l.size() + 2;
                cornerDirX = i % 2 == 0 ? -1 : 1;
                cornerDirY = i / 2 == 0 ? -1 : 1;
                return true;
            }
        }
        if (inside(mx, my, l)) {
            drag = Drag.MOVE;
            grabOffsetX = mx - l.x();
            grabOffsetY = my - l.y();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (drag == Drag.MOVE) {
            MinimapLayout l = layout();
            int nx = (int) Math.round(event.x() - grabOffsetX);
            int ny = (int) Math.round(event.y() - grabOffsetY);
            MinimapLayout.store(config, nx, ny, l.size(), width, height);
            return true;
        }
        if (drag == Drag.CORNER) {
            double rx = (event.x() - anchorX) * cornerDirX;
            double ry = (event.y() - anchorY) * cornerDirY;
            int size = MinimapLayout.clampSize((int) Math.round(Math.max(rx, ry)) - 4, width, height);
            int frame = size + 4;
            int nx = (cornerDirX > 0 ? anchorX : anchorX - frame) + 2;
            int ny = (cornerDirY > 0 ? anchorY : anchorY - frame) + 2;
            MinimapLayout.store(config, nx, ny, size, width, height);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0 && drag != Drag.NONE) {
            drag = Drag.NONE;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inside(mouseX, mouseY, layout())) {
            config.minimapZoom = Mth.clamp(config.minimapZoom * Math.pow(1.15, scrollY), 0.25, 8.0);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void tick() {
        if (++ticks > 12) keyArmed = true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (MapKeybindings.EDIT_MINIMAP.matches(event)) keyArmed = true;
        return super.keyReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean editKey = keyArmed && MapKeybindings.EDIT_MINIMAP.matches(event);
        if (editKey || event.key() == 256 || event.key() == 257) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        config.save();
        Minecraft.getInstance().setScreenAndShow(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
