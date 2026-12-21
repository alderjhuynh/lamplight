package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record CameraShot(Vector3fc position, Vector3fc target, float fov) {
   public static final Codec<CameraShot> CODEC = StrictCodecs.<CameraShot>record(
      instance -> instance.group(
            StrictCodecs.VEC3.fieldOf("position").forGetter(shot -> new Vector3f(shot.position)),
            StrictCodecs.VEC3.fieldOf("target").forGetter(shot -> new Vector3f(shot.target)),
            StrictCodecs.optional(Codec.floatRange(0.0F, 170.0F), "fov", 0.0F).forGetter(CameraShot::fov)
         )
         .apply(instance, CameraShot::new)
   );

   @SuppressWarnings("unused")
   public CameraShot {
      Vector3fc var4 = new Vector3f(position);
      Vector3fc var5 = new Vector3f(target);
   }
}
