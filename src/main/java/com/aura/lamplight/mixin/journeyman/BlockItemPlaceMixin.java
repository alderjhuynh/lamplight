package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.xp.PlacedBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class BlockItemPlaceMixin {
	@Inject(method = "place", at = @At("RETURN"))
	private void lamplight$trackPlaced(final BlockPlaceContext context, final CallbackInfoReturnable<InteractionResult> cir) {
		if (context.getPlayer() != null && context.getLevel() instanceof ServerLevel level && cir.getReturnValue().consumesAction()) {
			PlacedBlocks.markPlaced(level, context.getClickedPos());
		}
	}
}
