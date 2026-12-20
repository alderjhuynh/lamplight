package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.Salvage;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneSalvageMixin implements SalvageOwner {
	@Unique
	private Player lamplight$owner;

	@Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("HEAD"))
	private void lamplight$captureOwner(final int id, final Inventory inventory, final ContainerLevelAccess access, final CallbackInfo ci) {
		this.lamplight$owner = inventory.player;
	}

	@Override
	@Unique
	public @Nullable Player lamplight$player() {
		return this.lamplight$owner;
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
