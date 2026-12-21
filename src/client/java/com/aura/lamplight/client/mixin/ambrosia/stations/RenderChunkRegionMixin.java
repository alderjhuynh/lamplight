package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.HiddenBlocks;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.BlockLooks;
import com.aura.lamplight.ambrosia.stations.impl.client.render.ClearBlocks;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderSectionRegion.class)
abstract class RenderChunkRegionMixin {
   @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
   private void stations$clearBlock(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
      if (!ClearBlocks.hides(pos) && !HiddenBlocks.isHidden(pos)) {
         HiddenBlocks.built(pos);
      } else if (ClearBlocks.meshing()) {
         cir.setReturnValue(Blocks.AIR.defaultBlockState());
      }
   }

   @Inject(method = "getBlockState", at = @At("RETURN"), cancellable = true)
   private void stations$heldLook(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
      if (BlockLooks.any() && ClearBlocks.meshing()) {
         BlockState state = (BlockState)cir.getReturnValue();
         BlockState look = BlockLooks.look(pos.asLong(), state);
         if (look != state) {
            cir.setReturnValue(look);
         }
      }
   }
}
