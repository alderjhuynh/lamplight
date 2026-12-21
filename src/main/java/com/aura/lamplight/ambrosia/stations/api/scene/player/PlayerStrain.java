package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;

public record PlayerStrain(String gesture, float toes, float lift, float first, float tilt, float settle) {
   public static final PlayerStrain DEFAULT = new PlayerStrain("", 0.9F, 0.5F, 0.55F, 8.0F, 5.0F);
   public static final Codec<PlayerStrain> CODEC = StrictCodecs.<PlayerStrain>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.STRING, "gesture", DEFAULT.gesture).forGetter(PlayerStrain::gesture),
            StrictCodecs.optional(Codec.floatRange(0.1F, 3.0F), "toes", DEFAULT.toes).forGetter(PlayerStrain::toes),
            StrictCodecs.optional(Codec.floatRange(0.1F, 3.0F), "lift", DEFAULT.lift).forGetter(PlayerStrain::lift),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "first", DEFAULT.first).forGetter(PlayerStrain::first),
            StrictCodecs.optional(Codec.floatRange(0.0F, 30.0F), "tilt", DEFAULT.tilt).forGetter(PlayerStrain::tilt),
            StrictCodecs.optional(Codec.floatRange(0.0F, 20.0F), "settle", DEFAULT.settle).forGetter(PlayerStrain::settle)
         )
         .apply(instance, PlayerStrain::new)
   );
}
