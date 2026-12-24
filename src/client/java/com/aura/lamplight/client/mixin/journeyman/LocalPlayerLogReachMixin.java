package com.aura.lamplight.client.mixin.journeyman;

import com.aura.lamplight.journeyman.gather.LogReach;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** When nothing is in normal reach, look a little further and take the hit only if it is a log. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerLogReachMixin {
	@ModifyReturnValue(method = "raycastHitResult", at = @At("RETURN"))
	private HitResult lamplight$logReach(final HitResult original, final float partialTicks, final Entity cameraEntity) {
		LocalPlayer self = (LocalPlayer) (Object) this;
		if (original.getType() != HitResult.Type.MISS || cameraEntity != self) {
			return original;
		}
		double bonus = LogReach.bonus(self);
		if (bonus <= 0.0) {
			return original;
		}
		HitResult further = cameraEntity.pick(self.blockInteractionRange() + bonus, partialTicks, false);
		if (further instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK
			&& self.level().getBlockState(block.getBlockPos()).is(BlockTags.LOGS)) {
			return block;
		}
		return original;
	}
}
