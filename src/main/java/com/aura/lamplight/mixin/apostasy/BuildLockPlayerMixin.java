package com.aura.lamplight.mixin.apostasy;

import com.aura.lamplight.apostasy.GodAudience;
import com.aura.lamplight.apostasy.NullDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class BuildLockPlayerMixin {
	@Inject(method = "blockActionRestricted", at = @At("HEAD"), cancellable = true)
	private void apostasy$lockBreaking(Level level, BlockPos pos, GameType gameType, CallbackInfoReturnable<Boolean> cir) {
		if (NullDimension.isBuildLocked(level) || GodAudience.isIn((Player) (Object) this)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "mayUseItemAt", at = @At("HEAD"), cancellable = true)
	private void apostasy$lockItemPlacement(BlockPos pos, Direction direction, ItemStack itemStack, CallbackInfoReturnable<Boolean> cir) {
		if (NullDimension.isBuildLocked(((Player) (Object) this).level()) || GodAudience.isIn((Player) (Object) this)) {
			cir.setReturnValue(false);
		}
	}
}
