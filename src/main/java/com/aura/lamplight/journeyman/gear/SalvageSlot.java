package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jspecify.annotations.Nullable;

public final class SalvageSlot extends Slot {
	private final @Nullable Player owner;

	public SalvageSlot(final Container container, final int index, final int x, final int y, final @Nullable Player owner) {
		super(container, index, x, y);
		this.owner = owner;
	}

	@Override
	public boolean mayPlace(final ItemStack stack) {
		if (stack.isDamageableItem() || EnchantmentHelper.hasAnyEnchantments(stack)) {
			return true;
		}
		return this.owner != null && JourneymanConfig.get().enabled && Salvage.isSalvageable(this.owner, stack);
	}
}
