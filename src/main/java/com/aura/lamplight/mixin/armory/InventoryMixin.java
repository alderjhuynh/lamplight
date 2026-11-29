package com.aura.lamplight.mixin.armory;

import com.aura.lamplight.armory.BackSlotAttachments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(Inventory.class)
public abstract class InventoryMixin {
	@Shadow
	@Final
	public Player player;

	@Inject(method = "getSelectedItem", at = @At("HEAD"), cancellable = true)
	private void armory$virtualHand(CallbackInfoReturnable<ItemStack> cir) {
		if (!BackSlotAttachments.isHolding(this.player)) {
			return;
		}
		cir.setReturnValue(BackSlotAttachments.getBackStack(this.player));
	}

	@Inject(method = "setSelectedItem", at = @At("HEAD"), cancellable = true)
	private void armory$redirectVirtualHandWrite(ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
		if (!BackSlotAttachments.isHolding(this.player)) {
			return;
		}
		ItemStack previous = BackSlotAttachments.getBackStack(this.player);
		if (stack.isEmpty()) {
			BackSlotAttachments.setBackStack(this.player, ItemStack.EMPTY);
			BackSlotAttachments.setHolding(this.player, false);
		} else {
			BackSlotAttachments.setBackStack(this.player, stack);
		}
		cir.setReturnValue(previous);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void armory$tickHeldBackWeapon(CallbackInfo ci) {
		ItemStack back = BackSlotAttachments.getBackStack(this.player);
		if (back.isEmpty()) {
			if (back != ItemStack.EMPTY) {
				BackSlotAttachments.setBackStack(this.player, ItemStack.EMPTY);
			}
			if (BackSlotAttachments.isHolding(this.player)) {
				BackSlotAttachments.setHolding(this.player, false);
			}
			return;
		}
		if (!BackSlotAttachments.isHolding(this.player)) {
			return;
		}
		back.inventoryTick(this.player.level(), this.player, EquipmentSlot.MAINHAND);
	}

	@Inject(method = "pickSlot", at = @At("HEAD"))
	private void armory$disarmOnHotbarSwap(int slot, CallbackInfo ci) {
		BackSlotAttachments.setHolding(this.player, false);
	}

	@Inject(method = "addAndPickItem", at = @At("HEAD"))
	private void armory$disarmOnPickBlock(ItemStack stack, CallbackInfo ci) {
		BackSlotAttachments.setHolding(this.player, false);
	}
}
