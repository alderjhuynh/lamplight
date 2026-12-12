package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.stats.PotionDrinkContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PotionContents.class)
public abstract class PotionContentsDrinkMixin {
	@Inject(method = "applyToLivingEntity", at = @At("HEAD"))
	private void lamplight$beginDrink(final LivingEntity entity, final float durationScale, final CallbackInfo ci) {
		PotionDrinkContext.begin(entity);
	}

	@Inject(method = "applyToLivingEntity", at = @At("RETURN"))
	private void lamplight$endDrink(final LivingEntity entity, final float durationScale, final CallbackInfo ci) {
		PotionDrinkContext.end();
	}
}
