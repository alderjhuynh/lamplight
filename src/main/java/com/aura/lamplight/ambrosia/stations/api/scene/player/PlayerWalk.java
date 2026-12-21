package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record PlayerWalk(
   boolean enabled,
   float maxDistance,
   float speed,
   float gap,
   Optional<Vector3fc> stand,
   boolean follow,
   float round,
   float beside,
   float linger,
   float aside,
   boolean stays,
   float stepBack,
   Optional<PlayerLively> lively,
   boolean away,
   boolean rests,
   Optional<PlayerSit> sit
) {
   public static final PlayerWalk DEFAULT = new PlayerWalk(
      true, 4.0F, 3.4F, 2.0F, Optional.empty(), false, 0.0F, 0.0F, 3.0F, 25.0F, false, 0.0F, Optional.empty(), false, true, Optional.empty()
   );
   public static final PlayerWalk OFF;
   public static final Codec<PlayerWalk> CODEC = StrictCodecs.<PlayerWalk>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.BOOL, "enabled", DEFAULT.enabled).forGetter(PlayerWalk::enabled),
            StrictCodecs.optional(Codec.floatRange(0.0F, 8.0F), "max_distance", DEFAULT.maxDistance).forGetter(PlayerWalk::maxDistance),
            StrictCodecs.optional(Codec.floatRange(0.5F, 12.0F), "speed", DEFAULT.speed).forGetter(PlayerWalk::speed),
            StrictCodecs.optional(Codec.floatRange(0.0F, 32.0F), "gap", DEFAULT.gap).forGetter(PlayerWalk::gap),
            StrictCodecs.optional(StrictCodecs.VEC3, "stand").forGetter(walk -> walk.stand.map(Vector3f::new)),
            StrictCodecs.optional(Codec.BOOL, "follow", DEFAULT.follow).forGetter(PlayerWalk::follow),
            StrictCodecs.optional(Codec.floatRange(0.0F, 64.0F), "round", DEFAULT.round).forGetter(PlayerWalk::round),
            StrictCodecs.optional(Codec.floatRange(-180.0F, 180.0F), "beside", DEFAULT.beside).forGetter(PlayerWalk::beside),
            StrictCodecs.optional(Codec.floatRange(0.0F, 60.0F), "linger", DEFAULT.linger).forGetter(PlayerWalk::linger),
            StrictCodecs.optional(Codec.floatRange(0.0F, 90.0F), "aside", DEFAULT.aside).forGetter(PlayerWalk::aside),
            StrictCodecs.optional(Codec.BOOL, "stays", DEFAULT.stays).forGetter(PlayerWalk::stays),
            StrictCodecs.optional(Codec.floatRange(0.0F, 32.0F), "step_back", DEFAULT.stepBack).forGetter(PlayerWalk::stepBack),
            StrictCodecs.optional(PlayerLively.CODEC, "lively").forGetter(PlayerWalk::lively),
            StrictCodecs.optional(Codec.BOOL, "away", DEFAULT.away).forGetter(PlayerWalk::away),
            StrictCodecs.optional(Codec.BOOL, "rests", DEFAULT.rests).forGetter(PlayerWalk::rests),
            StrictCodecs.optional(PlayerSit.CODEC, "sit").forGetter(PlayerWalk::sit)
         )
         .apply(
            instance,
            (enabled, maxDistance, speed, gap, stand, follow, round, beside, linger, aside, stays, stepBack, lively, away, rests, sit) -> new PlayerWalk(
               enabled,
               maxDistance,
               speed,
               gap,
               stand.map(point -> (Vector3fc)point),
               follow,
               round,
               beside,
               linger,
               aside,
               stays,
               stepBack,
               lively,
               away,
               rests,
               sit
            )
         )
   );

   public PlayerWalk {
      stand = stand.map(Vector3f::new);
   }

   public PlayerWalk(
      boolean enabled,
      float maxDistance,
      float speed,
      float gap,
      Optional<Vector3fc> stand,
      boolean follow,
      float round,
      float beside,
      float linger,
      float aside,
      boolean stays,
      float stepBack,
      Optional<PlayerLively> lively,
      boolean away,
      boolean rests
   ) {
      this(enabled, maxDistance, speed, gap, stand, follow, round, beside, linger, aside, stays, stepBack, lively, away, rests, Optional.empty());
   }

   public PlayerWalk(boolean enabled, float maxDistance, float speed, float gap, Optional<Vector3fc> stand) {
      this(enabled, maxDistance, speed, gap, stand, DEFAULT.follow, DEFAULT.round, DEFAULT.beside, DEFAULT.linger, DEFAULT.aside);
   }

   public PlayerWalk(
      boolean enabled,
      float maxDistance,
      float speed,
      float gap,
      Optional<Vector3fc> stand,
      boolean follow,
      float round,
      float beside,
      float linger,
      float aside
   ) {
      this(enabled, maxDistance, speed, gap, stand, follow, round, beside, linger, aside, DEFAULT.stays, DEFAULT.stepBack);
   }

   public PlayerWalk(
      boolean enabled,
      float maxDistance,
      float speed,
      float gap,
      Optional<Vector3fc> stand,
      boolean follow,
      float round,
      float beside,
      float linger,
      float aside,
      boolean stays,
      float stepBack,
      Optional<PlayerLively> lively
   ) {
      this(enabled, maxDistance, speed, gap, stand, follow, round, beside, linger, aside, stays, stepBack, lively, DEFAULT.away, DEFAULT.rests);
   }

   public PlayerWalk(
      boolean enabled,
      float maxDistance,
      float speed,
      float gap,
      Optional<Vector3fc> stand,
      boolean follow,
      float round,
      float beside,
      float linger,
      float aside,
      boolean stays,
      float stepBack
   ) {
      this(enabled, maxDistance, speed, gap, stand, follow, round, beside, linger, aside, stays, stepBack, Optional.empty(), DEFAULT.away, DEFAULT.rests);
   }

   public PlayerWalk withStand(float x, float z) {
      return new PlayerWalk(
         this.enabled,
         this.maxDistance,
         this.speed,
         this.gap,
         Optional.of(new Vector3f(x, 0.0F, z)),
         this.follow,
         this.round,
         this.beside,
         this.linger,
         this.aside,
         this.stays,
         this.stepBack,
         this.lively,
         this.away,
         this.rests,
         this.sit
      );
   }

   public PlayerWalk withMaxDistance(float blocks) {
      return new PlayerWalk(
         this.enabled,
         blocks,
         this.speed,
         this.gap,
         this.stand,
         this.follow,
         this.round,
         this.beside,
         this.linger,
         this.aside,
         this.stays,
         this.stepBack,
         this.lively,
         this.away,
         this.rests,
         this.sit
      );
   }

   public PlayerWalk withPace(float blocksPerSecond, float gapPixels) {
      return new PlayerWalk(
         this.enabled,
         this.maxDistance,
         blocksPerSecond,
         gapPixels,
         this.stand,
         this.follow,
         this.round,
         this.beside,
         this.linger,
         this.aside,
         this.stays,
         this.stepBack,
         this.lively,
         this.away,
         this.rests,
         this.sit
      );
   }

   public PlayerWalk withRound(float roundPixels, float besideDegrees, boolean follow, float lingerSeconds, float asideDegrees) {
      return new PlayerWalk(
         this.enabled,
         this.maxDistance,
         this.speed,
         this.gap,
         this.stand,
         follow,
         roundPixels,
         besideDegrees,
         lingerSeconds,
         asideDegrees,
         this.stays,
         this.stepBack,
         this.lively,
         this.away,
         this.rests,
         this.sit
      );
   }

   public PlayerWalk withStays(boolean stays, float stepBackPixels) {
      return new PlayerWalk(
         this.enabled,
         this.maxDistance,
         this.speed,
         this.gap,
         this.stand,
         this.follow,
         this.round,
         this.beside,
         this.linger,
         this.aside,
         stays,
         stepBackPixels,
         this.lively,
         this.away,
         this.rests,
         this.sit
      );
   }

   public PlayerWalk withClearView(boolean away, boolean rests) {
      return new PlayerWalk(
         this.enabled,
         this.maxDistance,
         this.speed,
         this.gap,
         this.stand,
         this.follow,
         this.round,
         this.beside,
         this.linger,
         this.aside,
         this.stays,
         this.stepBack,
         this.lively,
         away,
         rests,
         this.sit
      );
   }

   public PlayerWalk withLively(PlayerLively value) {
      return new PlayerWalk(
         this.enabled,
         this.maxDistance,
         this.speed,
         this.gap,
         this.stand,
         this.follow,
         this.round,
         this.beside,
         this.linger,
         this.aside,
         this.stays,
         this.stepBack,
         Optional.ofNullable(value),
         this.away,
         this.rests,
         this.sit
      );
   }

   public PlayerWalk withSit(PlayerSit value) {
      return new PlayerWalk(
         this.enabled,
         this.maxDistance,
         this.speed,
         this.gap,
         this.stand,
         this.follow,
         this.round,
         this.beside,
         this.linger,
         this.aside,
         this.stays,
         this.stepBack,
         this.lively,
         this.away,
         this.rests,
         Optional.ofNullable(value)
      );
   }

   static {
      OFF = new PlayerWalk(false, DEFAULT.maxDistance, DEFAULT.speed, DEFAULT.gap, Optional.empty());
   }
}
