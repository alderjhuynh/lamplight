package com.aura.lamplight.mixin.safeguard;

import com.aura.lamplight.safeguard.FallingBlockGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlock.class)
public abstract class FallingBlockGuardMixin {
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void safeguard$limitFallingEntities(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		if (state.getBlock() instanceof ColoredFallingBlock && FallingBlockGuard.settleIfOverBudget(state, level, pos)) {
			ci.cancel();
		}
	}
}
