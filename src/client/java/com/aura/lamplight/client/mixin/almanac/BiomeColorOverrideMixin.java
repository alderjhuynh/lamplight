package com.aura.lamplight.client.mixin.almanac;

import com.aura.lamplight.almanac.client.tint.SeasonalTint;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(Biome.class)
public abstract class BiomeColorOverrideMixin {

	@WrapOperation(
			method = "getBaseGrassColor",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/level/biome/BiomeSpecialEffects;grassColorOverride()Ljava/util/Optional;"))
	private Optional<Integer> almanac$seasonalGrassOverride(final BiomeSpecialEffects effects,
			final Operation<Optional<Integer>> original) {
		return original.call(effects).map(SeasonalTint::overrideGrass);
	}

	@WrapOperation(
			method = "getFoliageColor",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/level/biome/BiomeSpecialEffects;foliageColorOverride()Ljava/util/Optional;"))
	private Optional<Integer> almanac$seasonalFoliageOverride(final BiomeSpecialEffects effects,
			final Operation<Optional<Integer>> original) {
		return original.call(effects).map(SeasonalTint::overrideFoliage);
	}
}
