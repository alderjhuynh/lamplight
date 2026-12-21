package com.aura.lamplight.ambrosia.stations.impl.body;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class StandWay {
   public static final double HALF_WIDTH = 0.2;
   public static final double HEIGHT = 1.8;
   private static final double STEP_UP = 0.6;
   private static final double STEP_DOWN = 1.0;
   private static final double SAMPLE = 0.4;
   private static final double ROUND = 0.45;
   private static final int[][] CORNERS = new int[][]{{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};

   private StandWay() {
   }

   @Nullable
   public static StandWay.Way find(Level level, @Nullable Entity walker, Vec3 from, double toX, double toZ, Vec3 centre, double most) {
      List<double[][]> routes = new ArrayList<>();
      routes.add(new double[0][]);
      double out = 0.95;

      for (int i = 0; i < CORNERS.length; i++) {
         double[] corner = new double[]{centre.x + CORNERS[i][0] * out, centre.z + CORNERS[i][1] * out};
         routes.add(new double[][]{corner});

         for (int step = -1; step <= 1; step += 2) {
            int[] next = CORNERS[(i + step + CORNERS.length) % CORNERS.length];
            routes.add(new double[][]{corner, {centre.x + next[0] * out, centre.z + next[1] * out}});
         }
      }

      routes.sort(Comparator.comparingDouble(routex -> length(from, routex, toX, toZ)));

      for (double[][] route : routes) {
         double length = length(from, route, toX, toZ);
         if (length > most) {
            return null;
         }

         List<Vec3> points = new ArrayList<>(route.length + 1);
         Vec3 at = from;

         for (int leg = 0; leg <= route.length && at != null; leg++) {
            at = leg < route.length ? straight(level, walker, at, route[leg][0], route[leg][1]) : straight(level, walker, at, toX, toZ);
            if (at != null) {
               points.add(at);
            }
         }

         if (at != null) {
            return new StandWay.Way(List.copyOf(points), length);
         }
      }

      return null;
   }

   private static double length(Vec3 from, double[][] route, double toX, double toZ) {
      double length = 0.0;
      double x = from.x;
      double z = from.z;

      for (double[] corner : route) {
         length += Math.hypot(corner[0] - x, corner[1] - z);
         x = corner[0];
         z = corner[1];
      }

      return length + Math.hypot(toX - x, toZ - z);
   }

   @Nullable
   public static Vec3 straight(Level level, @Nullable Entity walker, Vec3 from, double toX, double toZ) {
      double dx = toX - from.x;
      double dz = toZ - from.z;
      double y = from.y;
      int steps = Math.max(1, (int)Math.ceil(Math.sqrt(dx * dx + dz * dz) / 0.4));

      for (int i = 1; i <= steps; i++) {
         double t = (double)i / steps;
         double x = from.x + dx * t;
         double z = from.z + dz * t;
         double ground = groundAt(level, walker, x, z, y);
         if (Double.isNaN(ground) || !level.noCollision(walker, body(x, ground, z))) {
            return null;
         }

         y = ground;
      }

      return new Vec3(toX, y, toZ);
   }

   public static Vec3 onGround(Level level, @Nullable Entity walker, Vec3 from, double most) {
      AABB under = new AABB(from.x - 0.2, from.y - most, from.z - 0.2, from.x + 0.2, from.y + 0.001, from.z + 0.2);
      double top = Double.NaN;

      for (VoxelShape shape : level.getBlockCollisions(walker, under)) {
         double max = shape.max(Axis.Y);
         if (max <= from.y + 0.001 && (Double.isNaN(top) || max > top)) {
            top = max;
         }
      }

      return Double.isNaN(top) ? from : new Vec3(from.x, top, from.z);
   }

   public static AABB body(double x, double y, double z) {
      return new AABB(x - 0.2, y + 0.01, z - 0.2, x + 0.2, y + 1.8, z + 0.2);
   }

   private static double groundAt(Level level, @Nullable Entity walker, double x, double z, double y) {
      AABB under = new AABB(x - 0.2, y - 1.0, z - 0.2, x + 0.2, y + 0.6, z + 0.2);
      double top = Double.NaN;

      for (VoxelShape shape : level.getBlockCollisions(walker, under)) {
         double max = shape.max(Axis.Y);
         if (max <= y + 0.6 + 1.0E-6 && (Double.isNaN(top) || max > top)) {
            top = max;
         }
      }

      return top;
   }

   public record Way(List<Vec3> points, double length) {
      public Vec3 end() {
         return this.points.get(this.points.size() - 1);
      }

      public List<Vec3> corners() {
         return this.points.subList(0, this.points.size() - 1);
      }
   }
}
