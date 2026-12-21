package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record PlayerGesture(
   float seconds,
   boolean hold,
   Vector3fc move,
   float circle,
   float bob,
   float period,
   Optional<String> pose,
   boolean bothHands,
   boolean pocket,
   float touch,
   int beats,
   Optional<String> beatPose,
   float stroll,
   Optional<String> then,
   float rest,
   float ease,
   List<PlayerKey> keys
) {
   public static final float TOUCH = 0.5F;
   private static final MapCodec<PlayerGesture> FIELDS = RecordCodecBuilder.<PlayerGesture>mapCodec(
      instance -> instance.group(
            StrictCodecs.optional(Codec.floatRange(0.05F, 10.0F), "seconds", 0.35F).forGetter(PlayerGesture::seconds),
            StrictCodecs.optional(Codec.BOOL, "hold", false).forGetter(PlayerGesture::hold),
            StrictCodecs.optional(StrictCodecs.VEC3, "move", new Vector3f()).forGetter(gesture -> new Vector3f(gesture.move)),
            StrictCodecs.optional(Codec.floatRange(0.0F, 16.0F), "circle", 0.0F).forGetter(PlayerGesture::circle),
            StrictCodecs.optional(Codec.floatRange(0.0F, 16.0F), "bob", 0.0F).forGetter(PlayerGesture::bob),
            StrictCodecs.optional(Codec.floatRange(0.05F, 10.0F), "period", 0.8F).forGetter(PlayerGesture::period),
            StrictCodecs.optional(Codec.STRING, "pose").forGetter(PlayerGesture::pose),
            StrictCodecs.optional(Codec.BOOL, "both_hands", false).forGetter(PlayerGesture::bothHands),
            StrictCodecs.optional(Codec.BOOL, "pocket", false).forGetter(PlayerGesture::pocket),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "touch", 0.5F).forGetter(PlayerGesture::touch),
            StrictCodecs.optional(Codec.intRange(0, 32), "beats", 0).forGetter(PlayerGesture::beats),
            StrictCodecs.optional(Codec.STRING, "beat_pose").forGetter(PlayerGesture::beatPose),
            StrictCodecs.optional(Codec.floatRange(0.0F, 150.0F), "stroll", 0.0F).forGetter(PlayerGesture::stroll),
            StrictCodecs.optional(Codec.STRING, "then").forGetter(PlayerGesture::then),
            StrictCodecs.optional(Codec.floatRange(-1.0F, 60.0F), "rest", -1.0F).forGetter(PlayerGesture::rest),
            StrictCodecs.optional(Codec.floatRange(0.0F, 5.0F), "ease", 0.0F).forGetter(PlayerGesture::ease)
         )
         .apply(instance, PlayerGesture::new)
   );
   public static final Codec<PlayerGesture> CODEC = StrictCodecs.<PlayerGesture>record(
      instance -> instance.group(
            FIELDS.forGetter(gesture -> gesture), StrictCodecs.optional(PlayerKey.CODEC.listOf(), "keys", List.of()).forGetter(PlayerGesture::keys)
         )
         .apply(instance, PlayerGesture::withKeys)
   );

   @SuppressWarnings("unused")
   public PlayerGesture {
      Vector3fc var18 = new Vector3f(move);
      keys = keys.stream().sorted(Comparator.comparingDouble(PlayerKey::at)).toList();
   }

   public PlayerGesture(
      float seconds,
      boolean hold,
      Vector3fc move,
      float circle,
      float bob,
      float period,
      Optional<String> pose,
      boolean bothHands,
      boolean pocket,
      float touch,
      int beats,
      Optional<String> beatPose,
      float stroll,
      Optional<String> then,
      float rest,
      float ease
   ) {
      this(seconds, hold, move, circle, bob, period, pose, bothHands, pocket, touch, beats, beatPose, stroll, then, rest, ease, List.of());
   }

   public PlayerGesture(
      float seconds,
      boolean hold,
      Vector3fc move,
      float circle,
      float bob,
      float period,
      Optional<String> pose,
      boolean bothHands,
      boolean pocket,
      float touch,
      int beats,
      Optional<String> beatPose,
      float stroll,
      Optional<String> then,
      float rest
   ) {
      this(seconds, hold, move, circle, bob, period, pose, bothHands, pocket, touch, beats, beatPose, stroll, then, rest, 0.0F);
   }

   public PlayerGesture(
      float seconds,
      boolean hold,
      Vector3fc move,
      float circle,
      float bob,
      float period,
      Optional<String> pose,
      boolean bothHands,
      boolean pocket,
      float touch,
      int beats,
      Optional<String> beatPose,
      float stroll
   ) {
      this(seconds, hold, move, circle, bob, period, pose, bothHands, pocket, touch, beats, beatPose, stroll, Optional.empty(), -1.0F);
   }

   public PlayerGesture(
      float seconds,
      boolean hold,
      Vector3fc move,
      float circle,
      float bob,
      float period,
      Optional<String> pose,
      boolean bothHands,
      boolean pocket,
      float touch,
      int beats,
      Optional<String> beatPose
   ) {
      this(seconds, hold, move, circle, bob, period, pose, bothHands, pocket, touch, beats, beatPose, 0.0F, Optional.empty(), -1.0F);
   }

   public PlayerGesture(
      float seconds, boolean hold, Vector3fc move, float circle, float bob, float period, Optional<String> pose, boolean bothHands, boolean pocket, float touch
   ) {
      this(seconds, hold, move, circle, bob, period, pose, bothHands, pocket, touch, 0, Optional.empty(), 0.0F);
   }

   public PlayerGesture(
      float seconds, boolean hold, Vector3fc move, float circle, float bob, float period, Optional<String> pose, boolean bothHands, boolean pocket
   ) {
      this(seconds, hold, move, circle, bob, period, pose, bothHands, pocket, 0.5F);
   }

   public PlayerGesture(float seconds, boolean hold, Vector3fc move, float circle, float bob, float period, Optional<String> pose, boolean bothHands) {
      this(seconds, hold, move, circle, bob, period, pose, bothHands, false);
   }

   public PlayerGesture withKeys(List<PlayerKey> keys) {
      return new PlayerGesture(
         this.seconds,
         this.hold,
         this.move,
         this.circle,
         this.bob,
         this.period,
         this.pose,
         this.bothHands,
         this.pocket,
         this.touch,
         this.beats,
         this.beatPose,
         this.stroll,
         this.then,
         this.rest,
         this.ease,
         keys
      );
   }

   public static PlayerGesture pocket(float seconds) {
      return new PlayerGesture(seconds, false, new Vector3f(), 0.0F, 0.0F, 0.8F, Optional.empty(), false, true);
   }

   public static PlayerGesture once(float seconds, float x, float y, float z) {
      return new PlayerGesture(seconds, false, new Vector3f(x, y, z), 0.0F, 0.0F, 0.8F, Optional.empty(), false);
   }

   public static PlayerGesture held(float circle, float bob, float period) {
      return new PlayerGesture(0.35F, true, new Vector3f(), circle, bob, period, Optional.empty(), false);
   }

   public PlayerGesture withTouch(float share) {
      return new PlayerGesture(
         this.seconds,
         this.hold,
         this.move,
         this.circle,
         this.bob,
         this.period,
         this.pose,
         this.bothHands,
         this.pocket,
         share,
         this.beats,
         this.beatPose,
         this.stroll,
         this.then,
         this.rest,
         this.ease,
         this.keys
      );
   }

   public PlayerGesture withPose(String name) {
      return new PlayerGesture(
         this.seconds,
         this.hold,
         this.move,
         this.circle,
         this.bob,
         this.period,
         Optional.of(name),
         this.bothHands,
         this.pocket,
         this.touch,
         this.beats,
         this.beatPose,
         this.stroll,
         this.then,
         this.rest,
         this.ease,
         this.keys
      );
   }

   public PlayerGesture withBothHands(boolean value) {
      return new PlayerGesture(
         this.seconds,
         this.hold,
         this.move,
         this.circle,
         this.bob,
         this.period,
         this.pose,
         value,
         this.pocket,
         this.touch,
         this.beats,
         this.beatPose,
         this.stroll,
         this.then,
         this.rest,
         this.ease,
         this.keys
      );
   }

   public PlayerGesture withBeats(int count, String beatPose) {
      return new PlayerGesture(
         this.seconds,
         this.hold,
         this.move,
         this.circle,
         this.bob,
         this.period,
         this.pose,
         this.bothHands,
         this.pocket,
         this.touch,
         count,
         Optional.of(beatPose),
         this.stroll,
         this.then,
         this.rest,
         this.ease,
         this.keys
      );
   }

   public PlayerGesture withStroll(float degrees) {
      return new PlayerGesture(
         this.seconds,
         this.hold,
         this.move,
         this.circle,
         this.bob,
         this.period,
         this.pose,
         this.bothHands,
         this.pocket,
         this.touch,
         this.beats,
         this.beatPose,
         degrees,
         this.then,
         this.rest,
         this.ease,
         this.keys
      );
   }

   public PlayerGesture withThen(String next, float restSeconds) {
      return new PlayerGesture(
         this.seconds,
         this.hold,
         this.move,
         this.circle,
         this.bob,
         this.period,
         this.pose,
         this.bothHands,
         this.pocket,
         this.touch,
         this.beats,
         this.beatPose,
         this.stroll,
         Optional.ofNullable(next),
         restSeconds,
         this.ease,
         this.keys
      );
   }

   public PlayerGesture withEase(float seconds) {
      return new PlayerGesture(
         this.seconds,
         this.hold,
         this.move,
         this.circle,
         this.bob,
         this.period,
         this.pose,
         this.bothHands,
         this.pocket,
         this.touch,
         this.beats,
         this.beatPose,
         this.stroll,
         this.then,
         this.rest,
         seconds,
         this.keys
      );
   }

   public PlayerGesture withMove(float x, float y, float z) {
      return new PlayerGesture(
         this.seconds,
         this.hold,
         new Vector3f(x, y, z),
         this.circle,
         this.bob,
         this.period,
         this.pose,
         this.bothHands,
         this.pocket,
         this.touch,
         this.beats,
         this.beatPose,
         this.stroll,
         this.then,
         this.rest,
         this.ease,
         this.keys
      );
   }
}
