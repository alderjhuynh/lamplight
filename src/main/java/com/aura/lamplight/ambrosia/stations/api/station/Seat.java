package com.aura.lamplight.ambrosia.stations.api.station;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

@SuppressWarnings("unused")
public record Seat(String id, Vector3fc position, boolean sit) {
   public Seat {
      Vector3fc var4 = new Vector3f(position);
   }

   public static Seat at(String id, float x, float y, float z) {
      return new Seat(id, new Vector3f(x, y, z), false);
   }

   public static Seat sitting(String id, float x, float y, float z) {
      return new Seat(id, new Vector3f(x, y, z), true);
   }

   public Vec3 worldPosition(BlockPos pos, Direction facing) {
      float x = this.position.x() / 16.0F - 0.5F;
      float z = this.position.z() / 16.0F - 0.5F;

      float turnedX = switch (facing) {
         case EAST -> -z;
         case SOUTH -> -x;
         case WEST -> z;
         default -> x;
      };

      float turnedZ = switch (facing) {
         case EAST -> x;
         case SOUTH -> -z;
         case WEST -> -x;
         default -> z;
      };
      return new Vec3(pos.getX() + 0.5 + turnedX, pos.getY() + this.position.y() / 16.0F, pos.getZ() + 0.5 + turnedZ);
   }
}
