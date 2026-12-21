package com.aura.lamplight.ambrosia.stations.impl.client.motion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.api.client.motion.BedMotion;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.body.OtherAnimations;
import com.aura.lamplight.ambrosia.stations.impl.client.render.ShaderShadows;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.BiFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class Beds {
   private static final Beds INSTANCE = new Beds();
   private static final float LIES_DOWN = 1.8F;
   private static final float GETS_UP = 1.4F;
   private static final double NEAR = 4.0;
   private static final float HIP = 0.703125F;
   private static final float FEET = 0.1F;
   private static final float EDGE = 0.3F;
   private static final float DANGLE = 1.05F;
   private static final float SIT_LEAN = 0.2F;
   private static final float RISE_LEAN = 0.38F;
   private static final float ARMS = 0.6F;
   private static final float ARMS_OUT = 0.16F;
   private static final float ARMS_FORWARD = 0.4F;
   private static final float HURRIES = 2.5F;
   private static final float HEAD_BACK = 0.5F;
   private static final float VIEW_LEAVES = 0.3F;
   private static final float VIEW_ARRIVES = 0.8F;
   private static final float SELF_SHOWN = 0.9F;
   private final List<BiFunction<AbstractClientPlayer, BlockState, BedMotion>> rules = new ArrayList<>();
   private final Map<AbstractClientPlayer, Beds.Sleeper> sleepers = new HashMap<>();
   private final Map<Object, AbstractClientPlayer> read = new WeakHashMap<>();
   private ClientLevel level;
   private Beds.View eyes;
   private Beds.View pivot;
   private Beds.View from;
   private Beds.View pivotFrom;

   private Beds() {
   }

   public static Beds get() {
      return INSTANCE;
   }

   public void add(BiFunction<AbstractClientPlayer, BlockState, BedMotion> rule) {
      this.rules.add(rule);
   }

   void frame(float dt) {
      if (!this.rules.isEmpty()) {
         this.watch();

         for (Entry<AbstractClientPlayer, Beds.Sleeper> each : this.sleepers.entrySet()) {
            Beds.Sleeper sleeper = each.getValue();
            if (sleeper.going != null) {
               float step = dt * sleeper.going.speed();
               if (sleeper.asleep) {
                  sleeper.way += step / 1.8F;
               } else {
                  double gone = sleeper.rose == null ? 0.0 : Math.min(each.getKey().position().distanceTo(sleeper.rose), 1.5);
                  sleeper.way -= step / 1.4F * (1.0F + 2.5F * (float)gone);
               }

               if (sleeper.way <= 0.0F || sleeper.way >= 1.0F) {
                  sleeper.way = sleeper.asleep ? 1.0F : 0.0F;
                  sleeper.going = null;
                  sleeper.body = false;
                  sleeper.still = sleeper.still & sleeper.asleep;
                  if (each.getKey() == Minecraft.getInstance().player) {
                     this.from = null;
                     this.pivotFrom = null;
                  }
               }
            }
         }
      }
   }

   private void watch() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != this.level) {
         this.level = minecraft.level;
         this.sleepers.clear();
         this.read.clear();
         this.eyes = null;
         this.pivot = null;
         this.from = null;
         this.pivotFrom = null;
      }

      if (this.level != null) {
         this.sleepers.keySet().removeIf(Entity::isRemoved);
         float partialTick = Motions.partialTick();

         for (AbstractClientPlayer player : this.level.players()) {
            boolean asleep = player.isSleeping();
            if (asleep == player.hasPose(Pose.SLEEPING)) {
               Beds.Sleeper sleeper = this.sleepers.computeIfAbsent(player, one -> new Beds.Sleeper(asleep));
               Direction head = asleep ? player.getBedOrientation() : null;
               boolean stands = !asleep
                  && !player.isPassenger()
                  && !player.isDeadOrDying()
                  && !player.isFallFlying()
                  && (player.hasPose(Pose.STANDING) || player.hasPose(Pose.CROUCHING));
               if (!stands && head == null) {
                  sleeper.asleep = asleep;
                  sleeper.way = asleep ? 1.0F : 0.0F;
                  sleeper.going = null;
                  sleeper.body = false;
                  sleeper.still = false;
                  sleeper.stand = null;
                  sleeper.bed = null;
               } else if (asleep) {
                  boolean now = !sleeper.asleep;
                  Vec3 stood = sleeper.stand;
                  sleeper.asleep = true;
                  sleeper.bed = player.position();
                  sleeper.head = head;
                  if (now) {
                     this.set(player, sleeper, stood, stood);
                  }
               } else {
                  boolean now = sleeper.asleep;
                  Vec3 slept = sleeper.bed;
                  sleeper.asleep = false;
                  if (now) {
                     sleeper.rose = player.position();
                     this.set(player, sleeper, slept, sleeper.rose);
                  }

                  sleeper.stand = player.getPosition(partialTick);
                  sleeper.standYaw = yaw(player, partialTick);
                  if (sleeper.going == null) {
                     sleeper.headYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot) - sleeper.standYaw);
                     sleeper.headPitch = player.getViewXRot(partialTick);
                  }
               }
            }
         }
      }
   }

   private void set(AbstractClientPlayer player, Beds.Sleeper sleeper, Vec3 before, Vec3 stood) {
      BedMotion motion = null;
      if (before != null && before.distanceToSqr(player.position()) < 16.0) {
         BlockPos bed = sleeper.bed == null ? player.blockPosition() : BlockPos.containing(sleeper.bed);
         BlockState state = this.level.getBlockState(bed);

         for (BiFunction<AbstractClientPlayer, BlockState, BedMotion> rule : this.rules) {
            motion = rule.apply(player, state);
            if (motion != null) {
               break;
            }
         }
      }

      if (sleeper.bed != null && stood != null) {
         Direction right = sleeper.head.getClockWise();
         Vec3 off = stood.subtract(sleeper.bed);
         sleeper.side = off.x * right.getStepX() + off.z * right.getStepZ() >= 0.0 ? right : right.getOpposite();
      }

      Minecraft minecraft = Minecraft.getInstance();
      boolean own = player == minecraft.player;
      boolean body = motion != null && motion.model() && (!motion.givesWay() || !OtherAnimations.takesFromBed(player));
      boolean view = motion != null && motion.view() && own && minecraft.getCameraEntity() == player && (!motion.givesWay() || !OtherAnimations.movesOwnView());
      sleeper.going = !body && !view ? null : motion;
      sleeper.body = body;
      sleeper.still = body;
      if (sleeper.going == null) {
         sleeper.way = sleeper.asleep ? 1.0F : 0.0F;
      }

      if (own) {
         this.from = null;
         this.pivotFrom = null;
         if (view) {
            Vec3 to = sleeper.asleep ? player.position().add(0.0, 0.5, 0.0) : player.getEyePosition();
            this.from = this.eyes != null && this.isClear(player, this.eyes.at(), to) ? this.eyes : null;
            this.pivotFrom = this.pivot != null && this.eyes == null ? this.pivot : null;
            if (this.from == null && this.pivotFrom == null) {
               sleeper.going = body ? motion : null;
               if (!body) {
                  sleeper.way = sleeper.asleep ? 1.0F : 0.0F;
               }
            }
         }
      }
   }

   private boolean isClear(AbstractClientPlayer player, Vec3 one, Vec3 other) {
      return one.distanceToSqr(other) < 16.0 && this.level.clip(new ClipContext(one, other, Block.VISUAL, Fluid.NONE, player)).getType() == Type.MISS;
   }

   private static float yaw(AbstractClientPlayer player, float partialTick) {
      return Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
   }

   private Beds.Sleeper own() {
      Minecraft minecraft = Minecraft.getInstance();
      Beds.Sleeper sleeper = minecraft.player != null && !this.sleepers.isEmpty() ? this.sleepers.get(minecraft.player) : null;
      return sleeper != null && sleeper.going != null && sleeper.bed != null && sleeper.stand != null ? sleeper : null;
   }

   private static float soft(float share) {
      float t = Clamp.clamp(share, 0.0F, 1.0F);
      return t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
   }

   private static float soft(float begin, float end, float share) {
      return soft((share - begin) / (end - begin));
   }

   private static float turn(float from, float to, float share) {
      return from + Mth.wrapDegrees(to - from) * share;
   }

   private static float bump(float share) {
      return Mth.sin(share * (float) Math.PI);
   }

   private static Beds.Frame frame(Beds.Sleeper sleeper, AbstractClientPlayer player, float partialTick) {
      float hip = 0.703125F * player.getScale();
      Vec3 at = player.getPosition(partialTick);
      Vec3 stand = (sleeper.asleep ? sleeper.stand : at).subtract(at).add(0.0, hip, 0.0);
      float standYaw = sleeper.asleep ? sleeper.standYaw : yaw(player, partialTick);
      double hips = player.getEyeHeight(Pose.STANDING) - 0.1F - hip;
      Vec3 bed = (sleeper.asleep ? at : sleeper.bed).subtract(at).subtract(Vec3.atLowerCornerOf(sleeper.head.getUnitVec3i()).scale(hips));
      float bedYaw = sleeper.head.getOpposite().toYRot();
      Vec3 edge = bed.add(Vec3.atLowerCornerOf(sleeper.side.getUnitVec3i()).scale(0.3F));
      float edgeYaw = sleeper.side.toYRot();
      float share = sleeper.way;
      Vec3 now;
      float yaw;
      float back;
      float legs;
      float legsHeld;
      float armsBack;
      float armsForward;
      float look;
      float headBack;
      if (sleeper.asleep) {
         float walk = soft(0.0F, 0.35F, share);
         float sit = soft(0.12F, 0.45F, share);
         float swing = soft(0.4F, 0.85F, share);
         float lie = soft(0.5F, 0.96F, share);
         Vec3 flat = lerpFlat(lerpFlat(stand, edge, walk), bed, swing);
         now = new Vec3(flat.x, Mth.lerp(sit, stand.y, edge.y), flat.z);
         yaw = turn(turn(standYaw, edgeYaw, walk), bedYaw, swing);
         back = lie - 0.2F * bump(sit) * (1.0F - lie);
         legs = (1.05F * sit + 0.5207964F * swing) * (1.0F - lie);
         legsHeld = soft(0.0F, 0.12F, share);
         armsBack = bump(lie);
         armsForward = bump(sit);
         look = soft(0.0F, 0.35F, share);
         headBack = Math.max(back, 0.0F) * 0.5F * (1.0F - soft(0.78F, 1.0F, share));
      } else {
         float progress = 1.0F - share;
         float rise = soft(0.0F, 0.4F, progress);
         float swing = soft(0.28F, 0.65F, progress);
         float up = soft(0.6F, 1.0F, progress);
         Vec3 flat = lerpFlat(lerpFlat(bed, edge, swing), stand, up);
         now = new Vec3(flat.x, Mth.lerp(up, edge.y, stand.y), flat.z);
         yaw = turn(turn(bedYaw, edgeYaw, swing), standYaw, up);
         back = 1.0F - rise - 0.38F * bump(up);
         legs = Mth.lerp(swing, (float) (Math.PI / 2), 1.05F) * (1.0F - up) * rise;
         legsHeld = 1.0F - soft(0.85F, 1.0F, progress);
         armsBack = 0.6F * bump(rise);
         armsForward = bump(up);
         look = up;
         headBack = 0.0F;
      }

      Matrix4f body = placed(now, yaw, back, hip);
      Matrix4f moved = new Matrix4f(body).mul((sleeper.asleep ? placed(bed, bedYaw, 1.0F, hip) : placed(stand, standYaw, 0.0F, hip)).invert());
      Matrix4f head = placed(now, yaw, headBack, hip);
      return new Beds.Frame(body, moved, head, legs, legsHeld, armsBack, armsForward, look);
   }

   private static Vec3 lerpFlat(Vec3 one, Vec3 other, float share) {
      return new Vec3(Mth.lerp(share, one.x, other.x), one.y, Mth.lerp(share, one.z, other.z));
   }

   private static Matrix4f placed(Vec3 hips, float yaw, float back, float hip) {
      return new Matrix4f()
         .translate((float)hips.x, (float)hips.y, (float)hips.z)
         .rotateY((180.0F - yaw) * (float) (Math.PI / 180.0))
         .rotateX(back * (float) (Math.PI / 2))
         .translate(0.0F, -hip, 0.0F);
   }

   public double[] pivot(Entity entity, Vec3 point, float yaw, float pitch, boolean detached) {
      if (!this.rules.isEmpty() && entity == Minecraft.getInstance().player) {
         this.watch();
         Beds.Sleeper sleeper = this.own();
         Beds.View moved = detached && this.pivotFrom != null && sleeper != null
            ? this.pivotFrom.to(new Beds.View(point, yaw, pitch), soft(sleeper.progress()))
            : null;
         if (detached) {
            this.eyes = null;
            this.from = null;
         } else {
            this.pivotFrom = null;
         }

         this.pivot = moved == null ? new Beds.View(point, yaw, pitch) : moved;
         return moved == null ? null : moved.values();
      } else {
         return null;
      }
   }

   public double[] view(Entity entity, Vec3 at, float yaw, float pitch, boolean detached) {
      if (!this.rules.isEmpty() && entity == Minecraft.getInstance().player && !detached) {
         Beds.Sleeper sleeper = this.own();
         Beds.View game = new Beds.View(at, yaw, pitch);
         if (this.from != null && sleeper != null) {
            AbstractClientPlayer player = (AbstractClientPlayer)entity;
            float partialTick = Motions.partialTick();
            float progress = sleeper.progress();
            Beds.View path = eyesOf(sleeper, player, partialTick);
            this.eyes = this.from.to(path, soft(progress / 0.3F)).to(game, soft(0.8F, 1.0F, progress));
            return this.eyes.values();
         } else {
            this.eyes = game;
            return null;
         }
      } else {
         return null;
      }
   }

   private static Beds.View eyesOf(Beds.Sleeper sleeper, AbstractClientPlayer player, float partialTick) {
      Beds.Frame frame = frame(sleeper, player, partialTick);
      Vector3f eye = frame.body().transformPosition(new Vector3f(0.0F, player.getEyeHeight(Pose.STANDING), 0.0F));
      Vector3f ahead = frame.head().transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
      float yaw = (float)(Mth.atan2(-ahead.x, ahead.z) * 180.0F / (float)Math.PI);
      float pitch = (float)(-Math.asin(Clamp.clamp(ahead.y, -1.0F, 1.0F)) * 180.0F / (float)Math.PI);
      if (sleeper.asleep) {
         yaw += sleeper.headYaw * (1.0F - frame.look());
         pitch += sleeper.headPitch * (1.0F - frame.look());
      } else {
         yaw += Mth.wrapDegrees(player.getViewYRot(partialTick) - yaw(player, partialTick)) * frame.look();
         pitch += player.getViewXRot(partialTick) * frame.look();
      }

      return new Beds.View(player.getPosition(partialTick).add(eye.x, eye.y, eye.z), yaw, pitch);
   }

   boolean hides(Entity entity) {
      Beds.Sleeper sleeper = this.from != null && entity == Minecraft.getInstance().player ? this.own() : null;
      return sleeper != null && sleeper.asleep && sleeper.way < 0.9F && !ShaderShadows.isDrawing();
   }

   void extracted(Entity entity, Object state) {
      if (!this.sleepers.isEmpty() && entity instanceof AbstractClientPlayer player && this.drawn(player) != null) {
         this.read.put(state, player);
      }
   }

   private Beds.Sleeper drawn(AbstractClientPlayer player) {
      Beds.Sleeper sleeper = this.sleepers.get(player);
      boolean asleep = player.hasPose(Pose.SLEEPING);
      return sleeper != null
            && sleeper.going != null
            && sleeper.body
            && sleeper.asleep == asleep
            && !PlayingMotion.firstPerson(player)
            && sleeper.bed != null
            && sleeper.stand != null
         ? sleeper
         : null;
   }

   boolean stills(Entity entity) {
      Beds.Sleeper sleeper = this.sleepers.isEmpty() ? null : this.sleepers.get(entity);
      return sleeper != null && sleeper.still;
   }

   public void lay(Object state, PoseStack pose) {
      AbstractClientPlayer player = this.read.isEmpty() ? null : this.read.get(state);
      Beds.Sleeper sleeper = player == null ? null : this.drawn(player);
      if (sleeper != null) {
         pose.mulPose(frame(sleeper, player, Motions.partialTick()).moved());
      }
   }

   void pose(HumanoidModel<?> model, Object state) {
      AbstractClientPlayer player = this.read.isEmpty() ? null : this.read.get(state);
      Beds.Sleeper sleeper = player == null ? null : this.drawn(player);
      if (sleeper != null) {
         Beds.Frame frame = frame(sleeper, player, Motions.partialTick());
         if (sleeper.asleep) {
            model.head.xRot = Mth.lerp(frame.look(), sleeper.headPitch * (float) (Math.PI / 180.0), model.head.xRot);
            model.head.yRot = Mth.lerp(frame.look(), sleeper.headYaw * (float) (Math.PI / 180.0), model.head.yRot);
         }

         fold(model.rightLeg, frame.legs(), frame.legsHeld(), 1.0F);
         fold(model.leftLeg, frame.legs(), frame.legsHeld(), -1.0F);
         model.rightArm.xRot = model.rightArm.xRot + (0.6F * frame.armsBack() - 0.4F * frame.armsForward());
         model.leftArm.xRot = model.leftArm.xRot + (0.6F * frame.armsBack() - 0.4F * frame.armsForward());
         model.rightArm.zRot = model.rightArm.zRot + 0.16F * frame.armsBack();
         model.leftArm.zRot = model.leftArm.zRot - 0.16F * frame.armsBack();
      }
   }

   private static void fold(ModelPart leg, float forward, float held, float side) {
      leg.xRot = Mth.lerp(held, leg.xRot, -forward);
      leg.yRot = Mth.lerp(held, leg.yRot, 0.0F);
      leg.zRot = Mth.lerp(held, leg.zRot, side * 0.05F * Math.min(forward, 1.0F));
   }

   private record Frame(Matrix4f body, Matrix4f moved, Matrix4f head, float legs, float legsHeld, float armsBack, float armsForward, float look) {
   }

   private static final class Sleeper {
      boolean asleep;
      Vec3 stand;
      float standYaw;
      float headYaw;
      float headPitch;
      Vec3 bed;
      Direction head = Direction.NORTH;
      Direction side = Direction.EAST;
      Vec3 rose;
      float way;
      BedMotion going;
      boolean body;
      boolean still;

      Sleeper(boolean asleep) {
         this.asleep = asleep;
         this.way = asleep ? 1.0F : 0.0F;
      }

      float progress() {
         return this.asleep ? this.way : 1.0F - this.way;
      }
   }

   private record View(Vec3 at, float yaw, float pitch) {
      Beds.View to(Beds.View other, float share) {
         return new Beds.View(this.at.lerp(other.at, share), this.yaw + Mth.wrapDegrees(other.yaw - this.yaw) * share, Mth.lerp(share, this.pitch, other.pitch));
      }

      double[] values() {
         return new double[]{this.pitch, this.yaw, this.at.x, this.at.y, this.at.z};
      }
   }
}
