package com.aura.lamplight.ambrosia.stations.impl.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.aura.lamplight.ambrosia.stations.api.client.ModelWork;
import com.aura.lamplight.ambrosia.stations.api.client.puppet.ModelPuppet;
import com.aura.lamplight.ambrosia.stations.api.client.puppet.PuppetPose;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.body.BodyMath;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.network.BodyState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class PuppetBody extends BodyAnimation {
   private static final float TAKES = 0.3F;
   private static final float GIVES_BACK = 0.35F;
   private static final float PATIENCE = 4.0F;
   private static final double TOO_FAR = 12.0;
   private final ModelPuppet.Factory factory;
   private final PuppetPose pose = new PuppetPose();
   private ModelPuppet puppet;
   private BodyState state = BodyState.NONE;
   private float taken;
   private float weight;
   private float leavingFor;
   private boolean released;
   private boolean finished;
   private Vec3 offset = Vec3.ZERO;
   private Vec3 ground = Vec3.ZERO;
   private float yaw;

   PuppetBody(AbstractClientPlayer player, ClientStation station, ModelPuppet.Factory factory) {
      super(player, station);
      this.factory = factory;
   }

   @Override
   void carryOn(BodyAnimation from) {
      if (from instanceof PuppetBody other && other.puppet != null && other.station().pos().equals(this.station().pos())) {
         this.puppet = other.puppet;
         other.puppet = null;
         this.taken = other.taken;
         this.weight = other.weight;
         this.offset = other.offset;
         this.ground = other.ground;
         this.yaw = other.yaw;
      }
   }

   @Override
   void setState(BodyState next) {
      super.setState(next);
      this.state = next;
   }

   @Override
   void update(float dt, float partialTick) {
      AbstractClientPlayer player = this.player();
      boolean upright = player.isAlive()
         && !player.isSleeping()
         && !player.isFallFlying()
         && !player.isSpectator()
         && !player.isPassenger()
         && player.getPose() == Pose.STANDING;
      boolean stay = !this.isLeaving() && upright && this.station().scene() != null && !BodyCompat.yields(player);
      Vec3 real = player.getPosition(partialTick);
      float realYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
      if (this.puppet == null) {
         if (!stay) {
            this.finished = this.isLeaving();
            return;
         }

         this.puppet = this.factory.create(this.station().pos(), player);
         this.released = false;
      }

      this.pose.gone = false;
      ItemStack carried = stay ? this.state.carried().getDefaultInstance() : ItemStack.EMPTY;
      this.puppet
         .frame(
            new ModelPuppet.Moment(
               this.station(), player, dt, real, realYaw, !stay, carried, stay && this.state.reaching() ? this.state.target() : null, player.isLocalPlayer()
            ),
            this.pose
         );
      this.leavingFor = stay ? 0.0F : this.leavingFor + dt;
      this.released = !stay && (this.released || this.pose.gone || this.leavingFor > 4.0F || !upright || this.pose.feet.distanceToSqr(real) > 144.0);
      this.taken = Clamp.clamp(this.taken + dt / (this.released ? -0.35F : 0.3F), 0.0F, 1.0F);
      this.weight = BodyMath.smoothstep(0.0F, 1.0F, this.taken);
      this.offset = this.pose.feet.subtract(real).scale(this.weight);
      this.ground = this.offset.subtract(0.0, this.pose.air * this.weight, 0.0);
      this.yaw = Mth.rotLerp(this.weight, realYaw, this.pose.yaw);
      if (this.released && this.taken <= 0.0F) {
         this.dropWork();
         this.finished = this.isLeaving();
      }
   }

   @Override
   public void apply(HumanoidModel<?> model) {
      if (!(this.weight <= 0.001F)) {
         this.part(model.head, this.pose.head);
         this.part(model.body, this.pose.body);
         this.part(model.rightArm, this.pose.rightArm);
         this.part(model.leftArm, this.pose.leftArm);
         this.part(model.rightLeg, this.pose.rightLeg);
         this.part(model.leftLeg, this.pose.leftLeg);
      }
   }

   private void part(ModelPart part, PuppetPose.Part to) {
      float a = this.weight;
      part.x = Mth.lerp(a, part.x, to.at.x);
      part.y = Mth.lerp(a, part.y, to.at.y);
      part.z = Mth.lerp(a, part.z, to.at.z);
      part.xRot = turn(a, part.xRot, to.turn.x);
      part.yRot = turn(a, part.yRot, to.turn.y);
      part.zRot = turn(a, part.zRot, to.turn.z);
      part.yScale = Mth.lerp(a, part.yScale, to.length);
   }

   private static float turn(float share, float from, float to) {
      return share >= 1.0F ? to : from + Mth.wrapDegrees((to - from) * (180.0F / (float)Math.PI)) * (float) (Math.PI / 180.0) * share;
   }

   void tip(PoseStack poseStack) {
      if (!(this.weight <= 0.001F)) {
         float wide = Mth.lerp(this.weight, 1.0F, this.pose.wide);
         poseStack.scale(wide, Mth.lerp(this.weight, 1.0F, this.pose.tall), wide);
         if (this.pose.tipForward != 0.0F || this.pose.tipRight != 0.0F) {
            float at = this.pose.tipAt / 16.0F;
            poseStack.translate(0.0F, -at, 0.0F);
            poseStack.mulPose(Axis.XP.rotation(this.pose.tipForward * this.weight));
            poseStack.mulPose(Axis.ZP.rotation(-this.pose.tipRight * this.weight));
            poseStack.translate(0.0F, at, 0.0F);
         }
      }
   }

   void toBack(PoseStack poseStack) {
      PuppetPose.Part body = this.pose.body;
      float scale = this.weight / 16.0F;
      poseStack.translate(body.at.x * scale, body.at.y * scale, body.at.z * scale);
      poseStack.mulPose(new Quaternionf().rotationZYX(body.turn.z * this.weight, body.turn.y * this.weight, body.turn.x * this.weight));
   }

   float heldSize() {
      return this.pose.heldSize;
   }

   ItemStack held(HumanoidArm arm) {
      return arm == HumanoidArm.RIGHT ? this.pose.rightHand : this.pose.leftHand;
   }

   @Override
   void queue(ModelWork next) {
      if (this.puppet == null || !this.puppet.work(next)) {
         next.done().accept(null);
      }
   }

   @Override
   boolean cancel(ModelWork piece) {
      return this.puppet != null && this.puppet.cancelWork(piece);
   }

   @Override
   void dropWork() {
      if (this.puppet != null) {
         ModelPuppet gone = this.puppet;
         this.puppet = null;
         gone.removed();
      }
   }

   @Override
   boolean isFinished() {
      return this.finished;
   }

   @Override
   public float weight() {
      return this.weight;
   }

   @Override
   public Vec3 offset() {
      return this.offset;
   }

   @Override
   public Vec3 groundOffset() {
      return this.ground;
   }

   @Override
   public float airborne() {
      return this.pose.air * this.weight;
   }

   @Override
   public float yaw() {
      return this.yaw;
   }

   @Override
   public boolean turns() {
      return this.weight > 0.0F;
   }

   @Override
   public boolean shows() {
      return this.weight > 0.001F;
   }

   @Override
   float others() {
      return 1.0F - this.weight;
   }

   @Override
   public boolean hidesHeld() {
      return this.weight > 0.5F;
   }

   @Override
   public ItemStack carried() {
      return this.weight > 0.5F ? this.pose.rightHand : ItemStack.EMPTY;
   }

   @Override
   public void holdCarried(PoseStack poseStack) {
   }

   @Override
   public HumanoidArm workingSide() {
      return HumanoidArm.RIGHT;
   }

   @Override
   public boolean holdsItems() {
      return this.weight > 0.5F;
   }

   @Override
   boolean occupied() {
      return true;
   }

   @Override
   public boolean fits() {
      return true;
   }

   @Override
   public float fade() {
      return 1.0F;
   }

   @Override
   public Vec3 headShift() {
      return this.pose.crown.subtract(this.pose.feet).subtract(0.0, 1.8, 0.0).scale(this.weight);
   }
}
