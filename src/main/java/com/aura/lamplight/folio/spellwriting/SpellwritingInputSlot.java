package com.aura.lamplight.folio.spellwriting;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class SpellwritingInputSlot extends Slot {
    private final SpellwritingMenu menu;

    public SpellwritingInputSlot(final SpellwritingMenu menu, final Container container, final int slot, final int x, final int y) {
        super(container, slot, x, y);
        this.menu = menu;
    }

    @Override
    public boolean mayPlace(final ItemStack stack) {
        return !this.menu.lamplight$isSpellwriting() || SpellwritingRoller.isBlankScroll(stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
