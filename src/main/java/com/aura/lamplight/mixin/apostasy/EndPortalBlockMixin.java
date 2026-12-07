package com.aura.lamplight.mixin.apostasy;

import com.aura.lamplight.apostasy.NullDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndPortalBlock.class)
public class EndPortalBlockMixin {
	@Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
	private void apostasy$redirectToNull(
		ServerLevel currentLevel, Entity entity, BlockPos portalEntryPos, CallbackInfoReturnable<@Nullable TeleportTransition> cir
	) {
		if (currentLevel.dimension() == Level.END) {
			return;
		}
		if (NullDimension.is(currentLevel)) {
			cir.setReturnValue(null);
			return;
		}
		TeleportTransition destination = NullDimension.portalDestination(currentLevel, entity);
		if (destination != null) {
			cir.setReturnValue(destination);
		}
	}
}
