package com.aura.lamplight.mixin.almanac;

import com.aura.lamplight.almanac.AlmanacConfig;
import com.aura.lamplight.almanac.climate.SeasonalClimate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IceBlock.class)
public abstract class IceThawMixin {

    @Shadow
    protected abstract void melt(BlockState state, Level level, BlockPos pos);

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void almanac$thaw(final BlockState state, final ServerLevel level, final BlockPos pos,
                              final RandomSource random, final CallbackInfo ci) {
        final AlmanacConfig config = AlmanacConfig.get();
        if (!config.thaw || !state.is(Blocks.ICE) || !SeasonalClimate.shouldThaw(level, pos, config.thawMargin)) {
            return;
        }
        melt(state, level, pos);
        ci.cancel();
    }
}
