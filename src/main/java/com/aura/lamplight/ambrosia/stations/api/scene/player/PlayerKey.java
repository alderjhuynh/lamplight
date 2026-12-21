package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.List;
import java.util.Optional;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record PlayerKey(float at, Optional<String> pose, Vector3fc move, String ease) {
   public static final List<String> EASES = List.of("smooth", "in", "out", "linear", "back", "hold");
   public static final Codec<PlayerKey> CODEC = StrictCodecs.<PlayerKey>record(
         instance -> instance.group(
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "at", 0.0F).forGetter(PlayerKey::at),
               StrictCodecs.optional(Codec.STRING, "pose").forGetter(PlayerKey::pose),
               StrictCodecs.optional(StrictCodecs.VEC3, "move", new Vector3f()).forGetter(key -> new Vector3f(key.move)),
               StrictCodecs.optional(Codec.STRING, "ease", "smooth").forGetter(PlayerKey::ease)
            )
            .apply(instance, PlayerKey::new)
      )
      .comapFlatMap(
         key -> EASES.contains(key.ease) ? DataResult.success(key) : DataResult.error(() -> "\"ease\": no \"" + key.ease + "\"; there are " + EASES),
         key -> key
      );

   @SuppressWarnings("unused")
   public PlayerKey {
      Vector3fc var5 = new Vector3f(move);
   }

   public static PlayerKey of(float at, String pose, float x, float y, float z) {
      return new PlayerKey(at, Optional.ofNullable(pose), new Vector3f(x, y, z), "smooth");
   }

   public PlayerKey withEase(String ease) {
      return new PlayerKey(this.at, this.pose, this.move, ease);
   }

   public float eased(float share) {
      float t = Math.max(0.0F, Math.min(1.0F, share));

      return switch (this.ease) {
         case "in" -> t * t * t;
         case "out" -> 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
         case "linear" -> t;
         case "back" -> {
            float s = 1.70158F;
            float u = t - 1.0F;
            yield 1.0F + (s + 1.0F) * u * u * u + s * u * u;
         }
         case "hold" -> t >= 1.0F ? 1.0F : 0.0F;
         default -> t * t * (3.0F - 2.0F * t);
      };
   }
}
