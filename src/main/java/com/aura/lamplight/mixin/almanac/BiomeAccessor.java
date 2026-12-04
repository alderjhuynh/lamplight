package com.aura.lamplight.mixin.almanac;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Biome.class)
public interface BiomeAccessor {
	@Invoker("getHeightAdjustedTemperature")
	float lamplight$heightAdjustedTemperature(BlockPos pos, int seaLevel);
}
