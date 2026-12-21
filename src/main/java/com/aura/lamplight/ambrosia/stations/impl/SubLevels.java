package com.aura.lamplight.ambrosia.stations.impl;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;

public final class SubLevels {
   private static volatile SubLevels.Bridge bridge;

   private SubLevels() {
   }

   public static void install(SubLevels.Bridge moving) {
      bridge = moving;
   }

   public static Matrix4d blockToWorld(Level level, BlockPos pos, boolean render, Matrix4d dest) {
      if (!pose(level, pos, render, dest)) {
         dest.identity();
      }

      return dest.translate(pos.getX(), pos.getY(), pos.getZ());
   }

   public static boolean moves(Level level, BlockPos pos) {
      return pose(level, pos, false, new Matrix4d());
   }

   public static Vec3 toWorld(Level level, BlockPos pos, Vec3 point, boolean render) {
      Matrix4d pose = new Matrix4d();
      if (!pose(level, pos, render, pose)) {
         return point;
      }

      Vector3d at = pose.transformPosition(new Vector3d(point.x, point.y, point.z));
      return new Vec3(at.x, at.y, at.z);
   }

   public static Vec3 toLevel(Level level, BlockPos pos, Vec3 point, boolean render) {
      Matrix4d pose = new Matrix4d();
      if (!pose(level, pos, render, pose)) {
         return point;
      }

      Vector3d at = pose.invert().transformPosition(new Vector3d(point.x, point.y, point.z));
      return new Vec3(at.x, at.y, at.z);
   }

   public static Vec3 center(Level level, BlockPos pos, boolean render) {
      return toWorld(level, pos, Vec3.atCenterOf(pos), render);
   }

   public static double distanceSqr(Level level, BlockPos pos, Vec3 point) {
      return center(level, pos, false).distanceToSqr(point);
   }

   private static boolean pose(Level level, BlockPos pos, boolean render, Matrix4d dest) {
      SubLevels.Bridge moving = bridge;
      if (moving != null && level != null) {
         try {
            return moving.pose(level, pos, render, dest);
         } catch (Throwable broken) {
            bridge = null;
            StationsMod.LOGGER.warn("Stations on moving structures are off: {}", broken.toString());
            return false;
         }
      } else {
         return false;
      }
   }

   public interface Bridge {
      boolean pose(Level var1, BlockPos var2, boolean var3, Matrix4d var4);
   }
}
