package com.aura.lamplight.ambrosia.stations.impl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public record HeldFrame(int holder, InteractionHand hand, float x, float y, float z, float yaw) {
   public static final double MAX_DISTANCE = 3.0;

   public Direction facing() {
      return Direction.fromYRot(this.yaw + 180.0F);
   }

   public float turn() {
      return Mth.wrapDegrees(this.yaw - facingYaw(this.facing()));
   }

   public static float facingYaw(Direction facing) {
      return switch (facing) {
         case EAST -> 90.0F;
         case SOUTH -> 180.0F;
         case WEST -> 270.0F;
         default -> 0.0F;
      };
   }

   public Matrix4f stationToKey(Matrix4f dest) {
      return dest.identity()
         .translate(this.x, this.y, this.z)
         .translate(0.5F, 0.0F, 0.5F)
         .rotateY((float)Math.toRadians(-this.yaw))
         .translate(-0.5F, 0.0F, -0.5F)
         .scale(0.0625F);
   }

   public static HeldFrame placing(int holder, InteractionHand hand, Vec3 eye, float yaw, Vector3f eyePoint, BlockPos key) {
      HeldFrame unplaced = new HeldFrame(holder, hand, 0.0F, 0.0F, 0.0F, yaw);
      Vector3f at = unplaced.stationToKey(new Matrix4f()).transformPosition(new Vector3f(eyePoint));
      return new HeldFrame(holder, hand, (float)(eye.x - key.getX() - at.x), (float)(eye.y - key.getY() - at.y), (float)(eye.z - key.getZ() - at.z), yaw);
   }

   public HeldFrame rekeyed(BlockPos from, BlockPos to) {
      return new HeldFrame(
         this.holder, this.hand, this.x + from.getX() - to.getX(), this.y + from.getY() - to.getY(), this.z + from.getZ() - to.getZ(), this.yaw
      );
   }

   public Vec3 toWorld(BlockPos key, Vector3f point) {
      Vector3f at = this.stationToKey(new Matrix4f()).transformPosition(new Vector3f(point));
      return new Vec3(key.getX() + at.x, key.getY() + at.y, key.getZ() + at.z);
   }

   public static int inventorySlot(Player player, InteractionHand hand) {
      return hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : -1;
   }

   public ItemStack stackOf(Player player) {
      return player.getItemInHand(this.hand);
   }

   public void write(FriendlyByteBuf buf) {
      buf.writeVarInt(this.holder);
      buf.writeBoolean(this.hand == InteractionHand.OFF_HAND);
      buf.writeFloat(this.x);
      buf.writeFloat(this.y);
      buf.writeFloat(this.z);
      buf.writeFloat(this.yaw);
   }

   public static HeldFrame read(FriendlyByteBuf buf) {
      return new HeldFrame(
         buf.readVarInt(),
         buf.readBoolean() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND,
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat()
      );
   }

   public boolean isFinite() {
      return Float.isFinite(this.x) && Float.isFinite(this.y) && Float.isFinite(this.z) && Float.isFinite(this.yaw);
   }
}
