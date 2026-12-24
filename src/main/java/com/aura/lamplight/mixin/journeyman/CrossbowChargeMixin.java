package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.Handling;
import com.aura.lamplight.journeyman.stats.StatSheet;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CrossbowItem.class)
public abstract class CrossbowChargeMixin {
	@ModifyReturnValue(method = "getChargeDuration", at = @At("RETURN"))
	private static int lamplight$fasterReload(final int ticks, final ItemStack crossbow, final LivingEntity user) {
		if (user instanceof Player player && JourneymanConfig.get().enabled) {
			return Math.max(1, (int) Math.round(ticks * Handling.factor(crossbow, Handling.Type.DRAW_TIME) / StatSheet.drawSpeedMultiplier(player)));
		}
		return ticks;
	}
}
