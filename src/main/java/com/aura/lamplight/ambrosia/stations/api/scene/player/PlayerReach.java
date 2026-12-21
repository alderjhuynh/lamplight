package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.util.StringRepresentable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record PlayerReach(
   PlayerReach.Arm arm,
   float minStretch,
   float maxStretch,
   float lean,
   float twist,
   float lift,
   float rise,
   boolean stool,
   float arc,
   float speed,
   Optional<Vector3fc> restRight,
   Optional<Vector3fc> restLeft,
   PlayerTool tool,
   float tiptoe,
   float hop,
   Optional<PlayerStrain> strain
) {
   public static final PlayerReach DEFAULT = new PlayerReach(
      PlayerReach.Arm.MAIN,
      0.75F,
      1.35F,
      28.0F,
      25.0F,
      1.5F,
      10.0F,
      true,
      5.0F,
      1.0F,
      Optional.empty(),
      Optional.empty(),
      PlayerTool.DEFAULT,
      0.0F,
      0.0F,
      Optional.empty()
   );
   public static final Codec<PlayerReach> CODEC = StrictCodecs.<PlayerReach>record(
      instance -> instance.group(
            StrictCodecs.optional(PlayerReach.Arm.CODEC, "arm", DEFAULT.arm).forGetter(PlayerReach::arm),
            StrictCodecs.optional(Codec.floatRange(0.4F, 1.0F), "min_stretch", DEFAULT.minStretch).forGetter(PlayerReach::minStretch),
            StrictCodecs.optional(Codec.floatRange(1.0F, 3.0F), "max_stretch", DEFAULT.maxStretch).forGetter(PlayerReach::maxStretch),
            StrictCodecs.optional(Codec.floatRange(0.0F, 60.0F), "lean", DEFAULT.lean).forGetter(PlayerReach::lean),
            StrictCodecs.optional(Codec.floatRange(0.0F, 60.0F), "twist", DEFAULT.twist).forGetter(PlayerReach::twist),
            StrictCodecs.optional(Codec.floatRange(0.0F, 16.0F), "lift", DEFAULT.lift).forGetter(PlayerReach::lift),
            StrictCodecs.optional(Codec.floatRange(0.0F, 16.0F), "rise", DEFAULT.rise).forGetter(PlayerReach::rise),
            StrictCodecs.optional(Codec.BOOL, "stool", DEFAULT.stool).forGetter(PlayerReach::stool),
            StrictCodecs.optional(Codec.floatRange(0.0F, 16.0F), "arc", DEFAULT.arc).forGetter(PlayerReach::arc),
            StrictCodecs.optional(Codec.floatRange(0.1F, 10.0F), "speed", DEFAULT.speed).forGetter(PlayerReach::speed),
            StrictCodecs.optional(StrictCodecs.VEC3, "rest_right").forGetter(reach -> reach.restRight.map(Vector3f::new)),
            StrictCodecs.optional(StrictCodecs.VEC3, "rest_left").forGetter(reach -> reach.restLeft.map(Vector3f::new)),
            StrictCodecs.optional(PlayerTool.CODEC, "tool", DEFAULT.tool).forGetter(PlayerReach::tool),
            StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "tiptoe", DEFAULT.tiptoe).forGetter(PlayerReach::tiptoe),
            StrictCodecs.optional(Codec.floatRange(0.0F, 16.0F), "hop", DEFAULT.hop).forGetter(PlayerReach::hop),
            StrictCodecs.optional(PlayerStrain.CODEC, "strain").forGetter(PlayerReach::strain)
         )
         .apply(
            instance,
            (arm, minStretch, maxStretch, lean, twist, lift, rise, stool, arc, speed, restRight, restLeft, tool, tiptoe, hop, strain) -> new PlayerReach(
               arm,
               minStretch,
               maxStretch,
               lean,
               twist,
               lift,
               rise,
               stool,
               arc,
               speed,
               restRight.map(point -> (Vector3fc)point),
               restLeft.map(point -> (Vector3fc)point),
               tool,
               tiptoe,
               hop,
               strain
            )
         )
   );

   public PlayerReach(
      PlayerReach.Arm arm,
      float minStretch,
      float maxStretch,
      float lean,
      float twist,
      float lift,
      float rise,
      boolean stool,
      float arc,
      float speed,
      Optional<Vector3fc> restRight,
      Optional<Vector3fc> restLeft,
      PlayerTool tool,
      float tiptoe,
      float hop
   ) {
      this(arm, minStretch, maxStretch, lean, twist, lift, rise, stool, arc, speed, restRight, restLeft, tool, tiptoe, hop, Optional.empty());
   }

   public PlayerReach(
      PlayerReach.Arm arm,
      float minStretch,
      float maxStretch,
      float lean,
      float twist,
      float lift,
      float rise,
      boolean stool,
      float arc,
      float speed,
      Optional<Vector3fc> restRight,
      Optional<Vector3fc> restLeft,
      PlayerTool tool
   ) {
      this(arm, minStretch, maxStretch, lean, twist, lift, rise, stool, arc, speed, restRight, restLeft, tool, DEFAULT.tiptoe, DEFAULT.hop);
   }

   public PlayerReach(
      PlayerReach.Arm arm,
      float minStretch,
      float maxStretch,
      float lean,
      float twist,
      float lift,
      float rise,
      boolean stool,
      float arc,
      float speed,
      Optional<Vector3fc> restRight,
      Optional<Vector3fc> restLeft
   ) {
      this(arm, minStretch, maxStretch, lean, twist, lift, rise, stool, arc, speed, restRight, restLeft, PlayerTool.DEFAULT);
   }

   public PlayerReach {
      restRight = restRight.map(Vector3f::new);
      restLeft = restLeft.map(Vector3f::new);
   }

   public PlayerReach withTool(PlayerTool value) {
      return new PlayerReach(
         this.arm,
         this.minStretch,
         this.maxStretch,
         this.lean,
         this.twist,
         this.lift,
         this.rise,
         this.stool,
         this.arc,
         this.speed,
         this.restRight,
         this.restLeft,
         value,
         this.tiptoe,
         this.hop,
         this.strain
      );
   }

   public PlayerReach withArm(PlayerReach.Arm value) {
      return new PlayerReach(
         value,
         this.minStretch,
         this.maxStretch,
         this.lean,
         this.twist,
         this.lift,
         this.rise,
         this.stool,
         this.arc,
         this.speed,
         this.restRight,
         this.restLeft,
         this.tool,
         this.tiptoe,
         this.hop,
         this.strain
      );
   }

   public PlayerReach withStretch(float min, float max) {
      return new PlayerReach(
         this.arm,
         min,
         max,
         this.lean,
         this.twist,
         this.lift,
         this.rise,
         this.stool,
         this.arc,
         this.speed,
         this.restRight,
         this.restLeft,
         this.tool,
         this.tiptoe,
         this.hop,
         this.strain
      );
   }

   public PlayerReach withTorso(float leanDegrees, float twistDegrees) {
      return new PlayerReach(
         this.arm,
         this.minStretch,
         this.maxStretch,
         leanDegrees,
         twistDegrees,
         this.lift,
         this.rise,
         this.stool,
         this.arc,
         this.speed,
         this.restRight,
         this.restLeft,
         this.tool,
         this.tiptoe,
         this.hop,
         this.strain
      );
   }

   public PlayerReach withHand(float liftPixels, float pace) {
      return new PlayerReach(
         this.arm,
         this.minStretch,
         this.maxStretch,
         this.lean,
         this.twist,
         liftPixels,
         this.rise,
         this.stool,
         this.arc,
         pace,
         this.restRight,
         this.restLeft,
         this.tool,
         this.tiptoe,
         this.hop,
         this.strain
      );
   }

   public PlayerReach withRise(float risePixels, float arcPixels) {
      return new PlayerReach(
         this.arm,
         this.minStretch,
         this.maxStretch,
         this.lean,
         this.twist,
         this.lift,
         risePixels,
         this.stool,
         arcPixels,
         this.speed,
         this.restRight,
         this.restLeft,
         this.tool,
         this.tiptoe,
         this.hop,
         this.strain
      );
   }

   public PlayerReach withStool(boolean value) {
      return new PlayerReach(
         this.arm,
         this.minStretch,
         this.maxStretch,
         this.lean,
         this.twist,
         this.lift,
         this.rise,
         value,
         this.arc,
         this.speed,
         this.restRight,
         this.restLeft,
         this.tool,
         this.tiptoe,
         this.hop,
         this.strain
      );
   }

   public PlayerReach withTiptoe(float tiptoePixels, float hopPixels) {
      return new PlayerReach(
         this.arm,
         this.minStretch,
         this.maxStretch,
         this.lean,
         this.twist,
         this.lift,
         this.rise,
         this.stool,
         this.arc,
         this.speed,
         this.restRight,
         this.restLeft,
         this.tool,
         tiptoePixels,
         hopPixels,
         this.strain
      );
   }

   public PlayerReach withRest(Vector3fc right, Vector3fc left) {
      return new PlayerReach(
         this.arm,
         this.minStretch,
         this.maxStretch,
         this.lean,
         this.twist,
         this.lift,
         this.rise,
         this.stool,
         this.arc,
         this.speed,
         Optional.ofNullable(right),
         Optional.ofNullable(left),
         this.tool,
         this.tiptoe,
         this.hop,
         this.strain
      );
   }

   public PlayerReach withStrain(PlayerStrain value) {
      return new PlayerReach(
         this.arm,
         this.minStretch,
         this.maxStretch,
         this.lean,
         this.twist,
         this.lift,
         this.rise,
         this.stool,
         this.arc,
         this.speed,
         this.restRight,
         this.restLeft,
         this.tool,
         this.tiptoe,
         this.hop,
         Optional.ofNullable(value)
      );
   }

   public enum Arm implements StringRepresentable {
      MAIN,
      OFF,
      RIGHT,
      LEFT;

      public static final Codec<PlayerReach.Arm> CODEC = StringRepresentable.fromEnum(PlayerReach.Arm::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
