package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import com.aura.lamplight.journeyman.workstation.WorkstationUsers;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceFuelMixin {
	@WrapOperation(method = "serverTick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;getBurnDuration(Lnet/minecraft/world/level/block/entity/FuelValues;Lnet/minecraft/world/item/ItemStack;)I"))
	private static int lamplight$fuelEfficiency(final AbstractFurnaceBlockEntity entity, final FuelValues values, final ItemStack fuel,
		final Operation<Integer> original, final ServerLevel level, final BlockPos pos, final BlockState state,
		final AbstractFurnaceBlockEntity same) {
		int base = original.call(entity, values, fuel);
		if (!JourneymanConfig.get().enabled || base <= 0) {
			return base;
		}
		ServerPlayer user = WorkstationUsers.user(entity, level.getServer());
		if (user == null) {
			return base;
		}
		return (int) Math.round(base * (1.0 + Skills.stat(user, Stat.FUEL_EFFICIENCY_PCT)));
	}
}
