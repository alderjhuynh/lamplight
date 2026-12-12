package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.QualityMastery;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.inventory.CraftingContainer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CraftingMenu.class)
public abstract class CraftingMenuQualityMixin {

	@ModifyVariable(method = "slotChangedCraftingGrid",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/ResultContainer;setItem(ILnet/minecraft/world/item/ItemStack;)V"),
		ordinal = 0)
	private static ItemStack lamplight$stampQuality(final ItemStack result, final AbstractContainerMenu menu, final ServerLevel level,
		final Player player, final CraftingContainer container, final ResultContainer resultSlots, final @Nullable RecipeHolder<CraftingRecipe> hint) {
		if (player instanceof ServerPlayer serverPlayer && JourneymanConfig.get().enabled) {
			return QualityMastery.stamp(serverPlayer, result);
		}
		return result;
	}
}
