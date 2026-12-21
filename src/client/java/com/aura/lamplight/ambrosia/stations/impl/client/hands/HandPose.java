package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

public record HandPose(InteractionHand hand, Vec3 position, Quaternionfc rotation, Vec3 velocity) {
   public Vector3f direction() {
      return new Quaternionf(this.rotation).transform(new Vector3f(0.0F, 0.0F, -1.0F));
   }
}
