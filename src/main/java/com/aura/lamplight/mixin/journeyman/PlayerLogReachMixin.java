package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.gather.LogReach;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Makes the server accept the longer reach that the client raycast offers on logs. */
@Mixin(Player.class)
public abstract class PlayerLogReachMixin {
	@ModifyReturnValue(method = "isWithinBlockInteractionRange", at = @At("RETURN"))
	private boolean lamplight$logReach(final boolean within, final BlockPos pos, final double buffer) {
		Player self = (Player) (Object) this;
		if (within) {
			return true;
		}
		double bonus = LogReach.bonus(self);
		if (bonus <= 0.0 || !self.level().getBlockState(pos).is(BlockTags.LOGS)) {
			return false;
		}
		double range = self.blockInteractionRange() + bonus + buffer;
		return new AABB(pos).distanceToSqr(self.getEyePosition()) < range * range;
	}
}
