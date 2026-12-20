package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.Salvage;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = {
	"net.minecraft.world.inventory.GrindstoneMenu$2",
	"net.minecraft.world.inventory.GrindstoneMenu$3"
})
public abstract class GrindstoneInputSlotMixin {
	@Unique
	private Player lamplight$owner;

	@Inject(
		method = "<init>(Lnet/minecraft/world/inventory/GrindstoneMenu;Lnet/minecraft/world/Container;III)V",
		at = @At("RETURN")
	)
	private void lamplight$captureOwner(final GrindstoneMenu menu, final Container container, final int index, final int x, final int y, final CallbackInfo ci) {
		if (menu instanceof SalvageOwner owner) {
			this.lamplight$owner = owner.lamplight$player();
		}
	}

	@Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
	private void lamplight$allowSalvage(final ItemStack stack, final CallbackInfoReturnable<Boolean> cir) {
		if (this.lamplight$owner == null || !JourneymanConfig.get().enabled) {
			return;
		}
		if (Salvage.isSalvageable(this.lamplight$owner, stack)) {
			cir.setReturnValue(true);
		}
	}
}
