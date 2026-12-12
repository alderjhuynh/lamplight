package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.workstation.WorkstationUsers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BaseContainerBlockEntity.class)
public abstract class BaseContainerUserMixin {
	@Inject(method = "createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;",
		at = @At("HEAD"))
	private void lamplight$rememberUser(final int containerId, final Inventory inventory, final Player player,
		final CallbackInfoReturnable<AbstractContainerMenu> cir) {
		Object self = this;
		if (player instanceof ServerPlayer sp && (self instanceof BrewingStandBlockEntity || self instanceof AbstractFurnaceBlockEntity)) {
			WorkstationUsers.record((BaseContainerBlockEntity) self, sp);
		}
	}
}
