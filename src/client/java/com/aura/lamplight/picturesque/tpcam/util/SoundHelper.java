package com.aura.lamplight.picturesque.tpcam.util;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class SoundHelper {
   public static Vec3 calcCameraCentricSoundPosition(Entity entity) {
      ITpcam instance = ITpcam.getInstance();
      Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
      Vec3 leftVector = new Vec3(camera.leftVector());
      Vec3 effectiveOffset = instance.getCamera().getOffset().normalize().scale(instance.getCamera().getCameraDistance());
      return entity.position().add(leftVector.scale(effectiveOffset.x()));
   }
}
