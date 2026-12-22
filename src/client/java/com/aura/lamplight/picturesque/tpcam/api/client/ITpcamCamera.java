package com.aura.lamplight.picturesque.tpcam.api.client;

import com.aura.lamplight.picturesque.tpcam.api.math.Vec2f;
import net.minecraft.world.phys.Vec3;

public interface ITpcamCamera {
   double getCameraDistance();

   Vec3 getOffset();

   Vec3 getRenderOffset();

   Vec3 getTargetOffset();

   float getXRot();

   void setXRot(float var1);

   float getYRot();

   void setYRot(float var1);

   Vec2f getRenderRotation();
}
