package com.aura.lamplight.client.mixin.almanac;

import com.aura.lamplight.almanac.climate.SeasonalClimate;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
public abstract class ClientLevelPrecipitationMixin {

	@WrapOperation(
			method = "getPrecipitationAt",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
	private Biome.Precipitation almanac$seasonalPrecipitation(final Biome biome, final BlockPos pos, final int seaLevel,
			final Operation<Biome.Precipitation> original) {
		return SeasonalClimate.precipitationAt((ClientLevel) (Object) this, biome, pos);
	}
}