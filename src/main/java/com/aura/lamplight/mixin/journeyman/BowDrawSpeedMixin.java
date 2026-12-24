package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.Handling;
import com.aura.lamplight.journeyman.stats.StatSheet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BowItem.class)
public abstract class BowDrawSpeedMixin {
	@Unique
	private static final ThreadLocal<LivingEntity> LAMPLIGHT$SHOOTER = new ThreadLocal<>();

	@Inject(method = "releaseUsing", at = @At("HEAD"))
	private void lamplight$captureShooter(final ItemStack stack, final Level level, final LivingEntity entity, final int timeLeft,
		final CallbackInfoReturnable<Boolean> cir) {
		LAMPLIGHT$SHOOTER.set(entity);
	}

	@ModifyArg(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BowItem;getPowerForTime(I)F"))
	private int lamplight$fasterDraw(final int ticksUsed) {
		LivingEntity shooter = LAMPLIGHT$SHOOTER.get();
		if (shooter instanceof Player player && JourneymanConfig.get().enabled) {
			ItemStack bow = player.getUseItem();
			return Math.round((float) (ticksUsed * StatSheet.drawSpeedMultiplier(player) / Handling.factor(bow, Handling.Type.DRAW_TIME)));
		}
		return ticksUsed;
	}

	@Inject(method = "releaseUsing", at = @At("RETURN"))
	private void lamplight$releaseShooter(final ItemStack stack, final Level level, final LivingEntity entity, final int timeLeft,
		final CallbackInfoReturnable<Boolean> cir) {
		LAMPLIGHT$SHOOTER.remove();
	}
}
