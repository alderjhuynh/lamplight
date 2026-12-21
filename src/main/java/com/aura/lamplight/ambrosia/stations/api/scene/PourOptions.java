package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;

public record PourOptions(boolean hints, int hintColor, boolean meter, boolean stream, float streamWidth) {
   public static final PourOptions DEFAULT = new PourOptions(true, 1090519039, true, true, 1.4F);
   public static final Codec<PourOptions> CODEC = StrictCodecs.<PourOptions>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.BOOL, "hints", DEFAULT.hints).forGetter(PourOptions::hints),
            StrictCodecs.optional(Visual.COLOR, "hint_color", DEFAULT.hintColor).forGetter(PourOptions::hintColor),
            StrictCodecs.optional(Codec.BOOL, "meter", DEFAULT.meter).forGetter(PourOptions::meter),
            StrictCodecs.optional(Codec.BOOL, "stream", DEFAULT.stream).forGetter(PourOptions::stream),
            StrictCodecs.optional(Codec.floatRange(0.05F, 8.0F), "stream_width", DEFAULT.streamWidth).forGetter(PourOptions::streamWidth)
         )
         .apply(instance, PourOptions::new)
   );
}
