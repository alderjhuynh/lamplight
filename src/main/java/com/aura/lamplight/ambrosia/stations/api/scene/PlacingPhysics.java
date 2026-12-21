package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public record PlacingPhysics(
   float gravity,
   float friction,
   boolean uprightFlat,
   float rock,
   float flatDepth,
   float hover,
   float carryLag,
   float reach,
   float climb,
   boolean swing,
   float swingAngle,
   float swingCalm,
   float hopTime,
   float toss,
   boolean handPushes,
   float handForce,
   float turnPower,
   PlacingPhysics.FallOff fallOff,
   float maxSpeed,
   float bounce,
   boolean pileRides,
   PlacingPhysics.FlatPoses flatPoses,
   float flush,
   boolean landingSound,
   float pushOut,
   PlacingPhysics.Wake wake,
   float fallEase
) {
   public static final PlacingPhysics DEFAULT = new PlacingPhysics(
      157.0F,
      0.6F,
      true,
      25.0F,
      0.0F,
      1.5F,
      0.035F,
      4.0F,
      48.0F,
      true,
      12.0F,
      0.15F,
      0.1F,
      0.0F,
      false,
      40000.0F,
      1.5F,
      PlacingPhysics.FallOff.ANY,
      80.0F,
      0.0F,
      true,
      PlacingPhysics.FlatPoses.FREE,
      0.3F,
      true,
      12.0F,
      PlacingPhysics.Wake.NEAR,
      0.008F
   );
   public static final Codec<PlacingPhysics> CODEC = StrictCodecs.<PlacingPhysics>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.floatRange(1.0F, 4000.0F), "gravity", DEFAULT.gravity()).forGetter(PlacingPhysics::gravity),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "friction", DEFAULT.friction()).forGetter(PlacingPhysics::friction),
            StrictCodecs.optional(Codec.BOOL, "upright_flat", DEFAULT.uprightFlat()).forGetter(PlacingPhysics::uprightFlat),
            StrictCodecs.optional(Codec.floatRange(0.0F, 45.0F), "rock", DEFAULT.rock()).forGetter(PlacingPhysics::rock),
            StrictCodecs.optional(Codec.floatRange(0.0F, 2.0F), "flat_depth", DEFAULT.flatDepth()).forGetter(PlacingPhysics::flatDepth),
            PlacingPhysics.Hand.MAP_CODEC
               .forGetter(
                  physics -> new PlacingPhysics.Hand(
                     physics.hover,
                     physics.carryLag,
                     physics.reach,
                     physics.climb,
                     physics.swing,
                     physics.swingAngle,
                     physics.swingCalm,
                     physics.hopTime,
                     physics.toss,
                     physics.handPushes,
                     physics.handForce
                  )
               ),
            StrictCodecs.optional(Codec.floatRange(1.0F, 3.0F), "turn_power", DEFAULT.turnPower()).forGetter(PlacingPhysics::turnPower),
            StrictCodecs.optional(PlacingPhysics.FallOff.CODEC, "fall_off", DEFAULT.fallOff()).forGetter(PlacingPhysics::fallOff),
            StrictCodecs.optional(Codec.floatRange(10.0F, 400.0F), "max_speed", DEFAULT.maxSpeed()).forGetter(PlacingPhysics::maxSpeed),
            StrictCodecs.optional(Codec.floatRange(0.0F, 0.5F), "bounce", DEFAULT.bounce()).forGetter(PlacingPhysics::bounce),
            StrictCodecs.optional(Codec.BOOL, "pile_rides", DEFAULT.pileRides()).forGetter(PlacingPhysics::pileRides),
            StrictCodecs.optional(PlacingPhysics.FlatPoses.CODEC, "flat_poses", DEFAULT.flatPoses()).forGetter(PlacingPhysics::flatPoses),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "flush", DEFAULT.flush()).forGetter(PlacingPhysics::flush),
            StrictCodecs.optional(Codec.BOOL, "landing_sound", DEFAULT.landingSound()).forGetter(PlacingPhysics::landingSound),
            PlacingPhysics.Rest.MAP_CODEC.forGetter(physics -> new PlacingPhysics.Rest(physics.pushOut, physics.wake, physics.fallEase))
         )
         .apply(
            instance,
            (gravity, friction, uprightFlat, rock, flatDepth, hand, turnPower, fallOff, maxSpeed, bounce, pileRides, flatPoses, flush, landingSound, rest) -> new PlacingPhysics(
               gravity,
               friction,
               uprightFlat,
               rock,
               flatDepth,
               hand.hover(),
               hand.carryLag(),
               hand.reach(),
               hand.climb(),
               hand.swing(),
               hand.swingAngle(),
               hand.swingCalm(),
               hand.hopTime(),
               hand.toss(),
               hand.handPushes(),
               hand.handForce(),
               turnPower,
               fallOff,
               maxSpeed,
               bounce,
               pileRides,
               flatPoses,
               flush,
               landingSound,
               rest.pushOut(),
               rest.wake(),
               rest.fallEase()
            )
         )
   );

   public PlacingPhysics(
      float gravity,
      float friction,
      boolean uprightFlat,
      float rock,
      float flatDepth,
      float hover,
      float carryLag,
      float reach,
      float climb,
      boolean swing,
      float swingAngle,
      float swingCalm,
      float hopTime,
      float toss,
      boolean handPushes,
      float handForce,
      float turnPower,
      PlacingPhysics.FallOff fallOff,
      float maxSpeed,
      float bounce,
      boolean pileRides,
      PlacingPhysics.FlatPoses flatPoses,
      float flush,
      boolean landingSound
   ) {
      this(
         gravity,
         friction,
         uprightFlat,
         rock,
         flatDepth,
         hover,
         carryLag,
         reach,
         climb,
         swing,
         swingAngle,
         swingCalm,
         hopTime,
         toss,
         handPushes,
         handForce,
         turnPower,
         fallOff,
         maxSpeed,
         bounce,
         pileRides,
         flatPoses,
         flush,
         landingSound,
         DEFAULT.pushOut(),
         DEFAULT.wake(),
         DEFAULT.fallEase()
      );
   }

   public PlacingPhysics(
      float gravity,
      float friction,
      boolean uprightFlat,
      float rock,
      float flatDepth,
      float hover,
      float carryLag,
      float reach,
      float climb,
      boolean swing,
      float swingAngle,
      float swingCalm,
      float hopTime,
      float toss,
      boolean handPushes,
      float handForce,
      float turnPower,
      PlacingPhysics.FallOff fallOff,
      float maxSpeed,
      float bounce
   ) {
      this(
         gravity,
         friction,
         uprightFlat,
         rock,
         flatDepth,
         hover,
         carryLag,
         reach,
         climb,
         swing,
         swingAngle,
         swingCalm,
         hopTime,
         toss,
         handPushes,
         handForce,
         turnPower,
         fallOff,
         maxSpeed,
         bounce,
         DEFAULT.pileRides(),
         DEFAULT.flatPoses(),
         DEFAULT.flush(),
         DEFAULT.landingSound()
      );
   }

   public enum FallOff implements StringRepresentable {
      HELD,
      ANY;

      public static final Codec<PlacingPhysics.FallOff> CODEC = StringRepresentable.fromEnum(PlacingPhysics.FallOff::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }

   public enum FlatPoses implements StringRepresentable {
      TWO,
      FREE;

      public static final Codec<PlacingPhysics.FlatPoses> CODEC = StringRepresentable.fromEnum(PlacingPhysics.FlatPoses::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }

   private record Hand(
      float hover,
      float carryLag,
      float reach,
      float climb,
      boolean swing,
      float swingAngle,
      float swingCalm,
      float hopTime,
      float toss,
      boolean handPushes,
      float handForce
   ) {
      static final MapCodec<PlacingPhysics.Hand> MAP_CODEC = RecordCodecBuilder.<PlacingPhysics.Hand>mapCodec(
         instance -> instance.group(
               StrictCodecs.optional(Codec.floatRange(0.0F, 8.0F), "hover", PlacingPhysics.DEFAULT.hover()).forGetter(PlacingPhysics.Hand::hover),
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "carry_lag", PlacingPhysics.DEFAULT.carryLag()).forGetter(PlacingPhysics.Hand::carryLag),
               StrictCodecs.optional(Codec.floatRange(0.0F, 8.0F), "reach", PlacingPhysics.DEFAULT.reach()).forGetter(PlacingPhysics.Hand::reach),
               StrictCodecs.optional(Codec.floatRange(1.0F, 1000.0F), "climb", PlacingPhysics.DEFAULT.climb()).forGetter(PlacingPhysics.Hand::climb),
               StrictCodecs.optional(Codec.BOOL, "swing", PlacingPhysics.DEFAULT.swing()).forGetter(PlacingPhysics.Hand::swing),
               StrictCodecs.optional(Codec.floatRange(0.0F, 60.0F), "swing_angle", PlacingPhysics.DEFAULT.swingAngle())
                  .forGetter(PlacingPhysics.Hand::swingAngle),
               StrictCodecs.optional(Codec.floatRange(0.1F, 2.0F), "swing_calm", PlacingPhysics.DEFAULT.swingCalm()).forGetter(PlacingPhysics.Hand::swingCalm),
               StrictCodecs.optional(Codec.floatRange(0.0F, 0.5F), "hop_time", PlacingPhysics.DEFAULT.hopTime()).forGetter(PlacingPhysics.Hand::hopTime),
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "toss", PlacingPhysics.DEFAULT.toss()).forGetter(PlacingPhysics.Hand::toss),
               StrictCodecs.optional(Codec.BOOL, "hand_pushes", PlacingPhysics.DEFAULT.handPushes()).forGetter(PlacingPhysics.Hand::handPushes),
               StrictCodecs.optional(Codec.floatRange(1000.0F, 1.0E7F), "hand_force", PlacingPhysics.DEFAULT.handForce())
                  .forGetter(PlacingPhysics.Hand::handForce)
            )
            .apply(instance, PlacingPhysics.Hand::new)
      );
   }

   private record Rest(float pushOut, PlacingPhysics.Wake wake, float fallEase) {
      static final MapCodec<PlacingPhysics.Rest> MAP_CODEC = RecordCodecBuilder.<PlacingPhysics.Rest>mapCodec(
         instance -> instance.group(
               StrictCodecs.optional(Codec.floatRange(0.0F, 200.0F), "push_out", PlacingPhysics.DEFAULT.pushOut()).forGetter(PlacingPhysics.Rest::pushOut),
               StrictCodecs.optional(PlacingPhysics.Wake.CODEC, "wake", PlacingPhysics.DEFAULT.wake()).forGetter(PlacingPhysics.Rest::wake),
               StrictCodecs.optional(Codec.floatRange(0.0F, 0.5F), "fall_ease", PlacingPhysics.DEFAULT.fallEase()).forGetter(PlacingPhysics.Rest::fallEase)
            )
            .apply(instance, PlacingPhysics.Rest::new)
      );
   }

   public enum Wake implements StringRepresentable {
      NEAR,
      ALL;

      public static final Codec<PlacingPhysics.Wake> CODEC = StringRepresentable.fromEnum(PlacingPhysics.Wake::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
