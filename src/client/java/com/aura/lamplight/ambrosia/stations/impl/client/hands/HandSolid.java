package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

public final class HandSolid {
   private static final double MARGIN = 0.04;
   private static final double LET_GO_BEYOND = 0.6;
   private static final long KEPT_FOR = 2000000L;
   private static final double BUMP_FULL = 0.15;
   private static final double RIM = 0.02;
   private static final double THICK_FULL = 0.08;
   private static final Vec3[] DRAWN = new Vec3[InteractionHand.values().length];
   private static final Vec3[] REAL = new Vec3[InteractionHand.values().length];
   private static final int[] AXIS = new int[]{-1, -1};
   private static final double[] SIDE = new double[InteractionHand.values().length];
   private static final double[] PLANE = new double[InteractionHand.values().length];
   private static final boolean[] INSIDE = new boolean[InteractionHand.values().length];
   private static final boolean[] WET = new boolean[InteractionHand.values().length];
   private static long computedAt;

   private HandSolid() {
   }

   public static Vec3 offset(InteractionHand hand) {
      update();
      Vec3 drawn = DRAWN[hand.ordinal()];
      Vec3 real = REAL[hand.ordinal()];
      return drawn != null && real != null ? drawn.subtract(real) : Vec3.ZERO;
   }

   public static double depth(InteractionHand hand) {
      update();
      Vec3 drawn = DRAWN[hand.ordinal()];
      Vec3 real = REAL[hand.ordinal()];
      return drawn != null && real != null ? drawn.distanceTo(real) : 0.0;
   }

   public static Vec3 drawn(InteractionHand hand) {
      update();
      return DRAWN[hand.ordinal()];
   }

   private static void update() {
      long now = System.nanoTime();
      if (now - computedAt >= 2000000L) {
         computedAt = now;
         Minecraft minecraft = Minecraft.getInstance();

         for (InteractionHand hand : InteractionHand.values()) {
            HandPose pose = Hands.pose(hand);
            if (pose != null && minecraft.level != null && minecraft.player != null && applies(minecraft.player, hand)) {
               follow(minecraft.level, hand, pose);
            } else {
               free(hand, pose == null ? null : pose.position());
            }
         }
      }
   }

   private static boolean applies(LocalPlayer player, InteractionHand hand) {
      return HandsSession.station() != null || player.getItemInHand(hand).isEmpty();
   }

   private static void free(InteractionHand hand, Vec3 real) {
      int i = hand.ordinal();
      REAL[i] = real;
      DRAWN[i] = real;
      AXIS[i] = -1;
      INSIDE[i] = false;
      WET[i] = false;
   }

   private static void follow(Level level, InteractionHand hand, HandPose pose) {
      int i = hand.ordinal();
      Vec3 real = pose.position();
      Vec3 before = DRAWN[i];
      if (!inVessel(hand, pose, before)) {
         List<AABB> boxes = boxesAround(level, real);
         AABB in = containing(boxes, real);
         if (in != null && before != null) {
            boolean fresh = AXIS[i] < 0;
            if (fresh || (PLANE[i] - coordinate(real, AXIS[i])) * SIDE[i] < 0.0) {
               AXIS[i] = -1;
               enteredFace(in, before, real, i);
               if (AXIS[i] < 0) {
                  free(hand, real);
                  return;
               }

               if (fresh) {
                  Hands.feel(hand, HandFeel.BUMP, (float)Math.min(1.0, pose.velocity().length() / 0.15));
               }
            }

            double under = (PLANE[i] - coordinate(real, AXIS[i])) * SIDE[i];
            if (under > 0.6) {
               free(hand, real);
            } else {
               Vec3 drawn = onPlane(real, AXIS[i], PLANE[i]);
               AABB still = containing(boxes, drawn);
               if (still != null) {
                  drawn = shortestOut(still, drawn);
                  if (containing(boxes, drawn) != null) {
                     drawn = before;
                  }
               }

               REAL[i] = real;
               DRAWN[i] = drawn;
            }
         } else {
            free(hand, real);
         }
      }
   }

   private static boolean inVessel(InteractionHand hand, HandPose pose, Vec3 before) {
      int i = hand.ordinal();
      Vec3 real = pose.position();
      HandSolid.Opening opening = opening(real, INSIDE[i] ? 0.6 : 0.0);
      boolean entering = !INSIDE[i]
         && opening != null
         && before != null
         && before.y > opening.inner().minY
         && within(opening.inner(), before, 0.0)
         && real.y < opening.inner().maxY + 0.02;
      if (opening != null && !(real.y >= opening.inner().maxY + 0.02) && (INSIDE[i] || entering)) {
         AABB inner = opening.inner();
         double x = inner.getXsize() > 0.08 ? Math.max(inner.minX + 0.04, Math.min(inner.maxX - 0.04, real.x)) : inner.getCenter().x;
         double z = inner.getZsize() > 0.08 ? Math.max(inner.minZ + 0.04, Math.min(inner.maxZ - 0.04, real.z)) : inner.getCenter().z;
         Vec3 drawn = new Vec3(x, Math.max(real.y, inner.minY + 0.04), z);
         INSIDE[i] = true;
         AXIS[i] = -1;
         REAL[i] = real;
         DRAWN[i] = drawn;
         boolean wet = drawn.y < opening.surface() && opening.surface() > inner.minY + 0.01;
         double speed = pose.velocity().length();
         if (wet && !WET[i]) {
            Hands.feel(hand, HandFeel.THICK, (float)Math.max(0.5, Math.min(1.0, speed / 0.15)));
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null) {
               minecraft.level
                  .playLocalSound(
                     drawn.x,
                     opening.surface(),
                     drawn.z,
                     SoundEvents.GENERIC_SPLASH,
                     SoundSource.PLAYERS,
                     (float)Math.max(0.08, Math.min(0.3, speed * 2.0)),
                     1.6F,
                     false
                  );
            }
         } else if (wet && speed > 0.01) {
            Hands.feel(hand, HandFeel.THICK, (float)Math.min(1.0, speed / 0.08));
         }

         WET[i] = wet;
         return true;
      } else {
         if (INSIDE[i]) {
            free(hand, real);
         }

         return false;
      }
   }

   private static HandSolid.Opening opening(Vec3 point, double grown) {
      ClientStation station = HandsSession.stationAt(point);
      SceneInstance scene = station != null && HandsSession.isAt(station) ? station.scene() : null;
      if (scene == null) {
         return null;
      }

      for (NodeInstance node : scene.nodes()) {
         if (!node.definition().tank().isEmpty() && node.isVisible()) {
            Box box = node.definition().tank().get().inner();
            Vector3f a = node.matrix().transformPosition(new Vector3f(box.from()));
            Vector3f b = node.matrix().transformPosition(new Vector3f(box.to()));
            AABB inner = new AABB(station.toWorld(a.x, a.y, a.z), station.toWorld(b.x, b.y, b.z));
            double rim = rimOf(station, inner);
            double liquidTop = inner.maxY;
            inner = new AABB(inner.minX, inner.minY, inner.minZ, inner.maxX, Math.max(inner.maxY, rim), inner.maxZ);
            if (within(inner, point, grown) && point.y > inner.minY - 0.6 && point.y < inner.maxY + 0.02 + 0.6) {
               double fraction = node.liquid() == null ? 0.0 : node.liquid().fraction();
               return new HandSolid.Opening(inner, inner.minY + (liquidTop - inner.minY) * fraction);
            }
         }
      }

      return null;
   }

   private static double rimOf(ClientStation station, AABB inner) {
      Level level = Minecraft.getInstance().level;
      if (level == null) {
         return inner.maxY;
      }

      BlockPos pos = station.pos();
      VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.empty());
      double top = inner.maxY;

      for (AABB box : shape.toAabbs()) {
         AABB at = box.move(pos);
         if (at.maxX > inner.minX && at.minX < inner.maxX && at.maxZ > inner.minZ && at.minZ < inner.maxZ) {
            top = Math.max(top, at.maxY);
         }
      }

      return Math.min(top, inner.maxY + 0.5);
   }

   private static boolean within(AABB box, Vec3 point, double grown) {
      return point.x > box.minX - grown && point.x < box.maxX + grown && point.z > box.minZ - grown && point.z < box.maxZ + grown;
   }

   private static List<AABB> boxesAround(Level level, Vec3 point) {
      List<AABB> boxes = new ArrayList<>();
      BlockPos centre = BlockPos.containing(point);
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -1; dx <= 1; dx++) {
         for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
               pos.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
               VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.empty());
               if (!shape.isEmpty()) {
                  for (AABB box : shape.toAabbs()) {
                     boxes.add(box.move(pos).inflate(0.04));
                  }
               }
            }
         }
      }

      return boxes;
   }

   private static AABB containing(List<AABB> boxes, Vec3 point) {
      for (AABB box : boxes) {
         if (box.contains(point)) {
            return box;
         }
      }

      return null;
   }

   private static void enteredFace(AABB box, Vec3 from, Vec3 to, int i) {
      double[] min = new double[]{box.minX, box.minY, box.minZ};
      double[] max = new double[]{box.maxX, box.maxY, box.maxZ};
      double latest = -1.0;

      for (int axis = 0; axis < 3; axis++) {
         double a = coordinate(from, axis);
         double b = coordinate(to, axis);
         double way = b - a;
         if (!(Math.abs(way) < 1.0E-9) && (a >= max[axis] && way < 0.0 || a <= min[axis] && way > 0.0)) {
            double plane = way < 0.0 ? max[axis] : min[axis];
            double t = (plane - a) / way;
            if (t > latest) {
               latest = t;
               AXIS[i] = axis;
               SIDE[i] = way < 0.0 ? 1.0 : -1.0;
               PLANE[i] = plane;
            }
         }
      }

      if (latest < 0.0) {
         Vec3 out = shortestOut(box, to);

         for (int axis = 0; axis < 3; axis++) {
            double moved = coordinate(out, axis) - coordinate(to, axis);
            if (Math.abs(moved) > 1.0E-9) {
               AXIS[i] = axis;
               SIDE[i] = Math.signum(moved);
               PLANE[i] = coordinate(out, axis);
            }
         }
      }
   }

   private static Vec3 shortestOut(AABB box, Vec3 point) {
      double[] out = new double[]{box.maxX - point.x, point.x - box.minX, box.maxY - point.y, point.y - box.minY, box.maxZ - point.z, point.z - box.minZ};
      int best = 0;

      for (int face = 1; face < out.length; face++) {
         if (out[face] < out[best]) {
            best = face;
         }
      }

      int axis = best / 2;
      double plane = best % 2 == 0 ? (axis == 0 ? box.maxX : (axis == 1 ? box.maxY : box.maxZ)) : (axis == 0 ? box.minX : (axis == 1 ? box.minY : box.minZ));
      return onPlane(point, axis, plane);
   }

   private static double coordinate(Vec3 point, int axis) {
      return axis == 0 ? point.x : (axis == 1 ? point.y : point.z);
   }

   private static Vec3 onPlane(Vec3 point, int axis, double plane) {
      return new Vec3(axis == 0 ? plane : point.x, axis == 1 ? plane : point.y, axis == 2 ? plane : point.z);
   }

   private record Opening(AABB inner, double surface) {
   }
}
