package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record GrabPlane(Vector3fc point, Vector3fc normal, Optional<Box> bounds) {
   public static final Codec<GrabPlane> CODEC = StrictCodecs.<GrabPlane>record(
      instance -> instance.group(
            StrictCodecs.VEC3.fieldOf("point").forGetter(plane -> new Vector3f(plane.point)),
            StrictCodecs.optional(StrictCodecs.VEC3, "normal", new Vector3f(0.0F, 0.0F, -1.0F)).forGetter(plane -> new Vector3f(plane.normal)),
            StrictCodecs.optional(Box.CODEC, "bounds").forGetter(GrabPlane::bounds)
         )
         .apply(instance, GrabPlane::new)
   );

   @SuppressWarnings("unused")
   public GrabPlane {
      Vector3fc var4 = new Vector3f(point);
      Vector3fc var5 = new Vector3f(normal).normalize();
      if (!Float.isFinite(var5.x())) {
         throw new IllegalArgumentException("A grab plane's normal must not be zero");
      }
   }

   public Vector3f intersect(Vector3fc origin, Vector3fc direction) {
      float facing = direction.dot(this.normal);
      if (Math.abs(facing) < 1.0E-5F) {
         return null;
      }

      float t = new Vector3f(this.point).sub(origin).dot(this.normal) / facing;
      if (t < 0.0F) {
         return null;
      }

      Vector3f hit = new Vector3f(direction).mul(t).add(origin);
      this.bounds.ifPresent(box -> {
         hit.x = Math.max(Math.min(box.from().x(), box.to().x()), Math.min(Math.max(box.from().x(), box.to().x()), hit.x));
         hit.y = Math.max(Math.min(box.from().y(), box.to().y()), Math.min(Math.max(box.from().y(), box.to().y()), hit.y));
         hit.z = Math.max(Math.min(box.from().z(), box.to().z()), Math.min(Math.max(box.from().z(), box.to().z()), hit.z));
      });
      return hit;
   }
}
