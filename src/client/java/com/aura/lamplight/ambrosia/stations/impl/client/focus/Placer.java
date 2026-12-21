package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.aura.lamplight.ambrosia.stations.api.scene.PlaceSurface;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingPhysics;
import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Easing;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Spring;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.PlacedItem;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.PlacedPhysics;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.PlacedShape;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.Placing;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class Placer {
   private static final float FALL = 3.0F;
   private static final float BESIDE = 0.1F;
   private static final long PUT_DOWN_MILLIS = 500L;
   private static final float SWING_GRAVITY = 240.0F;
   private static final float SWING_GIVE = 2.0F;
   private static final float SWING_DAMPING = 0.18F;
   private static final float SWING_STILL = 6.0F;
   private static final float SWING_SETTLE = 0.15F;
   private static final float SWING_STEP = 0.004166667F;
   private static final float RELEASE_TILT = 0.6F;
   private static final float HOP_ARC = 1.5F;
   private static final float SWING_BOUNCE = 0.35F;
   private final Quaternionf turn = new Quaternionf();
   private float scale = 1.0F;
   private Item held;
   private ItemPose preview;
   private ItemPose letGo;
   private FocusInput.StationRay aimedRay;
   private final Spring glide = new Spring(0.07F);
   private PlaceSurface handSurface;
   private float base;
   private float climbed;
   private boolean gliding;
   private final Vector2f swingAngle = new Vector2f();
   private final Vector2f swingSpeed = new Vector2f();
   private final Vector3f handSpeed = new Vector3f();
   private float calm;
   private Quaternionf hang = new Quaternionf();
   private final Vector3f drawn = new Vector3f();
   private final Vector3f hopFrom = new Vector3f();
   private final Vector3f hopAt = new Vector3f();
   private float hopLeft = -1.0F;
   private final Vector3f nudge = new Vector3f();
   private ItemStack putDown;
   private long putDownUntil;
   private int refused = -1;
   private boolean refusing;
   private PlacedShape heldShape;
   private PlaceSurface restSurface;
   private ItemPose takenFrom;
   private PlaceSurface takenSurface;
   private double takenX;
   private double takenY;
   private final Vector3f gripOffset = new Vector3f();
   private boolean mayPutBack;
   private double mouseX;
   private double mouseY;
   private float[] stackSpot = new float[2];
   private static final float LEVEL = 10.0F;

   private void refuse(ClientStation station, int slot) {
      if (slot >= 0 && slot != this.refused && slot < station.scene().placedNodes().size()) {
         station.scene().placedNodes().get(slot).placed().nod();
      }

      this.refused = slot;
      this.refusing = true;
   }

   static PlacingOptions options(ClientStation station) {
      return station != null && station.scene() != null ? station.scene().definition().placing().orElse(null) : null;
   }

   ItemPose preview() {
      return this.preview;
   }

   void reset() {
      this.restSurface = null;
      this.turn.identity();
      this.scale = 1.0F;
      this.held = null;
      this.preview = null;
      this.aimedRay = null;
      this.handSurface = null;
      this.gliding = false;
      this.putDown = null;
      this.hopLeft = -1.0F;
      this.takenFrom = null;
   }

   Vector3fc hopPosition() {
      return this.gliding && this.hopLeft >= 0.0F ? this.hopAt : null;
   }

   void adopt(ClientStation station, ItemStack stack, int slot, ItemPose pose, FocusInput.StationRay ray, double x, double y) {
      this.turn.set(pose.rotation());
      this.scale = pose.wanted();
      this.held = stack.getItem();
      this.takenFrom = null;
      PlacingOptions options = options(station);
      PlaceSurface surface = options != null && station.scene() != null ? station.scene().surfaceOf(options, pose) : null;
      this.restSurface = surface;
      Placing.Aim aim = surface == null ? null : Placing.aimOn(options, surface, ray.origin(), ray.direction(), station.scene());
      if (aim != null) {
         this.takenFrom = pose;
         this.takenSurface = surface;
         this.takenX = x;
         this.takenY = y;
         this.gripOffset.set(pose.x() - aim.x(), 0.0F, pose.z() - aim.z());
         this.mayPutBack = station.scene().placedNodes().stream().map(node -> node.placed().pose()).noneMatch(other -> other != null && other.on() == slot);
      }
   }

   private float grip(PlacingOptions options) {
      if (this.takenFrom == null) {
         return 0.0F;
      }

      float share = Placing.gripShare(Math.hypot(this.mouseX - this.takenX, this.mouseY - this.takenY), options.handling().gripBlend());
      if (share <= 0.0F) {
         this.takenFrom = null;
      }

      return share;
   }

   private float[] gripped(PlacingOptions options, PlaceSurface surface, float x, float z) {
      float share = surface == this.takenSurface ? this.grip(options) : 0.0F;
      return new float[]{x + this.gripOffset.x * share, z + this.gripOffset.z * share};
   }

   private ItemPose putBack(ClientStation station, PlacingOptions options, PlacedShape shape) {
      ItemPose at = this.takenFrom;
      if (!new Quaternionf(at.rotation()).equals(this.turn, 1.0E-5F) || Math.abs(at.wanted() - this.scale) > 1.0E-5F) {
         at = Placing.standing(options, shape, this.takenSurface, at.x(), at.y(), at.z(), this.turn, this.scale, at.on());
      }

      PlacedPhysics physics = station.scene().physics();
      if (physics != null && !options.physics().isEmpty()) {
         physics.carry(ItemStack.EMPTY, null, null, null);
         this.handSurface = null;
         this.hopLeft = -1.0F;
         this.glide.snap(new Vector3f(at.x(), 0.0F, at.z()));
         this.letGo = at;
         this.gliding = true;
         return new ItemPose(at.x(), at.y(), at.z(), at.lift() + options.physics().get().hover(), at.rotation(), at.scale(), at.on(), at.wanted());
      } else {
         return at;
      }
   }

   ItemPose landing() {
      return this.gliding && this.preview != null ? this.letGo : null;
   }

   boolean glides() {
      return this.gliding;
   }

   void update(ClientStation station, FocusInput.StationRay ray, double x, double y, ItemStack carried, boolean overWorld, boolean frozen, float dt) {
      this.mouseX = x;
      this.mouseY = y;
      this.gliding = false;
      this.refusing = false;
      this.preview = this.aim(station, ray, carried, overWorld, frozen, dt);
      if (!this.refusing) {
         this.refused = -1;
      }

      PlacedPhysics physics = station.scene() == null ? null : station.scene().physics();
      if (!this.gliding) {
         this.handSurface = null;
         if (physics != null) {
            physics.carry(ItemStack.EMPTY, null, null, null);
         }
      }
   }

   private ItemPose aim(ClientStation station, FocusInput.StationRay ray, ItemStack carried, boolean overWorld, boolean frozen, float dt) {
      PlacingOptions options = options(station);
      if (options != null && !carried.isEmpty() && overWorld && station.scene().isPlacingVisible() && station.scene().isPlacingReachable()) {
         if (carried == this.putDown && Util.getMillis() < this.putDownUntil) {
            return null;
         }

         if (carried.getItem() != this.held) {
            this.turn.identity();
            this.scale = 1.0F;
            this.held = carried.getItem();
            this.takenFrom = null;
            this.restSurface = null;
         }

         if (freeSlot(station, options, carried) == null) {
            return null;
         }

         if (!frozen || this.aimedRay == null) {
            this.aimedRay = ray;
         }

         PlacedShape shape = PlacedShape.of(carried, Minecraft.getInstance().level, options.blockModels(), options.framePose());
         this.heldShape = shape;
         if (this.takenFrom != null && this.mayPutBack && Math.hypot(this.mouseX - this.takenX, this.mouseY - this.takenY) < 3.0) {
            return this.putBack(station, options, shape);
         }

         PlacedPhysics physics = station.scene().physics();
         if (physics != null && options.physics().isPresent()) {
            return this.inHand(station, options, options.physics().get(), physics, shape, carried, dt);
         }

         ItemPose pose = options.stacking() ? this.onAnItem(station, options, shape, this.aimedRay) : null;
         if (pose == null) {
            Placing.Aim aim = Placing.aim(options, this.aimedRay.origin(), this.aimedRay.direction(), station.scene());
            if (aim != null) {
               this.rebase(aim.surface(), shape);
               float[] at = this.gripped(options, aim.surface(), aim.x(), aim.z());
               pose = Placing.standing(options, shape, aim.surface(), at[0], aim.surface().height(), at[1], this.turn, this.scale, -1);
            }
         }

         return pose;
      } else {
         return null;
      }
   }

   private ItemPose inHand(
      ClientStation station, PlacingOptions options, PlacingPhysics feel, PlacedPhysics physics, PlacedShape shape, ItemStack carried, float dt
   ) {
      PlaceSurface surface = null;
      float x = 0.0F;
      float z = 0.0F;
      ItemPose below = null;
      int belowSlot = -1;
      int top = options.stacking() ? this.support(station, options, shape) : -1;
      Quaternionf handTurn = null;
      if (top >= 0) {
         ItemPose under = station.scene().placedNodes().get(top).placed().pose();
         surface = station.scene().surfaceOf(options, under);
         if (surface != null) {
            this.rebase(surface, shape);
         }

         x = this.stackSpot[0];
         z = this.stackSpot[1];
         if (surface != null) {
            below = under;
            belowSlot = top;
            Quaternionf square = this.aligned(options, shape, station.scene().placedNodes().get(top).placed());
            if (square != null) {
               handTurn = new Quaternionf(this.turn);
               this.turn.set(square);
            }
         }
      }

      if (surface == null) {
         Placing.Aim aim = Placing.aim(options, this.aimedRay.origin(), this.aimedRay.direction(), station.scene());
         if (aim == null) {
            return null;
         }

         surface = aim.surface();
         this.rebase(surface, shape);
         float[] at = this.gripped(options, surface, aim.x(), aim.z());
         x = at[0];
         z = at[1];
      }

      ItemPose wanted = below == null ? null : exactly(Placing.standing(options, shape, surface, x, below.top(), z, this.turn, this.scale, -1), x, z);
      if (wanted != null && wanted.scale() < Placing.stackFloor(options, this.scale) - 1.0E-4F) {
         this.refuse(station, belowSlot);
         wanted = null;
         below = null;
         if (handTurn != null) {
            this.turn.set(handTurn);
            handTurn = null;
         }
      }

      boolean stacked = wanted != null;
      if (wanted == null) {
         wanted = Placing.standing(options, shape, surface, x, surface.height(), z, this.turn, this.scale, -1);
      }

      Vector3f target = new Vector3f(wanted.x(), 0.0F, wanted.z());
      Vector3f extents = shape.extents(this.turn, options.itemSize() * wanted.scale());
      float ceiling = surface.height() + surface.liftRoom() - extents.y * 2.0F;
      boolean pushes = feel.handPushes();
      if (!pushes && !stacked) {
         PlacedPhysics.Ground under = physics.groundUnder(surface, target.x - extents.x, target.x + extents.x, target.z - extents.z, target.z + extents.z);
         float low = under.top() + feel.hover() <= ceiling ? under.top() : surface.height();
         float least = Placing.leastHalf(options, shape);
         target.set(physics.clearSpot(surface, target, Math.max(extents.x, least), Math.max(extents.z, least), low, low + extents.y * 2.0F));
      }

      int index = options.surfaces().indexOf(surface);
      boolean arrived = this.handSurface == null;
      boolean changed = this.handSurface != null && this.handSurface != surface;
      if (changed && feel.hopTime() > 0.0F) {
         this.hopFrom.set(this.drawn);
         this.hopLeft = feel.hopTime();
      }

      if (arrived || changed || feel.carryLag() <= 0.0F) {
         this.glide.snap(target);
         if (arrived || changed) {
            this.base = surface.height();
            this.handSpeed.zero();
         }
      }

      this.handSurface = surface;
      this.glide.setHalfLife(feel.carryLag());
      Vector3fc at = this.glide.update(target, dt);
      if (arrived) {
         this.swingAngle.zero();
         this.swingSpeed.zero();
         this.handSpeed.set(this.glide.velocity());
      }

      float reach = pushes ? feel.reach() : -Math.min(0.1F, 0.5F * Math.min(extents.x, extents.z));
      PlacedPhysics.Ground ground = stacked
         ? new PlacedPhysics.Ground(below.top(), belowSlot)
         : physics.groundUnder(surface, at.x() - extents.x - reach, at.x() + extents.x + reach, at.z() - extents.z - reach, at.z() + extents.z + reach);
      this.base = Easing.approach(this.base, surface.height(), 0.04F, dt);
      float rise = !stacked && !(ground.top() + feel.hover() <= ceiling) ? 0.0F : ground.top() - surface.height();
      this.climbed = arrived || changed
         ? rise
         : (rise > this.climbed ? Math.min(rise, this.climbed + feel.climb() * dt) : Math.max(rise, this.climbed - feel.climb() * 3.0F * dt));
      float bottom = Math.max(this.base, Math.min(this.base + this.climbed + feel.hover(), ceiling));
      int on = stacked ? belowSlot : (ground.index() >= 0 && rise > 0.0F && this.climbed >= rise - 0.05F ? ground.index() : -1);
      float y = on >= 0 ? ground.top() : surface.height();
      if (stacked) {
         bottom = Math.max(bottom, y);
      }

      this.hang = feel.swing() ? this.swung(feel, dt, extents.y) : new Quaternionf();
      Vector3f middle = new Quaternionf(this.hang).transform(new Vector3f(0.0F, -extents.y, 0.0F)).add(at.x(), bottom + extents.y * 2.0F, at.z());
      Quaternionf rotation = new Quaternionf(this.hang).mul(this.turn).normalize();
      if (feel.swing()) {
         this.keepSwingInside(surface, shape.extents(rotation, options.itemSize() * wanted.scale()), middle);
      }

      Vector3f stuck = physics.handStuck();
      if (pushes && stuck.lengthSquared() > 1.0E-6F) {
         this.nudge.add(stuck.x, 0.0F, stuck.z);
      } else {
         this.nudge.mul((float)Math.pow(0.5, dt / 0.08));
      }

      if (arrived || changed || !pushes) {
         this.nudge.zero();
      }

      middle.add(this.nudge.x, 0.0F, this.nudge.z);
      ItemPose pose = new ItemPose(middle.x, y, middle.z, Math.max(0.0F, middle.y - y), rotation, wanted.scale(), on, this.scale);
      this.letGo = this.released(options, feel, shape, at, bottom, y, wanted.scale(), on);
      if (handTurn != null) {
         this.turn.set(handTurn);
      }

      Vector3f here = new Vector3f(middle);
      Matrix4f move = station.scene().surfaceMove(index);
      if (move != null) {
         move.transformPosition(here);
      }

      if (this.hopLeft >= 0.0F) {
         this.hopLeft -= dt;
         float u = Clamp.clamp(1.0F - this.hopLeft / feel.hopTime(), 0.0F, 1.0F);
         float eased = u * u * (3.0F - 2.0F * u);
         this.hopAt.set(this.hopFrom).lerp(here, eased).add(0.0F, 1.5F * Mth.sin(u * (float) Math.PI), 0.0F);
         this.drawn.set(this.hopAt);
         if (u >= 1.0F) {
            this.hopLeft = -1.0F;
         }

         physics.carry(ItemStack.EMPTY, null, null, null);
      } else {
         this.drawn.set(here);
         physics.carry(pushes ? carried : ItemStack.EMPTY, shape.solid(), pose, surface);
      }

      this.gliding = true;
      return pose;
   }

   private ItemPose released(PlacingOptions options, PlacingPhysics feel, PlacedShape shape, Vector3fc grip, float bottom, float y, float size, int on) {
      Quaternionf tilt = new Quaternionf(this.hang);
      float angle = 2.0F * (float)Math.acos(Math.min(1.0F, Math.abs(tilt.w())));
      boolean flat = feel.uprightFlat() && shape.isFlat();
      if (!flat && angle > 1.0E-4F) {
         Vector3f upright = shape.extents(this.turn, options.itemSize() * size);
         float tipping = (float)Math.atan2(Math.min(upright.x, upright.z), Math.max(0.001F, upright.y));
         float most = 0.6F * tipping;
         if (angle > most) {
            tilt = new Quaternionf().slerp(tilt, most / angle);
         }
      }

      Quaternionf rotation = tilt.mul(this.turn).normalize();
      float half = Math.max(shape.extents(rotation, options.itemSize() * size).y, Placing.leastHalf(options, shape));
      return new ItemPose(grip.x(), y, grip.z(), Math.max(0.0F, bottom - y + half), rotation, size, on, this.scale);
   }

   private Quaternionf swung(PlacingPhysics feel, float dt, float halfHeight) {
      Vector3fc speed = this.glide.velocity();
      float ax = dt > 0.0F ? (speed.x() - this.handSpeed.x) / dt : 0.0F;
      float az = dt > 0.0F ? (speed.z() - this.handSpeed.z) / dt : 0.0F;
      this.handSpeed.set(speed);
      float length = halfHeight + 2.0F;
      float stiffness = 240.0F / length;
      float omega = (float)Math.sqrt(stiffness);
      boolean still = Math.sqrt(speed.x() * speed.x() + speed.z() * speed.z()) < 6.0;
      this.calm = Clamp.clamp(this.calm + (still ? dt : -dt) / 0.15F, 0.0F, 1.0F);
      float calmRatio = Math.min(1.0F, 3.0F / (omega * feel.swingCalm()));
      float damping = 2.0F * Mth.lerp(this.calm, 0.18F, Math.max(0.18F, calmRatio)) * omega;
      int steps = Math.max(1, (int)Math.ceil(dt / 0.004166667F));
      float h = dt / steps;

      for (int i = 0; i < steps; i++) {
         this.swingSpeed.x = this.swingSpeed.x + (-stiffness * this.swingAngle.x - damping * this.swingSpeed.x - ax / length) * h;
         this.swingSpeed.y = this.swingSpeed.y + (-stiffness * this.swingAngle.y - damping * this.swingSpeed.y - az / length) * h;
         this.swingAngle.x = this.swingAngle.x + this.swingSpeed.x * h;
         this.swingAngle.y = this.swingAngle.y + this.swingSpeed.y * h;
      }

      float angle = this.swingAngle.length();
      float widest = (float)Math.toRadians(feel.swingAngle());
      if (angle > widest) {
         this.swingAngle.mul(widest / angle);
         angle = widest;
      }

      return angle < 1.0E-5F ? new Quaternionf() : new Quaternionf().fromAxisAngleRad(-this.swingAngle.y / angle, 0.0F, this.swingAngle.x / angle, angle);
   }

   private void keepSwingInside(PlaceSurface surface, Vector3f extents, Vector3f middle) {
      float lowX = surface.from().x() + extents.x;
      float highX = surface.to().x() - extents.x;
      float lowZ = surface.from().y() + extents.z;
      float highZ = surface.to().y() - extents.z;
      if (middle.x > highX && this.swingSpeed.x > 0.0F || middle.x < lowX && this.swingSpeed.x < 0.0F) {
         this.swingSpeed.x *= -0.35F;
      }

      if (middle.z > highZ && this.swingSpeed.y > 0.0F || middle.z < lowZ && this.swingSpeed.y < 0.0F) {
         this.swingSpeed.y *= -0.35F;
      }

      middle.x = lowX > highX ? (surface.from().x() + surface.to().x()) / 2.0F : Clamp.clamp(middle.x, lowX, highX);
      middle.z = lowZ > highZ ? (surface.from().y() + surface.to().y()) / 2.0F : Clamp.clamp(middle.z, lowZ, highZ);
   }

   private int support(ClientStation station, PlacingOptions options, PlacedShape shape) {
      SceneInstance.Hit hit = station.scene().pick(this.aimedRay.origin(), this.aimedRay.direction(), node -> node.placed() != null);
      ItemPose pointed = hit == null ? null : hit.node().placed().pose();
      if (pointed == null) {
         return -1;
      }

      List<NodeInstance> nodes = station.scene().placedNodes();
      int start = hit.node().placed().slot().index();
      Vector3f extents = shape.extents(this.turn, options.itemSize() * this.scale);
      IntFunction<float[]> boxes = i -> {
         PlacedItem item = nodes.get(i).placed();
         return item.pose() != null && item.shape() != null ? Placing.boxOf(options, item.shape(), item.pose(), 0.0F) : null;
      };
      IntFunction<float[]> spot = i -> this.aimOnTop(station, options, nodes.get(i).placed().pose(), boxes.apply(i), extents);
      int top = Placing.topOfPile(start, nodes.size(), i -> nodes.get(i).placed().pose(), boxes, spot, extents.x, extents.z);
      boolean pile = top != start || pointed.on() >= 0;
      if (!pile && !Placing.isOnTop(options, pointed, hit.point().y)) {
         return -1;
      }

      this.stackSpot = spot.apply(top);
      return top;
   }

   private float[] aimOnTop(ClientStation station, PlacingOptions options, ItemPose support, float[] box, Vector3f extents) {
      Vector3f origin = new Vector3f(this.aimedRay.origin());
      Vector3f direction = new Vector3f(this.aimedRay.direction());
      Matrix4f move = station.scene().surfaceMoveOf(options, support);
      if (move != null) {
         Matrix4f back = new Matrix4f(move).invert();
         back.transformPosition(origin);
         back.transformDirection(direction);
      }

      float x = support.x();
      float z = support.z();
      float t = Math.abs(direction.y) < 1.0E-6F ? -1.0F : (support.top() - origin.y) / direction.y;
      if (t > 0.0F) {
         x = origin.x + direction.x * t;
         z = origin.z + direction.z * t;
      }

      PlacingOptions.Handling handling = options.handling();
      return Placing.onTopOf(x, z, box, extents.x, extents.z, handling.stackSnap(), handling.stackEdge());
   }

   private static ItemPose exactly(ItemPose pose, float x, float z) {
      return new ItemPose(x, pose.y(), z, pose.lift(), pose.rotation(), pose.scale(), pose.on(), pose.wanted());
   }

   private Quaternionf aligned(PlacingOptions options, PlacedShape shape, PlacedItem below) {
      float most = options.handling().stackAlign();
      ItemPose under = below.pose();
      if (!(most <= 0.0F)
         && under != null
         && below.shape() != null
         && shape.isFlat()
         && below.shape().isFlat()
         && lying(shape, this.turn, 10.0F)
         && lying(below.shape(), under.rotation(), 10.0F)) {
         float difference = yaw(below.shape(), under.rotation()) - yaw(shape, this.turn);
         float quarter = (float) (Math.PI / 2);
         float off = difference - quarter * Math.round(difference / quarter);
         return Math.abs(off) > Math.toRadians(most) ? null : new Quaternionf().rotateY(-off).mul(this.turn).normalize();
      } else {
         return null;
      }
   }

   private static boolean lying(PlacedShape shape, Quaternionfc rotation, float degrees) {
      Vector3f thin = new Quaternionf(rotation).transform(axis(shape, true));
      return Math.abs(thin.y) >= Math.cos(Math.toRadians(degrees));
   }

   private static float yaw(PlacedShape shape, Quaternionfc rotation) {
      Vector3f broad = new Quaternionf(rotation).transform(axis(shape, false));
      return (float)Math.atan2(broad.z, broad.x);
   }

   private static Vector3f axis(PlacedShape shape, boolean thin) {
      Vector3fc half = shape.half();
      int thinnest = half.x() <= half.y() && half.x() <= half.z() ? 0 : (half.y() <= half.z() ? 1 : 2);
      int side = thin ? thinnest : (thinnest == 0 ? 1 : 0);
      return new Vector3f(side == 0 ? 1.0F : 0.0F, side == 1 ? 1.0F : 0.0F, side == 2 ? 1.0F : 0.0F);
   }

   private ItemPose onAnItem(ClientStation station, PlacingOptions options, PlacedShape shape, FocusInput.StationRay ray) {
      int top = this.support(station, options, shape);
      ItemPose below = top < 0 ? null : station.scene().placedNodes().get(top).placed().pose();
      if (below == null) {
         return null;
      } else {
         PlaceSurface surface = station.scene().surfaceOf(options, below);
         if (surface == null) {
            return null;
         } else {
            this.rebase(surface, shape);
            float room = surface.height() + surface.clearance() - below.top();
            if (Placing.fittingScale(options, shape, this.turn, this.scale, room) < Placing.stackFloor(options, this.scale) - 1.0E-4F) {
               this.refuse(station, top);
               return null;
            } else {
               Quaternionf square = this.aligned(options, shape, station.scene().placedNodes().get(top).placed());
               return exactly(
                  Placing.standing(
                     options, shape, surface, this.stackSpot[0], below.top(), this.stackSpot[1], square != null ? square : this.turn, this.scale, top
                  ),
                  this.stackSpot[0],
                  this.stackSpot[1]
               );
            }
         }
      }
   }

   private static SlotRef freeSlot(ClientStation station, PlacingOptions options, ItemStack stack) {
      StationSchema.SlotGroup group = station.type().schema().slotGroups().get(options.group());
      if (group != null && group.rules().accepts().test(stack)) {
         for (int i = 0; i < group.size(); i++) {
            if (station.state().getItem(group.ref(i)).isEmpty() && station.state().storageAccepts(group.ref(i), stack)) {
               return group.ref(i);
            }
         }

         return null;
      } else {
         return null;
      }
   }

   boolean place(ClientStation station, ItemStack carried) {
      return this.place(station, carried, 0);
   }

   boolean place(ClientStation station, ItemStack carried, int count) {
      SlotRef slot = this.preview == null ? null : freeSlot(station, options(station), carried);
      ItemPose pose = this.gliding && this.letGo != null ? this.letGo : this.preview;
      PlacedPhysics physics = station.scene().physics();
      if (physics != null && slot != null && this.gliding) {
         Vector3fc speed = this.glide.velocity();
         physics.toss(slot.index(), speed.x(), speed.z());
      }

      if (slot != null && station.perform(new StationAction.Place(slot, pose, count))) {
         this.putDown = carried;
         this.putDownUntil = Util.getMillis() + 500L;
         this.preview = null;
         this.gliding = false;
         this.handSurface = null;
         if (station.scene().physics() != null) {
            station.scene().physics().carry(ItemStack.EMPTY, null, null, null);
         }

         return true;
      } else {
         return false;
      }
   }

   private Quaternionf notched(PlacingOptions options, PlacedShape shape, Quaternionfc rotation, double amount, boolean tilt, Vector3fc right) {
      if (tilt && twoPoses(options, shape)) {
         return flipped(shape, rotation);
      }

      float angle = (float)Math.toRadians(options.turnStep()) * (float)Math.signum(amount);
      Quaternionf step = tilt ? new Quaternionf().rotateAxis(angle, right.x(), right.y(), right.z()) : new Quaternionf().rotateY(angle);
      return step.mul(rotation).normalize();
   }

   private static float grown(PlacingOptions options, float value, double amount) {
      float next = value + options.scaleStep() * (float)Math.signum(amount);
      return Clamp.clamp(Math.round(next / options.scaleStep()) * options.scaleStep(), options.scaleRange()[0], options.scaleRange()[1]);
   }

   void scrollCarried(PlacingOptions options, double amount, boolean tilt, boolean size, Vector3fc right) {
      if (size) {
         this.scale = grown(options, this.scale, amount);
      } else {
         this.turn.set(this.notched(options, this.heldShape, this.turn, amount, tilt, right));
      }
   }

   void settleCarried(PlacingOptions options) {
      if (twoPoses(options, this.heldShape)) {
         this.turn.set(settled(this.heldShape, this.turn));
      }

      this.turn.set(detented(options, this.turn));
   }

   private static Quaternionf detented(PlacingOptions options, Quaternionfc rotation) {
      return Placing.detent(rotation, options.handling().turnDetents(), options.handling().turnDetent());
   }

   private void rebase(PlaceSurface surface, PlacedShape shape) {
      if (surface != this.restSurface && shape != null && shape.isFlat()) {
         boolean lay = surface.flatLies();
         boolean laid = this.restSurface != null && this.restSurface.flatLies();
         if (lay != laid && lying(shape, this.turn, 45.0F) == laid) {
            this.turn.set(flatPose(yawOf(this.turn), lay));
         }

         this.restSurface = surface;
      } else {
         this.restSurface = surface;
      }
   }

   private static boolean twoPoses(PlacingOptions options, PlacedShape shape) {
      return shape != null && shape.isFlat() && options.physics().map(physics -> physics.flatPoses() == PlacingPhysics.FlatPoses.TWO).orElse(false);
   }

   private static float yawOf(Quaternionfc rotation) {
      Vector3f side = new Quaternionf(rotation).transform(new Vector3f(1.0F, 0.0F, 0.0F));
      return (float)Math.atan2(-side.z, side.x);
   }

   private static Quaternionf flatPose(float yaw, boolean lying) {
      Quaternionf pose = new Quaternionf().rotateY(yaw);
      return lying ? pose.rotateX((float) (Math.PI / 2)) : pose;
   }

   private static Quaternionf flipped(PlacedShape shape, Quaternionfc rotation) {
      return flatPose(yawOf(rotation), !lying(shape, rotation, 45.0F));
   }

   private static Quaternionf settled(PlacedShape shape, Quaternionfc rotation) {
      return flatPose(yawOf(rotation), lying(shape, rotation, 45.0F));
   }

   void scrollPlaced(ClientStation station, NodeInstance node, double amount, boolean tilt, boolean size, Vector3fc right) {
      PlacingOptions options = options(station);
      ItemPose pose = node.placed().pose();
      if (pose != null) {
         Quaternionfc rotation = (Quaternionfc)(size ? pose.rotation() : this.notched(options, node.placed().shape(), pose.rotation(), amount, tilt, right));
         apply(station, node.placed(), rotation, size ? grown(options, pose.scale(), amount) : pose.scale(), true);
      }
   }

   void dragCarried(PlacingOptions options, float dx, float dy, Vector3fc right) {
      this.turn.set(dragged(options, this.turn, dx, dy, right));
   }

   void dragPlaced(ClientStation station, NodeInstance node, float dx, float dy, Vector3fc right, boolean send) {
      ItemPose pose = node.placed().pose();
      if (pose != null) {
         apply(station, node.placed(), dragged(options(station), pose.rotation(), dx, dy, right), pose.scale(), send);
      }
   }

   void commit(ClientStation station, NodeInstance node) {
      ItemPose pose = node.placed().pose();
      if (pose != null) {
         Quaternionfc rotation = (Quaternionfc)(twoPoses(options(station), node.placed().shape())
            ? settled(node.placed().shape(), pose.rotation())
            : pose.rotation());
         apply(station, node.placed(), detented(options(station), rotation), pose.scale(), true);
      }
   }

   private static Quaternionf dragged(PlacingOptions options, Quaternionfc rotation, float dx, float dy, Vector3fc right) {
      float power = options.physics().map(PlacingPhysics::turnPower).orElse(1.0F);
      float speed = (float)Math.toRadians(options.turnSpeed() * power);
      return new Quaternionf().rotateY(dx * speed).rotateAxis(dy * speed, right.x(), right.y(), right.z()).mul(rotation).normalize();
   }

   private static void apply(ClientStation station, PlacedItem item, Quaternionfc rotation, float scale, boolean send) {
      PlacingOptions options = item.options();
      ItemPose before = item.pose();
      PlaceSurface surface = station.scene() != null ? station.scene().surfaceOf(options, before) : Placing.surfaceOf(options, before);
      ItemPose after = surface != null
         ? Placing.standing(options, item.shape(), surface, before.x(), before.y(), before.z(), rotation, scale, before.on())
         : new ItemPose(before.x(), before.y(), before.z(), item.shape().extents(rotation, options.itemSize() * scale).y, rotation, scale, before.on());
      if (Math.abs(scale - before.scale()) < 1.0E-5F) {
         after = after.wanting(before.wanted());
      }

      set(station, item.slot(), after, send);
      PlacedPhysics physics = station.scene() == null ? null : station.scene().physics();
      if (physics == null || !physics.pileRides() || !physics.holds(item.slot().index())) {
         Quaternionf twist = new Quaternionf();
         if (physics != null && physics.pileRides()) {
            Quaternionf change = new Quaternionf(after.rotation()).mul(new Quaternionf(before.rotation()).conjugate());
            twist.set(0.0F, change.y(), 0.0F, change.w());
            if (twist.lengthSquared() < 1.0E-8F) {
               twist.identity();
            }

            twist.normalize();
         }

         carryAbove(station, options, item.slot(), after.top() - before.top(), before.x(), before.z(), twist, send);
      }
   }

   private static void carryAbove(
      ClientStation station, PlacingOptions options, SlotRef below, float pixels, float pivotX, float pivotZ, Quaternionfc twist, boolean send
   ) {
      boolean turns = Math.abs(twist.y()) > 1.0E-6F;
      if (!(Math.abs(pixels) < 1.0E-4F) || turns) {
         StationSchema.SlotGroup group = station.type().schema().slotGroups().get(below.group());

         for (int i = 0; i < group.size(); i++) {
            ItemPose pose = station.state().getPose(group.ref(i));
            if (pose != null && pose.on() == below.index() && !station.state().getItem(group.ref(i)).isEmpty()) {
               ItemPose moved = pose.raised(pixels);
               if (turns) {
                  Vector3f offset = new Quaternionf(twist).transform(new Vector3f(pose.x() - pivotX, 0.0F, pose.z() - pivotZ));
                  moved = new ItemPose(
                     pivotX + offset.x,
                     moved.y(),
                     pivotZ + offset.z,
                     moved.lift(),
                     new Quaternionf(twist).mul(pose.rotation()).normalize(),
                     moved.scale(),
                     moved.on(),
                     moved.wanted()
                  );
               }

               set(station, group.ref(i), moved, send);
               carryAbove(station, options, group.ref(i), pixels, pivotX, pivotZ, twist, send);
            }
         }
      }
   }

   private static void set(ClientStation station, SlotRef slot, ItemPose pose, boolean send) {
      if (send) {
         station.perform(new StationAction.Pose(slot, pose));
      } else {
         station.state().setPose(slot, pose);
      }

      if (station.scene() != null && station.scene().physics() != null) {
         station.scene().physics().steer(slot.index(), pose);
      }
   }
}
