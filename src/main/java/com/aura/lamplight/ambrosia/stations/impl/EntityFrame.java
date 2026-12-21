package com.aura.lamplight.ambrosia.stations.impl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public record EntityFrame(int entity, float x, float y, float z, float yaw) {
   public static final double MAX_DRIFT = 1.0;
   public static final double MAX_FOLLOW = 8.0;

   public static EntityFrame of(Entity entity, BlockPos key) {
      float body = entity instanceof LivingEntity living ? living.yBodyRot : entity.getYRot();
      return new EntityFrame(
         entity.getId(),
         (float)(entity.getX() - key.getX() - 0.5),
         (float)(entity.getY() - key.getY()),
         (float)(entity.getZ() - key.getZ() - 0.5),
         Mth.wrapDegrees(body + 180.0F)
      );
   }

   public static BlockPos cellOf(Entity entity) {
      return entity.blockPosition();
   }

   public Direction facing() {
      return Direction.fromYRot(this.yaw + 180.0F);
   }

   public float turn() {
      return Mth.wrapDegrees(this.yaw - HeldFrame.facingYaw(this.facing()));
   }

   public Matrix4f stationToKey(Matrix4f dest) {
      return dest.identity()
         .translate(this.x, this.y, this.z)
         .translate(0.5F, 0.0F, 0.5F)
         .rotateY((float)Math.toRadians(-this.yaw))
         .translate(-0.5F, 0.0F, -0.5F)
         .scale(0.0625F);
   }

   public Vec3 toWorld(BlockPos key, Vector3f point) {
      Vector3f at = this.stationToKey(new Matrix4f()).transformPosition(new Vector3f(point));
      return new Vec3(key.getX() + at.x, key.getY() + at.y, key.getZ() + at.z);
   }

   public Vec3 feet(BlockPos key) {
      return new Vec3(key.getX() + this.x + 0.5, key.getY() + this.y, key.getZ() + this.z + 0.5);
   }

   public boolean holds(Entity entity, BlockPos key) {
      return entity != null && entity.isAlive() && !entity.isRemoved() && entity.position().distanceToSqr(this.feet(key)) <= 1.0;
   }

   public boolean holds(Entity entity, BlockPos key, boolean follows) {
      return !follows
         ? this.holds(entity, key)
         : entity != null && entity.isAlive() && !entity.isRemoved() && entity.position().distanceToSqr(this.feet(key)) <= 64.0;
   }

   public EntityFrame following(Entity entity, BlockPos key, float partialTick, boolean turns) {
      Vec3 at = entity.getPosition(partialTick);
      float turn = this.yaw;
      if (turns && entity instanceof LivingEntity living) {
         turn = Mth.wrapDegrees(Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot) + 180.0F);
      }

      return new EntityFrame(this.entity, (float)(at.x - key.getX() - 0.5), (float)(at.y - key.getY()), (float)(at.z - key.getZ() - 0.5), turn);
   }

   public void write(FriendlyByteBuf buf) {
      buf.writeVarInt(this.entity);
      buf.writeFloat(this.x);
      buf.writeFloat(this.y);
      buf.writeFloat(this.z);
      buf.writeFloat(this.yaw);
   }

   public static EntityFrame read(FriendlyByteBuf buf) {
      return new EntityFrame(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
   }
}
