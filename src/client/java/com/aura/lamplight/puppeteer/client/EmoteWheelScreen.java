package com.aura.lamplight.puppeteer.client;

import com.aura.lamplight.puppeteer.emote.Emote;
import com.aura.lamplight.puppeteer.emote.Emotes;
import com.aura.lamplight.puppeteer.network.EmoteRequestPayload;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

public class EmoteWheelScreen extends Screen {

    private static final int BOX_SIZE = 64;
    private static final int GAP = 4;
    private static final int LIST_COLUMNS = 4;
    private static final int FILL = 0x80404040;
    private static final int FILL_HOVERED = 0xA0505050;
    private static final int OUTLINE = 0xFF8A8A8A;
    private static final int OUTLINE_HOVERED = 0xFFD8D8D8;
    private static final int LIST_CELL_OFFSET = EmoteSlots.COUNT;

    private static final int[][] SLOT_GRID = {
        {-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}
    };

    private final List<@Nullable Emote> choices = new ArrayList<>();

    private int editingSlot = -1;
    private boolean pinned;
    private boolean keyWasReleased;
    private boolean closeArmed;
    private int scrollRow;
    private int hovered = -1;
    private long hoverStartedAt;

    public EmoteWheelScreen() {
        super(Component.translatable("gui.lamplight.emote.wheel_title"));
        this.choices.add(null);
        this.choices.addAll(Emotes.all());
    }

    @Override
    public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float partialTick) {
        this.minecraft.gui.hud.extractDeferredSubtitles();
    }

    @Override
    public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);

        int under = this.editingSlot < 0 ? this.slotAt(mouseX, mouseY) : this.choiceAt(mouseX, mouseY);
        if (under != this.hovered) {
            this.hovered = under;
            this.hoverStartedAt = Util.getMillis();
        }
        if (this.editingSlot < 0) {
            this.drawSlots(g);
        } else {
            this.drawList(g);
        }
    }

    private void drawSlots(final GuiGraphicsExtractor g) {
        Emote active = EmoteClient.activeEmote();
        for (int slot = 0; slot < EmoteSlots.COUNT; slot++) {
            int x = this.slotX(slot);
            int y = this.slotY(slot);
            boolean hover = slot == this.hovered;
            this.drawBox(g, x, y, hover);
            Emote emote = EmoteSlots.get(slot);
            if (emote != null) {
                this.drawPreview(g, emote, slot, x, y, hover);
            }
        }

        int bottom = this.height / 2 + BOX_SIZE * 3 / 2 + GAP + 4;
        Emote pointed = this.hovered < 0 ? null : EmoteSlots.get(this.hovered);
        if (pointed != null) {
            Component name = Component.translatable(pointed.translationKey());
            boolean stops = pointed.type() == Emote.Type.HELD && pointed.equals(active);
            g.centeredText(this.font,
                stops ? Component.translatable("gui.lamplight.emote.stop", name) : name,
                this.width / 2, bottom, 0xFFFFFFFF);
        }
        if (this.pinned) {
            g.centeredText(this.font,
                Component.translatable("gui.lamplight.emote.edit_hint", EmoteKeys.WHEEL.getTranslatedKeyMessage()),
                this.width / 2, bottom + 11, 0xFFAAAAAA);
        }
    }

    private void drawList(final GuiGraphicsExtractor g) {
        g.centeredText(this.font, Component.translatable("gui.lamplight.emote.pick"),
            this.width / 2, this.listTop() - 14, 0xFFFFFFFF);
        Emote bound = EmoteSlots.get(this.editingSlot);
        int first = this.scrollRow * LIST_COLUMNS;
        int last = Math.min(this.choices.size(), first + this.visibleRows() * LIST_COLUMNS);
        for (int i = first; i < last; i++) {
            int x = this.choiceX(i);
            int y = this.choiceY(i);
            boolean hover = i == this.hovered;
            Emote emote = this.choices.get(i);
            this.drawBox(g, x, y, hover || emote != null && emote.equals(bound));
            Component name = emote == null
                ? Component.translatable("gui.lamplight.emote.none")
                : Component.translatable(emote.translationKey());
            if (emote != null) {
                this.drawPreview(g, emote, LIST_CELL_OFFSET + i - first, x, y, hover);
            }
            g.centeredText(this.font, name, x + BOX_SIZE / 2,
                emote == null ? y + BOX_SIZE / 2 - 4 : y + BOX_SIZE - 10, 0xFFFFFFFF);
        }
    }

    private void drawBox(final GuiGraphicsExtractor g, final int x, final int y, final boolean highlight) {
        g.fill(x, y, x + BOX_SIZE, y + BOX_SIZE, highlight ? FILL_HOVERED : FILL);
        g.outline(x, y, BOX_SIZE, BOX_SIZE, highlight ? OUTLINE_HOVERED : OUTLINE);
    }

    private void drawPreview(
        final GuiGraphicsExtractor g, final Emote emote, final int cell, final int x, final int y, final boolean hover
    ) {
        float phase = hover
            ? EmotePreview.animatedPhase(emote, (Util.getMillis() - this.hoverStartedAt) / 50.0F)
            : emote.previewTick();
        EmotePreview.draw(g, emote, phase, cell, x + 1, y + 1, x + BOX_SIZE - 1, y + BOX_SIZE - 1);
    }

    private int slotX(final int slot) {
        return this.width / 2 - BOX_SIZE / 2 + SLOT_GRID[slot][0] * (BOX_SIZE + GAP);
    }

    private int slotY(final int slot) {
        return this.height / 2 - BOX_SIZE / 2 + SLOT_GRID[slot][1] * (BOX_SIZE + GAP);
    }

    private int slotAt(final double mouseX, final double mouseY) {
        for (int slot = 0; slot < EmoteSlots.COUNT; slot++) {
            if (inBox(mouseX, mouseY, this.slotX(slot), this.slotY(slot))) {
                return slot;
            }
        }
        return -1;
    }

    private int rows() {
        return (this.choices.size() + LIST_COLUMNS - 1) / LIST_COLUMNS;
    }

    private int visibleRows() {
        return Math.max(1, Math.min(this.rows(), (this.height - 40) / (BOX_SIZE + GAP)));
    }

    private int listTop() {
        return (this.height - (this.visibleRows() * (BOX_SIZE + GAP) - GAP)) / 2;
    }

    private int choiceX(final int index) {
        int gridWidth = LIST_COLUMNS * (BOX_SIZE + GAP) - GAP;
        return (this.width - gridWidth) / 2 + index % LIST_COLUMNS * (BOX_SIZE + GAP);
    }

    private int choiceY(final int index) {
        return this.listTop() + (index / LIST_COLUMNS - this.scrollRow) * (BOX_SIZE + GAP);
    }

    private int choiceAt(final double mouseX, final double mouseY) {
        int first = this.scrollRow * LIST_COLUMNS;
        int last = Math.min(this.choices.size(), first + this.visibleRows() * LIST_COLUMNS);
        for (int i = first; i < last; i++) {
            if (inBox(mouseX, mouseY, this.choiceX(i), this.choiceY(i))) {
                return i;
            }
        }
        return -1;
    }

    private static boolean inBox(final double mouseX, final double mouseY, final int x, final int y) {
        return mouseX >= x && mouseX < x + BOX_SIZE && mouseY >= y && mouseY < y + BOX_SIZE;
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
        if (this.editingSlot >= 0 && scrollY != 0.0D) {
            int max = this.rows() - this.visibleRows();
            this.scrollRow = Math.max(0, Math.min(max, this.scrollRow - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (this.keyWasReleased && EmoteKeys.WHEEL.matchesMouse(event)) {
            this.closeArmed = true;
            return true;
        }
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        if (this.editingSlot < 0) {
            int slot = this.slotAt(event.x(), event.y());
            if (slot >= 0) {
                this.editingSlot = slot;
                this.pinned = true;
                this.scrollRow = 0;
                this.hovered = -1;
            }
        } else {
            int choice = this.choiceAt(event.x(), event.y());
            if (choice >= 0) {
                EmoteSlots.set(this.editingSlot, this.choices.get(choice));
                this.leaveList();
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(final KeyEvent event) {
        if (EmoteKeys.WHEEL.matches(event)) {
            this.closeArmed = this.keyWasReleased;
            return true;
        }
        if (event.isEscape() && this.editingSlot >= 0) {
            this.leaveList();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(final KeyEvent event) {
        if (EmoteKeys.WHEEL.matches(event)) {
            this.wheelReleased();
            return true;
        }
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseReleased(final MouseButtonEvent event) {
        if (EmoteKeys.WHEEL.matchesMouse(event)) {
            this.wheelReleased();
            return true;
        }
        return super.mouseReleased(event);
    }

    private void wheelReleased() {
        this.keyWasReleased = true;
        if (!this.pinned) {
            Emote emote = this.hovered < 0 ? null : EmoteSlots.get(this.hovered);
            if (emote != null) {
                ClientPlayNetworking.send(new EmoteRequestPayload(emote.id()));
            }
            this.onClose();
        } else if (this.closeArmed) {
            this.onClose();
        }
    }

    private void leaveList() {
        this.editingSlot = -1;
        this.hovered = -1;
    }

    @Override
    public void onClose() {
        while (EmoteKeys.WHEEL.consumeClick()) {
        }
        this.minecraft.gui.setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
