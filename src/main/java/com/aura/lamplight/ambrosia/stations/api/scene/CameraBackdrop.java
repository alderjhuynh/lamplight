package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;

public record CameraBackdrop(int color, float middle, float edge, float behind) {
   public static final CameraBackdrop DEFAULT = new CameraBackdrop(-16447734, 0.55F, 0.92F, 8.0F);
   public static final Codec<CameraBackdrop> CODEC = StrictCodecs.<CameraBackdrop>record(
      instance -> instance.group(
            StrictCodecs.optional(Visual.COLOR, "color", DEFAULT.color).forGetter(CameraBackdrop::color),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "middle", DEFAULT.middle).forGetter(CameraBackdrop::middle),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "edge", DEFAULT.edge).forGetter(CameraBackdrop::edge),
            StrictCodecs.optional(Codec.floatRange(0.0F, 256.0F), "behind", DEFAULT.behind).forGetter(CameraBackdrop::behind)
         )
         .apply(instance, CameraBackdrop::new)
   );
}
