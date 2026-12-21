package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;

public record CameraOrbit(Optional<String> node, float[] yaw, float[] pitch, float[] zoom, float speed, float step, float glide, Optional<OrbitKeys> keys) {
   public static final CameraOrbit DEFAULT = new CameraOrbit(
      Optional.empty(), new float[]{-180.0F, 180.0F}, new float[]{-75.0F, 80.0F}, new float[]{0.55F, 1.8F}, 240.0F, 0.15F, 16.0F, Optional.empty()
   );
   public static final Codec<CameraOrbit> CODEC = StrictCodecs.<CameraOrbit>record(
         instance -> instance.group(
               StrictCodecs.optional(Codec.STRING, "node").forGetter(CameraOrbit::node),
               StrictCodecs.optional(StrictCodecs.RANGE, "yaw", DEFAULT.yaw).forGetter(CameraOrbit::yaw),
               StrictCodecs.optional(StrictCodecs.RANGE, "pitch", DEFAULT.pitch).forGetter(CameraOrbit::pitch),
               StrictCodecs.optional(StrictCodecs.RANGE, "zoom", DEFAULT.zoom).forGetter(CameraOrbit::zoom),
               StrictCodecs.optional(Codec.floatRange(1.0F, 2000.0F), "speed", DEFAULT.speed).forGetter(CameraOrbit::speed),
               StrictCodecs.optional(Codec.floatRange(0.0F, 0.9F), "step", DEFAULT.step).forGetter(CameraOrbit::step),
               StrictCodecs.optional(Codec.floatRange(1.0F, 100.0F), "glide", DEFAULT.glide).forGetter(CameraOrbit::glide),
               StrictCodecs.optional(OrbitKeys.CODEC, "keys").forGetter(CameraOrbit::keys)
            )
            .apply(instance, CameraOrbit::new)
      )
      .comapFlatMap(CameraOrbit::check, orbit -> orbit);

   public CameraOrbit {
      yaw = (float[])yaw.clone();
      pitch = (float[])pitch.clone();
      zoom = (float[])zoom.clone();
   }

   public CameraOrbit(Optional<String> node, float[] yaw, float[] pitch, float[] zoom, float speed, float step, float glide) {
      this(node, yaw, pitch, zoom, speed, step, glide, Optional.empty());
   }

   public Optional<OrbitKeys> cameraKeys() {
      return this.node.isPresent() ? Optional.empty() : this.keys;
   }

   public boolean endless() {
      return this.yaw[1] - this.yaw[0] >= 360.0F;
   }

   private static DataResult<CameraOrbit> check(CameraOrbit orbit) {
      if (orbit.yaw[0] > orbit.yaw[1] || orbit.pitch[0] > orbit.pitch[1] || orbit.zoom[0] > orbit.zoom[1]) {
         return DataResult.error(() -> "orbit: each range is [min, max]");
      } else if (orbit.pitch[0] < -89.0F || orbit.pitch[1] > 89.0F) {
         return DataResult.error(() -> "orbit: pitch stays within [-89, 89]");
      } else {
         return orbit.zoom[0] <= 0.05F ? DataResult.error(() -> "orbit: zoom starts above 0.05") : DataResult.success(orbit);
      }
   }
}
