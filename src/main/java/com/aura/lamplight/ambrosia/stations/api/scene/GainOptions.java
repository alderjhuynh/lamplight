package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;

public record GainOptions(boolean enabled, float time, float hold, boolean sound, boolean count) {
   public static final GainOptions DEFAULT = new GainOptions(true, 0.45F, 1.6F, true, true);
   public static final GainOptions OFF;
   public static final Codec<GainOptions> CODEC = StrictCodecs.<GainOptions>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.BOOL, "enabled", DEFAULT.enabled).forGetter(GainOptions::enabled),
            StrictCodecs.optional(Codec.floatRange(0.05F, 3.0F), "time", DEFAULT.time).forGetter(GainOptions::time),
            StrictCodecs.optional(Codec.floatRange(0.0F, 10.0F), "hold", DEFAULT.hold).forGetter(GainOptions::hold),
            StrictCodecs.optional(Codec.BOOL, "sound", DEFAULT.sound).forGetter(GainOptions::sound),
            StrictCodecs.optional(Codec.BOOL, "count", DEFAULT.count).forGetter(GainOptions::count)
         )
         .apply(instance, GainOptions::new)
   );

   static {
      OFF = new GainOptions(false, DEFAULT.time, DEFAULT.hold, DEFAULT.sound, DEFAULT.count);
   }
}
