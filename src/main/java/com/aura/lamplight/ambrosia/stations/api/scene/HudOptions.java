package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;

public record HudOptions(boolean slide, float seconds, boolean keepVignette, boolean hideWithF1) {
   public static final HudOptions DEFAULT = new HudOptions(true, 0.3F, true, true);
   public static final HudOptions INSTANT;
   public static final Codec<HudOptions> CODEC = StrictCodecs.<HudOptions>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.BOOL, "slide", DEFAULT.slide).forGetter(HudOptions::slide),
            StrictCodecs.optional(Codec.floatRange(0.05F, 3.0F), "seconds", DEFAULT.seconds).forGetter(HudOptions::seconds),
            StrictCodecs.optional(Codec.BOOL, "keep_vignette", DEFAULT.keepVignette).forGetter(HudOptions::keepVignette),
            StrictCodecs.optional(Codec.BOOL, "hide_with_f1", DEFAULT.hideWithF1).forGetter(HudOptions::hideWithF1)
         )
         .apply(instance, HudOptions::new)
   );

   public HudOptions(boolean slide, float seconds) {
      this(slide, seconds, true);
   }

   public HudOptions(boolean slide, float seconds, boolean keepVignette) {
      this(slide, seconds, keepVignette, true);
   }

   public HudOptions withKeepVignette(boolean value) {
      return new HudOptions(this.slide, this.seconds, value, this.hideWithF1);
   }

   public HudOptions withHideWithF1(boolean value) {
      return new HudOptions(this.slide, this.seconds, this.keepVignette, value);
   }

   static {
      INSTANT = new HudOptions(false, DEFAULT.seconds, DEFAULT.keepVignette);
   }
}
