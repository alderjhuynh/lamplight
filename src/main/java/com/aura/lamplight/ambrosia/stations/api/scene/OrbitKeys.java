package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;

public record OrbitKeys(float turn, float[] rise, float climb, float[] tilt, float ease, boolean dragRises, float[] distance) {
   public static final OrbitKeys DEFAULT = new OrbitKeys(90.0F, new float[]{0.0F, 0.0F}, 16.0F, new float[]{0.0F, 0.0F}, 0.3F, false, new float[]{1.0F, 1.0F});
   public static final Codec<OrbitKeys> CODEC = StrictCodecs.<OrbitKeys>record(
         instance -> instance.group(
               StrictCodecs.optional(Codec.floatRange(0.0F, 720.0F), "turn", DEFAULT.turn).forGetter(OrbitKeys::turn),
               StrictCodecs.optional(StrictCodecs.RANGE, "rise", DEFAULT.rise).forGetter(OrbitKeys::rise),
               StrictCodecs.optional(Codec.floatRange(0.0F, 512.0F), "climb", DEFAULT.climb).forGetter(OrbitKeys::climb),
               StrictCodecs.optional(StrictCodecs.RANGE, "tilt", DEFAULT.tilt).forGetter(OrbitKeys::tilt),
               StrictCodecs.optional(Codec.floatRange(0.0F, 5.0F), "ease", DEFAULT.ease).forGetter(OrbitKeys::ease),
               StrictCodecs.optional(Codec.BOOL, "drag_rises", DEFAULT.dragRises).forGetter(OrbitKeys::dragRises),
               StrictCodecs.optional(StrictCodecs.RANGE, "distance", DEFAULT.distance).forGetter(OrbitKeys::distance)
            )
            .apply(instance, OrbitKeys::new)
      )
      .comapFlatMap(OrbitKeys::check, keys -> keys);

   public OrbitKeys {
      rise = (float[])rise.clone();
      tilt = (float[])tilt.clone();
      distance = (float[])distance.clone();
   }

   public boolean rises() {
      return this.rise[1] > this.rise[0];
   }

   public float tiltAt(float height) {
      if (!this.rises()) {
         return this.tilt[0];
      }

      float share = Math.max(0.0F, Math.min(1.0F, (height - this.rise[0]) / (this.rise[1] - this.rise[0])));
      return this.tilt[0] + (this.tilt[1] - this.tilt[0]) * share;
   }

   public float distanceAt(float height) {
      if (!this.rises()) {
         return this.distance[0];
      }

      float share = Math.max(0.0F, Math.min(1.0F, (height - this.rise[0]) / (this.rise[1] - this.rise[0])));
      return this.distance[0] + (this.distance[1] - this.distance[0]) * share;
   }

   private static DataResult<OrbitKeys> check(OrbitKeys keys) {
      if (keys.rise[0] > keys.rise[1]) {
         return DataResult.error(() -> "orbit.keys: rise is [lowest, highest]");
      } else if (Math.abs(keys.tilt[0]) > 60.0F || Math.abs(keys.tilt[1]) > 60.0F) {
         return DataResult.error(() -> "orbit.keys: tilt stays within [-60, 60]");
      } else {
         return !(keys.distance[0] < 0.1F) && !(keys.distance[1] < 0.1F) && !(keys.distance[0] > 4.0F) && !(keys.distance[1] > 4.0F)
            ? DataResult.success(keys)
            : DataResult.error(() -> "orbit.keys: distance stays within [0.1, 4]");
      }
   }
}
