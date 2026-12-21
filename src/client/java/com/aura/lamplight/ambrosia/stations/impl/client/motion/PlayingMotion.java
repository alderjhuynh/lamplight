package com.aura.lamplight.ambrosia.stations.impl.client.motion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.client.motion.HandMotion;
import com.aura.lamplight.ambrosia.stations.api.client.motion.MotionThing;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.body.BodyMath;
import com.aura.lamplight.ambrosia.stations.impl.client.render.ShaderShadows;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class PlayingMotion {
   private static final float WAITS = 1.0F;
   private static final float SETS_OFF = 0.24F;
   private static final float COMES_HOME = 0.36F;
   private static final float LETS_GO = 0.7F;
   private static final float GONE = 0.2F;
   private static final float LETS_GO_IN = 0.2F;
   private static final float TAKES_OVER = 0.28F;
   private static final float LEFT_PACE = 1.6F;
   private static final float LEAVES = 0.2F;
   private static final double HOLDS_WITHIN = 0.3;
   private static final double LET_FLY = 4.0;
   private static final float CAMERA_GOES = 0.4F;
   private static final Vector3f REST = new Vector3f(0.5F, -0.45F, 0.8F);
   private static final Vector3f SHOULDER = new Vector3f(0.62F, -1.0F, 0.0F);
   private static final float LOWERED = 0.75F;
   private static final float ARM_BEHIND = 0.625F;
   private static final float FINGERS = 0.125F;
   private static final float HIGHEST = -0.1F;
   private static final float HIGHER = 0.3F;
   private static final float HIGHER_HOLDING = 0.5F;
   private static final float SOFTLY = 0.1F;
   private static final float DRAWN_IN = 0.55F;
   private static final float PICTURE_ENDS = 0.7F;
   private static final float ARM_HALF = 0.16F;
   private static final float HAND_SHARE = 0.6F;
   private static final float NEAREST = 0.55F;
   private static final float FARTHEST = 1.0F;
   private static final float ARM_TILT = 0.1F;
   private static final float FIST = 8.0F;
   private final HandMotion motion;
   private final MotionClip clip;
   private final boolean waits;
   private final boolean within;
   private final Map<HandMotion.Look, UnaryOperator<BlockState>> held = new IdentityHashMap<>();
   private final Set<String> passed = new HashSet<>();
   private Vector3f from;
   private Vector3f fist;
   private Vector3f path;
   private float left;
   private float arrived;
   private float near = 1.0F;
   private float wantedNear = 1.0F;
   private Boolean bare;
   private float time;
   private float age;
   private float taken = -1.0F;
   private static final int NOT_YET = 0;
   private static final int STAYS = 1;
   private static final int STAYED = 2;
   private int stay = 0;
   private boolean stayedNow;
   boolean soundTaken;

   PlayingMotion(HandMotion motion, MotionClip clip, boolean waits) {
      this.motion = motion;
      this.clip = clip;
      this.waits = waits;
      if (waits) {
         for (HandMotion.Look wanted : motion.looks()) {
            BlockState now = motion.player().level().getBlockState(wanted.pos());
            UnaryOperator<BlockState> look = state -> (wanted.over() == null ? !state.is(now.getBlock()) : !wanted.over().test(state))
               ? state
               : wanted.as().apply(state);
            this.held.put(wanted, look);
            BlockLooks.hold(wanted.pos(), look);
         }
      }

      this.within = this.isWithin();
   }

   private boolean isWithin() {
      for (HandMotion.Look look : this.held.keySet()) {
         if (new AABB(look.pos()).intersects(this.player().getBoundingBox())) {
            return true;
         }
      }

      return false;
   }

   HandMotion motion() {
      return this.motion;
   }

   AbstractClientPlayer player() {
      return this.motion.player();
   }

   HumanoidArm arm() {
      return this.motion.arm();
   }

   boolean hasHand() {
      return this.taken < 0.0F && this.time < this.clip.seconds();
   }

   Vector3f fist() {
      return this.fist;
   }

   void takenOver() {
      if (this.taken < 0.0F) {
         this.taken = 0.0F;
      }
   }

   void startFrom(Vector3f hand) {
      this.from = hand;
   }

   boolean has(String mark) {
      return this.passed.contains(mark);
   }

   float at(String track) {
      return this.clip.at(track, this.time);
   }

   private float side() {
      return this.arm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
   }

   boolean step(float dt) {
      this.age += dt;
      this.time = this.time + (this.taken < 0.0F ? dt : dt * 1.6F) * this.motion.speed();
      if (this.taken >= 0.0F) {
         this.taken += dt;
      }

      if (this.motion.stays() != null && this.stay != 2 && this.taken < 0.0F && this.time >= this.clip.seconds()) {
         boolean more = this.motion.stays().getAsBoolean();
         if (more || this.stay == 1) {
            this.time = Math.nextDown(this.clip.seconds());
         }

         this.stay = more ? 1 : 2;
         this.stayedNow = !more && this.time < this.clip.seconds();
      }

      this.near = Clamp.clamp(this.wantedNear, this.near - dt / 0.2F, this.near + dt / 0.2F);
      if (!this.within && !this.held.isEmpty() && this.isWithin()) {
         this.release(null);
      }

      Set<String> names = new HashSet<>(this.motion.marks().keySet());

      for (HandMotion.Look look : this.held.keySet()) {
         names.add(look.until());
      }

      if (this.motion.sounds() != null) {
         names.add(this.motion.sounds().until());
      }

      if (this.motion.drops() != null) {
         names.add(this.motion.drops());
      }

      for (String name : names) {
         if (this.time >= this.clip.mark(name) && this.passed.add(name)) {
            this.pass(name);
         }
      }

      return this.time >= this.clip.seconds() && (this.motion.landed().getAsBoolean() || this.time >= this.clip.seconds() + 1.0F);
   }

   boolean stayedUntilNow() {
      boolean now = this.stayedNow;
      this.stayedNow = false;
      return now;
   }

   boolean isHome() {
      return this.stay != 0 && this.endsBare();
   }

   private void pass(String name) {
      this.release(name);

      for (Runnable what : this.motion.marks().getOrDefault(name, List.of())) {
         try {
            what.run();
         } catch (RuntimeException e) {
            StationsMod.LOGGER.error("Motion {} failed at {}", new Object[]{this.motion.clip(), name, e});
         }
      }
   }

   void stop() {
      this.release(null);
   }

   private void release(String mark) {
      this.held.entrySet().removeIf(each -> {
         boolean now = mark == null || each.getKey().until().equals(mark);
         if (now) {
            BlockLooks.release(each.getKey().pos(), each.getValue());
         }

         return now;
      });
   }

   boolean holdsBlockEvent(BlockPos pos) {
      if (this.holdsEvents()) {
         for (HandMotion.Look look : this.motion.looks()) {
            if (look.pos().equals(pos)) {
               return true;
            }
         }
      }

      return false;
   }

   boolean holdsEvents() {
      return this.waits && this.motion.sounds() != null && this.motion.sounds().events().isEmpty() && !this.has(this.motion.sounds().until());
   }

   boolean holdsDrop(int ticks) {
      return this.waits && this.motion.drops() != null && !this.has(this.motion.drops()) && ticks <= this.age * 20.0F + 1.0F;
   }

   boolean holds(SoundEvent event, boolean block) {
      HandMotion.Sounds wanted = this.motion.sounds();
      return this.waits
         && wanted != null
         && !this.soundTaken
         && !this.has(wanted.until())
         && (wanted.events().isEmpty() ? block : wanted.events().contains(event));
   }

   boolean names(SoundEvent event) {
      return this.motion.sounds() != null && this.motion.sounds().events().contains(event);
   }

   private Vec3 outwards() {
      return Vec3.atLowerCornerOf(this.motion.face().getUnitVec3i());
   }

   Vec3 goal() {
      Vec3 target = this.motion.way() == null ? this.motion.target() : this.motion.way().apply(this.at("target.move"));
      return target.add(this.outwards().scale(this.at("thing.out") / 16.0));
   }

   private Quaternionf goalTurn() {
      Vec3 out = this.outwards();
      return this.motion.face().getAxis().isHorizontal()
         ? new Quaternionf().rotationY((float)Math.atan2(out.x, out.z))
         : new Quaternionf()
            .rotationY((180.0F - this.motion.yaw()) * (float) (Math.PI / 180.0))
            .rotateX(out.y > 0.0 ? (float) (-Math.PI / 2) : (float) (Math.PI / 2));
   }

   void seen(ItemStack stack) {
      if (this.bare == null) {
         this.bare = this.motion.hand() == InteractionHand.MAIN_HAND && stack.isEmpty();
      }
   }

   boolean startsBare() {
      return this.bare != null && this.bare;
   }

   boolean endsBare() {
      return this.motion.hand() == InteractionHand.MAIN_HAND && this.player().getMainHandItem().isEmpty();
   }

   private float away() {
      float out = this.from == null && this.startsBare() ? BodyMath.smoothstep(0.0F, 0.24F, this.time) : 1.0F;
      return this.endsBare() ? Math.min(out, 1.0F - BodyMath.smoothstep(this.clip.seconds() - 0.36F, this.clip.seconds(), this.time)) : out;
   }

   private float lowered() {
      boolean stays = this.time < this.clip.seconds() * 0.5F ? this.from != null || this.startsBare() : this.endsBare();
      return stays ? 0.0F : 1.0F - this.at("hand.raise");
   }

   Vector3f moveFist(MotionView view) {
      float side = this.side();
      Vector3f goal = view.toView(this.goal());
      Vector3f target = view.toHand(goal, Clamp.clamp(goal.z * 0.6F, 0.55F, 1.0F));
      this.wantedNear = BodyMath.smoothstep(0.2F, 0.7F, goal.z);
      target.sub(this.armTo(target).mul(0.125F));
      float way = this.at("hand.reach") * this.near;
      Vector3f at = new Vector3f(REST.x * side, REST.y, REST.z).lerp(target, way);
      at.y = at.y - this.lowered() * 0.75F;
      this.path = new Vector3f(at);
      float hold = this.at("hand.hold") * this.near;
      if (hold > 0.0F) {
         Vector3f thing = view.toView(this.thingAt(view, true, null, Clamp.clamp(this.at("thing.reach"), 0.0F, 1.0F), 0.0F));
         Vector3f on = view.toHand(thing, Mth.lerp(way, REST.z, target.z)).sub(this.grip());
         at.x = Mth.lerp(hold, at.x, on.x);
         at.y = Mth.lerp(hold, at.y, on.y);
      }

      at.add(this.at("hand.x") * side, this.at("hand.y"), this.at("hand.z"));
      if (this.from != null && this.time < 0.28F) {
         at.set(new Vector3f(this.from).lerp(at, BodyMath.smoothstep(0.0F, 0.28F, this.time)));
      }

      float over = at.y - -0.1F * at.z;
      if (over > 0.0F) {
         at.y = at.y - over * (1.0F - Mth.lerp(hold, 0.3F, 0.5F)) * Math.min(1.0F, over / 0.1F);
      }

      this.drawIn(at);
      this.fist = at;
      return at;
   }

   private Vector3f grip() {
      return new Vector3f(this.at("grip.x") * this.side(), this.at("grip.y"), this.at("grip.z"));
   }

   float stowed() {
      return this.from == null && !this.startsBare() ? Clamp.clamp(this.at("hand.stow"), 0.0F, 1.0F) : 1.0F;
   }

   private Vector3f shoulder() {
      return new Vector3f((SHOULDER.x + this.at("hand.elbow")) * this.side(), SHOULDER.y, SHOULDER.z);
   }

   private Vector3f armTo(Vector3f at) {
      return new Vector3f(at).sub(this.shoulder()).normalize();
   }

   private void drawIn(Vector3f at) {
      if (!this.endHidden(at)) {
         float least = 0.55F;
         float most = 1.0F;

         for (int i = 0; i < 10; i++) {
            float middle = (least + most) * 0.5F;
            if (this.endHidden(new Vector3f(at).mul(middle))) {
               least = middle;
            } else {
               most = middle;
            }
         }

         at.mul(least);
      }
   }

   private boolean endHidden(Vector3f at) {
      Vector3f end = this.armTo(at).mul(-0.625F).add(at);
      return end.y + 0.16F < -0.7F * end.z;
   }

   void drawArm(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderer<?> renderer) {
      if (this.fist != null && !this.player().isInvisible()) {
         float side = this.side();
         Vector3f shoulder = this.shoulder();
         Vector3f down = new Vector3f(this.fist.x, this.fist.y, -this.fist.z).sub(shoulder).normalize();
         Vector3f back = new Vector3f(down).mul(down.y).sub(0.0F, 1.0F, 0.0F).normalize();
         Vector3f across = new Vector3f(down).cross(back);
         Vector3f place = new Vector3f(this.fist.x, this.fist.y, -this.fist.z);
         Quaternionf turn = new Quaternionf()
            .setFromNormalized(new Matrix3f(across, down, back))
            .rotateY(this.at("hand.roll") * side * (float) (Math.PI / 180.0));
         Matrix4f toModel = this.fistToModel(side);
         float away = this.away();
         if (away < 1.0F) {
            Matrix4f game = bareHand(side).mul(new Matrix4f(toModel).invert());
            place = game.getTranslation(new Vector3f()).lerp(place, away);
            turn = game.getNormalizedRotation(new Quaternionf()).slerp(turn, away);
         }

         pose.pushPose();
         pose.translate(place.x, place.y, place.z);
         pose.mulPose(turn);
         pose.mulPose(toModel);
         Identifier skin = this.player().getSkin().body().texturePath();
         if (side > 0.0F) {
            renderer.renderRightHand(pose, collector, light, skin, this.player().isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
         } else {
            renderer.renderLeftHand(pose, collector, light, skin, this.player().isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
         }

         pose.popPose();
      }
   }

   private Matrix4f fistToModel(float side) {
      boolean slim = this.player().getSkin().model() == PlayerModelType.SLIM;
      return new Matrix4f()
         .translate((slim ? 0.5F : 1.0F) * side / 16.0F, -0.5F, 0.0F)
         .rotateZ(-0.1F * side)
         .translate(5.0F * side / 16.0F, -(slim ? 2.5F : 2.0F) / 16.0F, 0.0F);
   }

   private static Matrix4f bareHand(float side) {
      return new Matrix4f()
         .translate(0.64F * side, -0.6F, -0.72F)
         .rotateY(45.0F * side * (float) (Math.PI / 180.0))
         .translate(-side, 3.6F, 3.5F)
         .rotateZ(120.0F * side * (float) (Math.PI / 180.0))
         .rotateX((float) (Math.PI * 10.0 / 9.0))
         .rotateY(-135.0F * side * (float) (Math.PI / 180.0))
         .translate(5.6F * side, 0.0F, 0.0F);
   }

   void addCamera(float[] sum, float yaw, float pitch, Vec3 eye) {
      float share = this.motion.camera() * (this.taken < 0.0F ? 1.0F : 1.0F - BodyMath.smoothstep(0.0F, 0.4F, this.taken));
      if (!(share <= 0.0F) && !(this.time > this.clip.seconds())) {
         float side = this.side();
         Vec3 to = this.motion.target().subtract(eye);
         float look = this.at("camera.look");
         float toYaw = Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-to.x, to.z)) - yaw);
         float toPitch = (float)Math.toDegrees(Math.atan2(-to.y, to.horizontalDistance())) - pitch;
         sum[0] += (this.at("camera.pitch") + toPitch * look) * share;
         sum[1] += (this.at("camera.yaw") * side + toYaw * look) * share;
         sum[2] += this.at("camera.roll") * side * share;
         sum[3] += Math.min(this.at("camera.forward"), Math.max(0.0F, (float)to.length() - 0.6F)) * share;
         sum[4] += this.at("camera.up") * share;
      }
   }

   private Vec3 thingAt(MotionView view, boolean own, MotionBody body, float way, float partialTick) {
      if (!(way >= 1.0F) || !own && body != null && this.hasHand() && !(this.clip.at("thing.reach", this.clip.seconds()) > 0.5F)) {
         if (own) {
            return view.fromHand(this.grip().add(this.path)).lerp(this.goal(), way);
         }

         Vec3 palm = body.palm(partialTick);
         Vec3 off = this.goal().subtract(palm).scale(way);
         if (this.clip.at("thing.reach", this.clip.seconds()) > 0.5F) {
            return palm.add(off);
         }

         double most = 0.3 + (1.0F - this.at("hand.hold")) * 4.0;
         return palm.add(this.hasHand() && off.length() > most ? off.normalize().scale(most) : off);
      } else {
         return this.goal();
      }
   }

   void drawThing(PoseStack pose, SceneBuffers buffers, MotionView view, boolean own, MotionBody body, float partialTick) {
      MotionThing thing = this.motion.thing();
      float way = Clamp.clamp(this.at("thing.reach"), 0.0F, 1.0F);
      float size = this.at("thing.size") / 16.0F;
      if (!own) {
         if (body != null && body.isPosed()) {
            if (this.hasHand()) {
               float there = body.reach() * body.reach();
               this.arrived = way < 1.0F ? there : Math.max(this.arrived, there);
               this.left = way *= this.arrived;
               size *= Mth.lerp(way, 1.0F - body.held(), 1.0F);
            } else {
               way = Mth.lerp(Clamp.clamp(this.taken / 0.2F, 0.0F, 1.0F), this.left, 1.0F);
            }
         } else if (way < 1.0F) {
            return;
         }
      }

      if (thing != null && !(size <= 0.001F) && !(this.at("thing.shown") < 0.5F)) {
         Quaternionf turn = this.goalTurn();
         if (own && this.path == null) {
            this.moveFist(view);
         }

         Vec3 at = this.thingAt(view, own, body, way, partialTick);
         if (way < 1.0F) {
            Quaternionf held = own ? view.turn() : new Quaternionf().rotationY((float) Math.PI - MotionBody.yaw(this.player(), partialTick));
            turn = held.slerp(turn, way);
         }

         turn.rotateY(this.at("thing.yaw") * this.side() * (float) (Math.PI / 180.0))
            .rotateX(this.at("thing.pitch") * (float) (Math.PI / 180.0))
            .rotateZ(this.at("thing.roll") * this.side() * (float) (Math.PI / 180.0));
         Vector3f lightFrom = new Vector3f(0.0F, 1.0F, 0.0F).mul(pose.last().normal());
         int light = LightCoordsUtil.getLightCoords(this.player().level(), BlockPos.containing(this.motion.target().add(this.outwards().scale(0.1))));
         pose.pushPose();
         pose.translate(at.x - view.eye().x, at.y - view.eye().y, at.z - view.eye().z);
         pose.mulPose(turn);
         pose.scale(size, size, size);
         thing.draw(pose, buffers, new PlayingMotion.View(light, this.time, turn, lightFrom, ShaderShadows.isPackInUse()));
         pose.popPose();
      }
   }

   static boolean firstPerson(AbstractClientPlayer player) {
      Minecraft minecraft = Minecraft.getInstance();
      return player == minecraft.player && minecraft.getCameraEntity() == player && minecraft.options.getCameraType().isFirstPerson();
   }

   private record View(int light, float time, Quaternionf turn, Vector3f lightFrom, boolean packed) implements MotionThing.View {
      @Override
      public void vertex(VertexConsumer to, Pose pose, float x, float y, float z, float u, float v, float nx, float ny, float nz, int rgb) {
         float shade = 1.0F;
         Vector3f normal;
         if (this.packed) {
            normal = new Vector3f(nx, ny, nz).mul(pose.normal()).normalize();
         } else {
            Vector3f world = this.turn.transform(new Vector3f(nx, ny, nz));
            shade = Math.min(1.0F, world.x * world.x * 0.6F + world.y * world.y * (3.0F + world.y) / 4.0F + world.z * world.z * 0.8F);
            normal = this.lightFrom;
         }

         Vector3f at = pose.pose().transformPosition(new Vector3f(x, y, z));
         int color = ARGB.colorFromFloat(1.0F, (rgb >> 16 & 0xFF) / 255.0F * shade, (rgb >> 8 & 0xFF) / 255.0F * shade, (rgb & 0xFF) / 255.0F * shade);
         to.addVertex(at.x, at.y, at.z, color, u, v, OverlayTexture.NO_OVERLAY, this.light, normal.x, normal.y, normal.z);
      }
   }
}
