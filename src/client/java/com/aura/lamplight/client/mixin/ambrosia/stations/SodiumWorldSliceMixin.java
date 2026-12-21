package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.HiddenBlocks;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.BlockLooks;
import com.aura.lamplight.ambrosia.stations.impl.client.render.ClearBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
abstract class SodiumWorldSliceMixin {
   @Inject(method = "getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("HEAD"), cancellable = true, require = 0)
   private void stations$clearBlock(int x, int y, int z, CallbackInfoReturnable<BlockState> cir) {
      if (!ClearBlocks.hides(x, y, z) && !HiddenBlocks.isHidden(x, y, z)) {
         HiddenBlocks.built(x, y, z);
      } else if (ClearBlocks.meshing()) {
         cir.setReturnValue(Blocks.AIR.defaultBlockState());
      }
   }

   @Inject(method = "getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("RETURN"), cancellable = true, require = 0)
   private void stations$heldLook(int x, int y, int z, CallbackInfoReturnable<BlockState> cir) {
      if (BlockLooks.any() && ClearBlocks.meshing()) {
         BlockState state = (BlockState)cir.getReturnValue();
         BlockState look = BlockLooks.look(BlockPos.asLong(x, y, z), state);
         if (look != state) {
            cir.setReturnValue(look);
         }
      }
   }
}
