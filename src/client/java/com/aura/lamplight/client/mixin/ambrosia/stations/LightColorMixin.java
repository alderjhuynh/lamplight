package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.render.OpenLight;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.LightCoordsUtil.BrightnessGetter;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LightCoordsUtil.class)
abstract class LightColorMixin {
   @Inject(
      method = "getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
      at = @At("HEAD"),
      cancellable = true
   )
   private static void stations$lightOpenPlace(
      BrightnessGetter brightness, BlockAndLightGetter level, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> cir
   ) {
      if (OpenLight.isOpen(pos) && !state.emissiveRendering()) {
         int sky = OpenLight.brightness(level, LightLayer.SKY, pos);
         int block = Math.max(OpenLight.brightness(level, LightLayer.BLOCK, pos), state.getLightEmission());
         cir.setReturnValue(LightCoordsUtil.pack(block, sky));
      }
   }
}
