package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.motion.BlockLooks;
import com.aura.lamplight.ambrosia.stations.impl.client.render.ClearBlocks;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class BlockEntityRenderDispatcherMixin {
   @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
   private void stations$clearBlockEntity(
      BlockEntity blockEntity,
      float partialTicks,
      CrumblingOverlay breakProgress,
      boolean isGloballyRendered,
      CallbackInfoReturnable<BlockEntityRenderState> callback
   ) {
      if (ClearBlocks.hides(blockEntity.getBlockPos()) || stations$awaitsDisc(blockEntity)) {
         callback.setReturnValue(null);
      }
   }

   @Unique
   private static boolean stations$awaitsDisc(BlockEntity blockEntity) {
      return BlockLooks.any()
         && blockEntity instanceof JukeboxBlockEntity
         && BlockLooks.look(blockEntity.getBlockPos().asLong(), blockEntity.getBlockState()) != blockEntity.getBlockState();
   }
}
