package com.aura.lamplight.folio.spellwriting;

import com.aura.lamplight.folio.Folio;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class SpellwritingCurrencySlot extends Slot {
    public static final Identifier LAPIS_ICON = Identifier.withDefaultNamespace("container/slot/lapis_lazuli");
    public static final Identifier SPELLWRITING_ICON = Folio.id("container/slot/spellwriting_slot");

    private final SpellwritingMenu menu;

    public SpellwritingCurrencySlot(final SpellwritingMenu menu, final Container container, final int slot, final int x, final int y) {
        super(container, slot, x, y);
        this.menu = menu;
    }

    @Override
    public boolean mayPlace(final ItemStack stack) {
        return this.menu.lamplight$isSpellwriting()
            ? SpellwritingRoller.isAmethystShard(stack)
            : stack.is(Items.LAPIS_LAZULI);
    }

    @Override
    public Identifier getNoItemIcon() {
        return this.menu.lamplight$isSpellwriting() ? SPELLWRITING_ICON : LAPIS_ICON;
    }
}
