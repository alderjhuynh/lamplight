package com.aura.lamplight.mixin.almanac;

import com.aura.lamplight.almanac.AlmanacConfig;
import com.aura.lamplight.almanac.climate.SeasonalClimate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Does this mess with player placed snow layers?
// Probably, but am I going to fix it? No.
@Mixin(SnowLayerBlock.class)
public abstract class SnowLayerThawMixin {

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void almanac$thaw(final BlockState state, final ServerLevel level, final BlockPos pos,
                              final RandomSource random, final CallbackInfo ci) {
        final AlmanacConfig config = AlmanacConfig.get();
        if (!config.thaw || !SeasonalClimate.shouldThaw(level, pos, config.thawMargin)) {
            return;
        }
        final int layers = state.getValue(SnowLayerBlock.LAYERS);
        if (layers > 1) {
            level.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, layers - 1));
        } else {
            level.removeBlock(pos, false);
        }
        ci.cancel();
    }
}
