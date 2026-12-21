package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record PlayerPose(
   Vector3fc head, Vector3fc body, Optional<Vector3fc> rightArm, Optional<Vector3fc> leftArm, Vector3fc rightLeg, Vector3fc leftLeg, Vector3fc offset
) {
   private static final Vector3fc ZERO = new Vector3f();
   public static final PlayerPose STAND = new PlayerPose(ZERO, ZERO, Optional.empty(), Optional.empty(), ZERO, ZERO, ZERO);
   public static final Codec<PlayerPose> CODEC = StrictCodecs.<PlayerPose>record(
      instance -> instance.group(
            StrictCodecs.optional(StrictCodecs.VEC3, "head", new Vector3f()).forGetter(pose -> new Vector3f(pose.head)),
            StrictCodecs.optional(StrictCodecs.VEC3, "body", new Vector3f()).forGetter(pose -> new Vector3f(pose.body)),
            StrictCodecs.optional(StrictCodecs.VEC3, "right_arm").forGetter(pose -> pose.rightArm.map(Vector3f::new)),
            StrictCodecs.optional(StrictCodecs.VEC3, "left_arm").forGetter(pose -> pose.leftArm.map(Vector3f::new)),
            StrictCodecs.optional(StrictCodecs.VEC3, "right_leg", new Vector3f()).forGetter(pose -> new Vector3f(pose.rightLeg)),
            StrictCodecs.optional(StrictCodecs.VEC3, "left_leg", new Vector3f()).forGetter(pose -> new Vector3f(pose.leftLeg)),
            StrictCodecs.optional(StrictCodecs.VEC3, "offset", new Vector3f()).forGetter(pose -> new Vector3f(pose.offset))
         )
         .apply(
            instance,
            (head, body, rightArm, leftArm, rightLeg, leftLeg, offset) -> new PlayerPose(
               head, body, rightArm.map(arm -> (Vector3fc)arm), leftArm.map(arm -> (Vector3fc)arm), rightLeg, leftLeg, offset
            )
         )
   );

   public PlayerPose(
      Vector3fc head, Vector3fc body, Optional<Vector3fc> rightArm, Optional<Vector3fc> leftArm, Vector3fc rightLeg, Vector3fc leftLeg, Vector3fc offset
   ) {
      Vector3fc var8 = new Vector3f(head);
      Vector3fc var9 = new Vector3f(body);
      rightArm = rightArm.map(Vector3f::new);
      leftArm = leftArm.map(Vector3f::new);
      Vector3fc var12 = new Vector3f(rightLeg);
      Vector3fc var13 = new Vector3f(leftLeg);
      Vector3fc var14 = new Vector3f(offset);
      this.head = var8;
      this.body = var9;
      this.rightArm = rightArm;
      this.leftArm = leftArm;
      this.rightLeg = var12;
      this.leftLeg = var13;
      this.offset = var14;
   }

   public static PlayerPose.Builder builder() {
      return new PlayerPose.Builder();
   }

   public static final class Builder {
      private final Vector3f head = new Vector3f();
      private final Vector3f body = new Vector3f();
      private Vector3f rightArm;
      private Vector3f leftArm;
      private final Vector3f rightLeg = new Vector3f();
      private final Vector3f leftLeg = new Vector3f();
      private final Vector3f offset = new Vector3f();

      private Builder() {
      }

      public PlayerPose.Builder head(float nod, float turn, float tilt) {
         this.head.set(nod, turn, tilt);
         return this;
      }

      public PlayerPose.Builder body(float lean, float twist, float tilt) {
         this.body.set(lean, twist, tilt);
         return this;
      }

      public PlayerPose.Builder rightArm(float raise, float out, float twist) {
         this.rightArm = new Vector3f(raise, out, twist);
         return this;
      }

      public PlayerPose.Builder leftArm(float raise, float out, float twist) {
         this.leftArm = new Vector3f(raise, out, twist);
         return this;
      }

      public PlayerPose.Builder rightLeg(float raise, float out, float twist) {
         this.rightLeg.set(raise, out, twist);
         return this;
      }

      public PlayerPose.Builder leftLeg(float raise, float out, float twist) {
         this.leftLeg.set(raise, out, twist);
         return this;
      }

      public PlayerPose.Builder offset(float x, float y, float z) {
         this.offset.set(x, y, z);
         return this;
      }

      public PlayerPose build() {
         return new PlayerPose(
            this.head, this.body, Optional.ofNullable(this.rightArm), Optional.ofNullable(this.leftArm), this.rightLeg, this.leftLeg, this.offset
         );
      }
   }
}
