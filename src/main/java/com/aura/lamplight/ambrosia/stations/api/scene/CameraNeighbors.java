package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;

public record CameraNeighbors(boolean enabled, int range, float zone, float delay, float time, boolean hint, int hintColor, boolean keys) {
   public static final CameraNeighbors DEFAULT = new CameraNeighbors(true, 3, 0.03F, 0.3F, 0.45F, true, -788529153, true);
   public static final CameraNeighbors NONE;
   public static final Codec<CameraNeighbors> CODEC = StrictCodecs.<CameraNeighbors>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.BOOL, "enabled", DEFAULT.enabled).forGetter(CameraNeighbors::enabled),
            StrictCodecs.optional(Codec.intRange(1, 8), "range", DEFAULT.range).forGetter(CameraNeighbors::range),
            StrictCodecs.optional(Codec.floatRange(0.005F, 0.3F), "zone", DEFAULT.zone).forGetter(CameraNeighbors::zone),
            StrictCodecs.optional(Codec.floatRange(0.0F, 2.0F), "delay", DEFAULT.delay).forGetter(CameraNeighbors::delay),
            StrictCodecs.optional(Codec.floatRange(0.05F, 5.0F), "time", DEFAULT.time).forGetter(CameraNeighbors::time),
            StrictCodecs.optional(Codec.BOOL, "hint", DEFAULT.hint).forGetter(CameraNeighbors::hint),
            StrictCodecs.optional(Visual.COLOR, "hint_color", DEFAULT.hintColor).forGetter(CameraNeighbors::hintColor),
            StrictCodecs.optional(Codec.BOOL, "keys", DEFAULT.keys).forGetter(CameraNeighbors::keys)
         )
         .apply(instance, CameraNeighbors::new)
   );

   public CameraNeighbors(boolean enabled, int range, float zone, float delay, float time, boolean hint, int hintColor) {
      this(enabled, range, zone, delay, time, hint, hintColor, true);
   }

   static {
      NONE = new CameraNeighbors(false, DEFAULT.range, DEFAULT.zone, DEFAULT.delay, DEFAULT.time, DEFAULT.hint, DEFAULT.hintColor, DEFAULT.keys);
   }
}
