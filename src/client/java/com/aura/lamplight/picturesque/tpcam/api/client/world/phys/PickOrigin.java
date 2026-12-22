package com.aura.lamplight.picturesque.tpcam.api.client.world.phys;

import net.minecraft.world.phys.Vec3;

public enum PickOrigin {
   PLAYER((cameraPosition, eyePosition, rayTraceStartOffset) -> eyePosition.add(rayTraceStartOffset)),
   CAMERA((cameraPosition, eyePosition, rayTraceStartOffset) -> cameraPosition);

   private final PickOrigin.IPickOriginFunction pickOriginFunction;

   PickOrigin(PickOrigin.IPickOriginFunction pickOriginFunction) {
      this.pickOriginFunction = pickOriginFunction;
   }

   public Vec3 calc(Vec3 cameraPosition, Vec3 eyePosition, Vec3 rayTraceStartOffset) {
      return this.pickOriginFunction.apply(cameraPosition, eyePosition, rayTraceStartOffset);
   }

   private interface IPickOriginFunction {
      Vec3 apply(Vec3 var1, Vec3 var2, Vec3 var3);
   }
}
