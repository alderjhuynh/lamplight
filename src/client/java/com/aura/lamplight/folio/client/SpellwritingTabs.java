package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.item.ModItems;
import com.aura.lamplight.journeyman.client.ScreenTabs;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class SpellwritingTabs {
    public static final int ACTION_NONE = 0;
    public static final int ACTION_ENCHANT = 1;
    public static final int ACTION_SPELLWRITING = 2;

    public static final int TAB_ENCHANT = 0;
    public static final int TAB_SPELLWRITING = 1;
    private static final int STRIDE = ScreenTabs.COMPACT_STRIDE;

    private static final ItemStack ICON_ENCHANT = new ItemStack(Items.ENCHANTING_TABLE);
    private static final ItemStack ICON_SPELLWRITING = new ItemStack(ModItems.BLANK_SCROLL);

    private SpellwritingTabs() {
    }

    public static int hit(final double mouseX, final double mouseY, final int leftPos, final int topPos) {
        if (ScreenTabs.isOver(leftPos, topPos, TAB_ENCHANT, STRIDE, mouseX, mouseY)) {
            return ACTION_ENCHANT;
        }
        if (ScreenTabs.isOver(leftPos, topPos, TAB_SPELLWRITING, STRIDE, mouseX, mouseY)) {
            return ACTION_SPELLWRITING;
        }
        return ACTION_NONE;
    }

    public static void extract(final GuiGraphicsExtractor gfx, final Font font, final int leftPos, final int topPos,
                               final boolean spellwriting, final int mouseX, final int mouseY) {
        ScreenTabs.extractTab(gfx, leftPos, topPos, TAB_ENCHANT, STRIDE, !spellwriting, mouseX, mouseY);
        ScreenTabs.extractTab(gfx, leftPos, topPos, TAB_SPELLWRITING, STRIDE, spellwriting, mouseX, mouseY);
        icon(gfx, leftPos, topPos, TAB_ENCHANT, ICON_ENCHANT);
        icon(gfx, leftPos, topPos, TAB_SPELLWRITING, ICON_SPELLWRITING);

        int hovered = hit(mouseX, mouseY, leftPos, topPos);
        if (hovered != ACTION_NONE) {
            gfx.setTooltipForNextFrame(font, Component.translatable(hovered == ACTION_SPELLWRITING
                ? "container.lamplight.spellwriting.tab" : "container.enchant"), mouseX, mouseY);
        }
    }

    private static void icon(final GuiGraphicsExtractor gfx, final int leftPos, final int topPos, final int index,
                             final ItemStack stack) {
        gfx.fakeItem(stack, ScreenTabs.x(leftPos, index, STRIDE) + 6, ScreenTabs.y(topPos) + 9);
    }
}
