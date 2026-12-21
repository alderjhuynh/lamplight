package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;

public record PlayerSit(String poses, String getUp, float out, float face, float beside) {
   public static final float DEFAULT_GET_UP = 0.8F;
   public static final Codec<PlayerSit> CODEC = StrictCodecs.<PlayerSit>record(
      instance -> instance.group(
            Codec.STRING.fieldOf("poses").forGetter(PlayerSit::poses),
            StrictCodecs.optional(Codec.STRING, "get_up", "").forGetter(PlayerSit::getUp),
            StrictCodecs.optional(Codec.floatRange(0.0F, 32.0F), "out", 0.0F).forGetter(PlayerSit::out),
            StrictCodecs.optional(Codec.floatRange(0.0F, 180.0F), "face", 0.0F).forGetter(PlayerSit::face),
            StrictCodecs.optional(Codec.floatRange(0.0F, 180.0F), "beside", 0.0F).forGetter(PlayerSit::beside)
         )
         .apply(instance, PlayerSit::new)
   );
}
