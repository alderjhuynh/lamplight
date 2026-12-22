package com.aura.lamplight.client.mixin.picturesque.tpcam.fabric;

import com.aura.lamplight.picturesque.tpcam.mixinduck.CameraDuck;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Camera.class)
abstract class CameraMixin implements CameraDuck {
   @ModifyArg(
      method = "setRotation(FF)V",
      at = @At(value = "INVOKE", target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;", remap = false),
      index = 2,
      require = 0
   )
   private float rotationYXZ(float zRot) {
      return this.tpcam$getZRot() * (float) (-Math.PI / 180.0) + zRot;
   }
}
