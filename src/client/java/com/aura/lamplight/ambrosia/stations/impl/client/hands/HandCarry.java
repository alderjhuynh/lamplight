package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.UiSounds;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class HandCarry implements HandHold {
   private static final double FALL = 3.0;
   private final ClientStation station;
   private final NodeInstance grip;
   private final NodeInstance carried;
   private final Vector3f offset;
   private final Quaternionf turnBefore;
   private final Quaternionf lies;
   private final Matrix4f toStation = new Matrix4f();
   private final Quaternionf turn = new Quaternionf();
   private final Vector3f place = new Vector3f();
   private final Vector3f palm = new Vector3f();
   private InteractionHand hand;
   private HandCarry.Vessel vessel;
   private final Vector3f foot = new Vector3f();
   private long lastFrame = Util.getNanos();
   private static final float THICK = 9.0F;
   private static final float FELT_FROM = 3.0F;
   private static final float FELT_FULL = 60.0F;

   HandCarry(ClientStation station, NodeInstance grip, HandPose pose) {
      this.station = station;
      this.grip = grip;
      this.carried = wholeOf(grip);
      this.hand = pose.hand();
      Vector3f at = Hands.palmAt(station, pose, this.toStation);
      Vector3f origin = new Vector3f(this.carried.carryPosition());
      this.offset = origin.sub(at, new Vector3f());
      this.turnBefore = Hands.turnAt(station, pose).invert();
      this.lies = this.carried.handTurn();
      this.carried.grabByHand(origin);
      this.palm.set(at);
      UiSounds.grab(grip.id(), grip.worldPosition());
      station.onEvent(new SceneEvent.Stroke(grip.id(), SceneEvent.Stroke.Phase.START, 0, new Vector3f(this.palm)));
   }

   private static NodeInstance wholeOf(NodeInstance grip) {
      NodeInstance whole = grip;

      while (whole.parent() != null && whole.parent().definition().pickable() && whole.parent().definition().id() != null) {
         whole = whole.parent();
      }

      return whole;
   }

   @Override
   public NodeInstance node() {
      return this.grip;
   }

   NodeInstance carried() {
      return this.carried;
   }

   @Override
   public void follow(HandPose pose) {
      this.palm.set(Hands.palmAt(this.station, pose, this.toStation));
      Hands.turnAt(this.station, pose).mul(this.turnBefore, this.turn);
      Vector3f arm = this.turn.transform(this.offset, new Vector3f());
      long now = Util.getNanos();
      float dt = Math.min((float)(now - this.lastFrame) / 1.0E9F, 0.1F);
      this.lastFrame = now;
      Vector3f end = new Vector3f(this.palm).add(arm);
      if (this.vessel == null) {
         this.vessel = HandCarry.Vessel.around(this.station, this.carried, end);
         this.foot.set(end);
      } else if (end.y > this.vessel.top + 1.0F) {
         this.vessel = null;
      }

      if (this.vessel != null && dt > 0.0F) {
         Vector3f want = this.vessel.keepIn(new Vector3f(end));
         float before = this.foot.distance(want);
         this.foot.lerp(want, 1.0F - (float)Math.exp(-dt * 9.0F));
         float drawn = before / Math.max(dt, 0.001F) * (1.0F - (float)Math.exp(-dt * 9.0F));
         if (drawn > 3.0F) {
            Hands.feel(this.hand, HandFeel.THICK, drawn / 60.0F);
         }

         Vector3f held = new Vector3f(this.foot).sub(this.palm);
         if (held.lengthSquared() > 1.0E-4F && arm.lengthSquared() > 1.0E-4F) {
            held.normalize(arm.length());
            this.turn.premul(new Quaternionf().rotationTo(arm, held));
            arm.set(held);
         }
      }

      this.carried.carryTo(this.place.set(this.palm).add(arm));
      this.carried.setHandTurn(this.turn.mul(this.lies));
      this.station.onEvent(new SceneEvent.Stroke(this.grip.id(), SceneEvent.Stroke.Phase.MOVE, 0, new Vector3f(this.palm)));
   }

   @Override
   public boolean retake(HandPose pose) {
      Vector3f at = Hands.palmAt(this.station, pose, this.toStation);
      Quaternionf now = new Quaternionf(this.carried.handTurn()).mul(new Quaternionf(this.lies).invert());
      now.transformInverse(new Vector3f(this.carried.carryPosition()).sub(at), this.offset);
      Hands.turnAt(this.station, pose).invert(this.turnBefore).mul(now);
      this.hand = pose.hand();
      this.palm.set(at);
      return true;
   }

   @Override
   public boolean covers(NodeInstance other) {
      for (NodeInstance at = other; at != null; at = at.parent()) {
         if (at == this.carried) {
            return true;
         }
      }

      return false;
   }

   @Override
   public void release() {
      this.station.onEvent(new SceneEvent.Stroke(this.grip.id(), SceneEvent.Stroke.Phase.END, 0, new Vector3f(this.palm)));
      Vector3f rest = this.hangs() ? null : this.restUnder();
      if (rest == null) {
         this.sendHome();
      } else {
         this.carried.leaveAt(rest);
         UiSounds.setDown(this.grip.id(), this.grip.worldPosition());
      }
   }

   @Override
   public void cancel() {
      this.station.onEvent(new SceneEvent.Stroke(this.grip.id(), SceneEvent.Stroke.Phase.END, 0, new Vector3f(this.palm)));
      this.sendHome();
   }

   private void sendHome() {
      this.carried.leaveAsIs();
      this.carried.goHome();
   }

   private boolean hangs() {
      return this.carried.parent() != null;
   }

   private Vector3f restUnder() {
      Vector3f origin = new Vector3f(this.carried.carryPosition());
      Vector3f home = this.carried.homePosition();
      if (Math.abs(origin.x - home.x) < 2.0F && Math.abs(origin.z - home.z) < 2.0F && Math.abs(origin.y - home.y) < 6.0F) {
         return null;
      }

      List<Vector3f> points = new ArrayList<>();
      points.add(new Vector3f(origin));
      middles(this.carried, points);
      float fall = Float.MAX_VALUE;

      for (Vector3f point : points) {
         Vec3 from = this.station.toWorld(point.x, point.y + 0.5F, point.z);
         BlockHitResult hit = Minecraft.getInstance()
            .level
            .clip(new ClipContext(from, from.subtract(0.0, 3.0, 0.0), Block.COLLIDER, Fluid.NONE, Minecraft.getInstance().player));
         if (hit.getType() == Type.BLOCK) {
            fall = Math.min(fall, (float)(from.y - hit.getLocation().y) * 16.0F - 0.5F);
         }
      }

      return fall == Float.MAX_VALUE ? null : origin.sub(0.0F, Math.max(0.0F, fall), 0.0F);
   }

   private static void middles(NodeInstance node, List<Vector3f> points) {
      Box box = node.collider();
      if (box != null) {
         points.add(node.matrix().transformPosition(new Vector3f(box.from()).add(box.to()).mul(0.5F)));
      }

      for (NodeInstance child : node.children()) {
         middles(child, points);
      }
   }

   private record Vessel(float minX, float maxX, float minZ, float maxZ, float floor, float top, boolean round) {
      private static final float WALL = 0.6F;

      static HandCarry.Vessel around(ClientStation station, NodeInstance carried, Vector3f point) {
         if (station.scene() == null) {
            return null;
         }

         for (NodeInstance node : station.scene().nodes()) {
            if (!node.definition().tank().isEmpty() && node != carried) {
               Box inner = node.definition().tank().get().inner();
               Vector3f a = node.matrix().transformPosition(new Vector3f(inner.from()));
               Vector3f b = node.matrix().transformPosition(new Vector3f(inner.to()));
               HandCarry.Vessel vessel = new HandCarry.Vessel(
                  Math.min(a.x, b.x),
                  Math.max(a.x, b.x),
                  Math.min(a.z, b.z),
                  Math.max(a.z, b.z),
                  Math.min(Math.min(a.y, b.y) + 0.3F, carried.homePosition().y),
                  Math.max(a.y, b.y),
                  node.definition().tank().get().round()
               );
               if (point.x > vessel.minX
                  && point.x < vessel.maxX
                  && point.z > vessel.minZ
                  && point.z < vessel.maxZ
                  && point.y > vessel.floor - 1.0F
                  && point.y < vessel.top) {
                  return vessel;
               }
            }
         }

         return null;
      }

      Vector3f keepIn(Vector3f point) {
         float middleX = (this.minX + this.maxX) / 2.0F;
         float middleZ = (this.minZ + this.maxZ) / 2.0F;
         if (this.round) {
            float reach = Math.max(0.0F, Math.min(this.maxX - this.minX, this.maxZ - this.minZ) / 2.0F - 0.6F);
            float dx = point.x - middleX;
            float dz = point.z - middleZ;
            float out = (float)Math.sqrt(dx * dx + dz * dz);
            if (out > reach) {
               point.x = middleX + dx / out * reach;
               point.z = middleZ + dz / out * reach;
            }
         } else {
            point.x = Math.max(this.minX + 0.6F, Math.min(this.maxX - 0.6F, point.x));
            point.z = Math.max(this.minZ + 0.6F, Math.min(this.maxZ - 0.6F, point.z));
         }

         point.y = Math.max(this.floor, point.y);
         return point;
      }
   }
}
