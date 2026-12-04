package com.aura.lamplight.mixin.almanac;

import com.aura.lamplight.almanac.climate.SeasonalClimate;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
public abstract class ServerLevelPrecipitationMixin {

    @WrapOperation(
            method = "tickPrecipitation",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/Biome;shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean almanac$seasonalFreeze(final Biome biome, final LevelReader level, final BlockPos pos,
                                           final Operation<Boolean> original) {
        return SeasonalClimate.shouldFreeze((ServerLevel) (Object) this, biome, pos);
    }

    @WrapOperation(
            method = "tickPrecipitation",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/Biome;shouldSnow(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean almanac$seasonalSnow(final Biome biome, final LevelReader level, final BlockPos pos,
                                         final Operation<Boolean> original) {
        return SeasonalClimate.shouldSnow((ServerLevel) (Object) this, biome, pos);
    }

    @WrapOperation(
            method = "tickPrecipitation",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
    private Biome.Precipitation almanac$seasonalPrecipitation(final Biome biome, final BlockPos pos, final int seaLevel,
                                                              final Operation<Biome.Precipitation> original) {
        return SeasonalClimate.precipitationAt((ServerLevel) (Object) this, biome, pos);
    }
}
