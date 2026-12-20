package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.Salvage;
import com.aura.lamplight.journeyman.gear.SalvageSlot;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneSalvageMixin {
	@Shadow
	@Final
	private Container repairSlots;

	@Unique
	private Player lamplight$owner;

	@Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("RETURN"))
	private void lamplight$captureOwner(final int id, final Inventory inventory, final ContainerLevelAccess access, final CallbackInfo ci) {
		this.lamplight$owner = inventory.player;
		NonNullList<Slot> slots = ((AbstractContainerMenu) (Object) this).slots;
		slots.set(GrindstoneMenu.INPUT_SLOT, new SalvageSlot(this.repairSlots, 0, 49, 19, this.lamplight$owner));
		slots.set(GrindstoneMenu.ADDITIONAL_SLOT, new SalvageSlot(this.repairSlots, 1, 49, 40, this.lamplight$owner));
	}

	@Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
	private void lamplight$salvage(final ItemStack input, final ItemStack addition, final CallbackInfoReturnable<ItemStack> cir) {
		if (this.lamplight$owner == null || !JourneymanConfig.get().enabled) {
			return;
		}
		ItemStack salvaged = Salvage.result(this.lamplight$owner, input, addition);
		if (!salvaged.isEmpty()) {
			cir.setReturnValue(salvaged);
		}
	}
}
