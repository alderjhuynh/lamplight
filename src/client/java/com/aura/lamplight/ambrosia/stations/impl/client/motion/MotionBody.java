package com.aura.lamplight.ambrosia.stations.impl.client.motion;

import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.body.BodyMath;
import java.util.Arrays;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class MotionBody {
   private static final float MOST_LEAN = (float)Math.toRadians(18.0);
   private static final float MOST_TWIST = (float)Math.toRadians(30.0);
   private static final float SHORTEST = 0.85F;
   private static final float LONGEST = 1.12F;
   private static final float MOST_STEP = 0.3F;
   private static final float STEP_LEG = 0.26F;
   private static final float SOME_LEAN = (float)Math.toRadians(5.0);
   private static final float OWN_LENGTH = 1.0F;
   private static final float ARM_ARC = 0.22F;
   private static final float FOLLOWS = 0.13F;
   private static final float RETURNS = 0.34F;
   private static final float HELD_FOLLOWS = 0.05F;
   private static final float STILL = 0.004F;
   private static final int WEIGHT = 0;
   private static final int REACH = 1;
   private static final int LEAN = 2;
   private static final int TWIST = 3;
   private static final int STEP = 4;
   private static final int HEAD = 5;
   private static final int UP = 6;
   private static final int AWAY = 7;
   private static final int X = 8;
   private static final int Y = 9;
   private static final int Z = 10;
   private static final int OTHER = 11;
   private static final int VALUES = 12;
   private final AbstractClientPlayer player;
   private final BodyMath.Reach solved = new BodyMath.Reach();
   private final float[] now = new float[12];
   private final float[] speed = new float[12];
   private final float[] wanted = new float[12];
   private final Vec3 origin;
   private HumanoidArm arm;
   private int posed;
   private final int begun = Motions.get().frameNo();
   private Vector3f palm;

   MotionBody(AbstractClientPlayer player, PlayingMotion motion) {
      this.player = player;
      this.origin = motion.motion().target();
      this.arm = motion.arm();
      this.want(motion);
      this.aim();
   }

   AbstractClientPlayer player() {
      return this.player;
   }

   boolean isPosed() {
      int now = Motions.get().frameNo();
      return now - this.posed <= 2 || now - this.begun <= 2;
   }

   float reach() {
      return Clamp.clamp(this.now[1], 0.0F, 1.0F);
   }

   float held() {
      return Clamp.clamp(1.0F - this.now[7], 0.0F, 1.0F);
   }

   HumanoidArm arm() {
      return this.arm;
   }

   private void aim() {
      for (int i = 8; i <= 10; i++) {
         this.now[i] = this.wanted[i];
         this.speed[i] = 0.0F;
      }
   }

   private void want(PlayingMotion motion) {
      this.wanted[0] = motion.at("body.weight");
      this.wanted[1] = motion.at("body.reach");
      this.wanted[2] = motion.at("body.lean");
      this.wanted[3] = motion.at("body.twist");
      this.wanted[4] = motion.at("body.step");
      this.wanted[5] = motion.at("body.head");
      this.wanted[6] = motion.at("body.up");
      this.wanted[7] = 1.0F - motion.at("body.held");
      this.wanted[11] = motion.at("body.other");
      Vec3 goal = motion.goal().subtract(this.origin);
      this.wanted[8] = (float)goal.x;
      this.wanted[9] = (float)goal.y + motion.at("body.aim") / 16.0F;
      this.wanted[10] = (float)goal.z;
   }

   boolean step(PlayingMotion motion, float dt) {
      if (motion != null) {
         this.want(motion);
         if (motion.arm() != this.arm || this.now[1] < 0.02F && this.speed[1] <= 0.0F) {
            if (motion.arm() != this.arm) {
               this.now[1] = this.speed[1] = this.now[7] = this.speed[7] = 0.0F;
            }

            this.arm = motion.arm();
            this.aim();
         }
      } else {
         Arrays.fill(this.wanted, 0, 8, 0.0F);
         this.wanted[11] = 0.0F;
      }

      float most = 0.0F;

      for (int i = 0; i < 12; i++) {
         float slow = i == 7 ? 0.05F : (motion != null ? 0.13F : 0.34F);
         float rate = 2.0F / slow;
         float off = this.now[i] - this.wanted[i];
         float pull = (this.speed[i] + rate * off) * dt;
         float fade = (float)Math.exp(-rate * dt);
         this.speed[i] = (this.speed[i] - rate * pull) * fade;
         this.now[i] = this.wanted[i] + (off + pull) * fade;
         if (i < 8) {
            most = Math.max(most, Math.abs(this.now[i]) + Math.abs(this.speed[i]) * 0.1F);
         }
      }

      return motion == null && most < 0.004F;
   }

   private Vec3 target() {
      return this.origin.add(this.now[8], this.now[9], this.now[10]);
   }

   private static float reachable(Vector3f target) {
      float flat = (float)Math.sqrt(target.x * target.x + target.z * target.z);
      return flat < 2.0F ? 1.0F : BodyMath.smoothstep(-0.45F, 0.1F, target.z / flat);
   }

   Vec3 palm(float partialTick) {
      return this.fromBody(this.palm != null ? this.palm : new Vector3f(this.arm == HumanoidArm.RIGHT ? -6.0F : 6.0F, 11.0F, 4.0F), partialTick);
   }

   Vec3 step(float partialTick) {
      if (!this.player.isPassenger() && !this.player.isFallFlying() && !(this.player.getSwimAmount(partialTick) > 0.0F)) {
         Vec3 to = this.target().subtract(this.player.getPosition(partialTick));
         Vec3 flat = new Vec3(to.x, 0.0, to.z);
         double up = to.y / 0.05859375 - 12.0 - 10.0;
         double length = 10.64F;
         double gets = (Math.sqrt(Math.max(0.0, length * length - up * up)) + 10.0F * Mth.sin(MOST_LEAN)) * 0.05859375;
         double gap = Clamp.clamp(flat.length() - gets, 0.0, 0.3F);
         return flat.normalize().scale(gap * this.now[4]).add(0.0, this.now[6] * 0.05859375F, 0.0);
      } else {
         return Vec3.ZERO;
      }
   }

   void apply(HumanoidModel<?> model, float partialTick) {
      this.posed = Motions.get().frameNo();
      float weight = Clamp.clamp(this.now[0], 0.0F, 1.0F);
      float reaching = this.reach();
      int left = this.arm == HumanoidArm.RIGHT ? -1 : 1;
      Vector3f target = this.toBody(this.target(), partialTick);
      float front = reachable(target);
      weight *= front;
      reaching *= front;
      Vector3f hip = new Vector3f(0.0F, 12.0F, 0.0F);
      boolean upright = !this.player.isCrouching()
         && this.player.getSwimAmount(partialTick) <= 0.0F
         && !this.player.isFallFlying()
         && !this.player.isSleeping();
      if (upright && weight > 0.001F) {
         BodyMath.solve(
            target,
            left,
            hip,
            this.now[2] * (float) (Math.PI / 180.0),
            left * this.now[3] * (float) (Math.PI / 180.0),
            0.0F,
            Mth.lerp(Clamp.clamp(this.now[4], 0.0F, 1.0F), SOME_LEAN, MOST_LEAN),
            MOST_TWIST,
            0.85F,
            1.12F,
            this.solved
         );
         float lean = this.solved.lean * weight;
         float twist = this.solved.twist * weight;
         Matrix3f torso = BodyMath.torso(lean, twist, 0.0F, new Matrix3f());
         Vector3f neck = BodyMath.toModel(BodyMath.onTorso(torso, hip, 0.0F, 12.0F, new Vector3f()), new Vector3f());
         float stride = (float)this.step(partialTick).horizontalDistance() / 0.3F * 0.26F;
         ModelPart ahead = left < 0 ? model.leftLeg : model.rightLeg;
         ModelPart behind = left < 0 ? model.rightLeg : model.leftLeg;
         ahead.xRot -= stride;
         behind.xRot += stride;
         shift(model.body, neck, 0.0F, 0.0F);
         shift(model.head, neck, 0.0F, 0.0F);
         model.head.zRot = model.head.zRot + this.now[5] * -left * (float) (Math.PI / 180.0);
         model.body.xRot += lean;
         model.body.yRot += twist;

         for (int side = -1; side <= 1; side += 2) {
            Vector3f joint = BodyMath.onTorso(torso, hip, side * 5.0F, 10.0F, new Vector3f());
            shift(side < 0 ? model.rightArm : model.leftArm, BodyMath.toModel(joint, new Vector3f()), side * 5.0F, 2.0F);
         }
      }

      (left < 0 ? model.leftArm : model.rightArm).xRot = (left < 0 ? model.leftArm : model.rightArm).xRot + this.now[11] * weight * (float) (Math.PI / 180.0);
      ModelPart part = left < 0 ? model.rightArm : model.leftArm;
      Vector3f joint = new Vector3f(part.x, 24.0F - part.y, -part.z);
      Vector3f way = new Vector3f(target).sub(joint);
      float far = Math.max(way.length(), 0.001F);
      way.div(far);
      Quaternionf turn = BodyMath.modelRotation(part.xRot, part.yRot, part.zRot, new Quaternionf());
      turn.slerp(BodyMath.armRotation(way, new Quaternionf()), reaching);
      Vector3f angles = BodyMath.modelAngles(turn, new Vector3f());
      part.xRot = angles.x;
      part.yRot = angles.y;
      part.zRot = angles.z - left * 0.22F * Mth.sin(reaching * (float) Math.PI);
      part.yScale = Mth.lerp(reaching, 1.0F, BodyMath.softStretch(far / 9.5F, 0.85F, 1.0F));
      this.palm = BodyMath.armDirection(part.xRot, part.yRot, part.zRot, new Vector3f()).mul(9.5F * part.yScale).add(joint);
   }

   private static void shift(ModelPart part, Vector3f place, float restX, float restY) {
      part.x = part.x + (place.x - restX);
      part.y = part.y + (place.y - restY);
      part.z = part.z + place.z;
   }

   static float yaw(AbstractClientPlayer player, float partialTick) {
      return Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot) * (float) (Math.PI / 180.0);
   }

   private Vector3f toBody(Vec3 world, float partialTick) {
      Vec3 from = world.subtract(this.player.getPosition(partialTick)).subtract(this.step(partialTick));
      float yaw = yaw(this.player, partialTick);
      float sin = Mth.sin(yaw);
      float cos = Mth.cos(yaw);
      return new Vector3f((float)(from.x * cos + from.z * sin), (float)from.y, (float)(-from.x * sin + from.z * cos)).div(0.05859375F);
   }

   private Vec3 fromBody(Vector3f body, float partialTick) {
      float yaw = yaw(this.player, partialTick);
      float sin = Mth.sin(yaw);
      float cos = Mth.cos(yaw);
      return this.player
         .getPosition(partialTick)
         .add(this.step(partialTick))
         .add((body.x * cos - body.z * sin) * 0.05859375F, body.y * 0.05859375F, (body.x * sin + body.z * cos) * 0.05859375F);
   }
}
