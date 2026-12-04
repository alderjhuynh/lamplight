package com.aura.lamplight.client.mixin.almanac;

import com.aura.lamplight.almanac.client.tint.SeasonalTint;
import net.minecraft.world.level.FoliageColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FoliageColor.class)
public abstract class FoliageColorMixin {

	@Inject(method = "get", at = @At("HEAD"), cancellable = true)
	private static void almanac$seasonalFoliage(final double temperature, final double rainfall,
			final CallbackInfoReturnable<Integer> cir) {
		final int color = SeasonalTint.foliage(temperature, rainfall);
		if (color != SeasonalTint.NONE) {
			cir.setReturnValue(color);
		}
	}
}
