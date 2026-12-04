package com.aura.lamplight.mixin.almanac;

import com.aura.lamplight.almanac.crop.CropSeasons;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class SeasonalGrowthMixin {

	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void almanac$seasonalGrowth(final ServerLevel level, final BlockPos pos, final RandomSource random,
			final CallbackInfo ci) {
		final BlockBehaviour.BlockStateBase self = (BlockBehaviour.BlockStateBase) (Object) this;
		if (!CropSeasons.allowsTick(self.getBlock(), level, pos, random)) {
			ci.cancel();
		}
	}
}
