package com.aura.lamplight.client.mixin.almanac;

import com.aura.lamplight.almanac.client.tint.SeasonalTint;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
public abstract class ClientLevelFoliageMixin {

	@WrapOperation(
			method = "calculateBlockTint",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/level/ColorResolver;getColor(Lnet/minecraft/world/level/biome/Biome;DD)I"))
	private int almanac$mottledAutumnFoliage(final ColorResolver resolver, final Biome biome, final double x,
			final double z, final Operation<Integer> original) {
		final int color = original.call(resolver, biome, x, z);
		return resolver == BiomeColors.FOLIAGE_COLOR_RESOLVER ? SeasonalTint.mottleFoliage(biome, color, x, z) : color;
	}
}
