package com.aura.lamplight.picturesque.tpcam.client.world.phys;

import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.BlockCollisionPredicate;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.IObjectPicker;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickContext;
import com.aura.lamplight.picturesque.tpcam.api.util.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ObjectPicker implements IObjectPicker {
   @Override
   public HitResult pick(PickContext context, double interactionRangeOverride, float partialTick, Player player) {
      double interactionRange = Math.max(IObjectPicker.maxInteractionRange(player), interactionRangeOverride);
      BlockHitResult blockHit = this.pickBlocks(context, interactionRange, partialTick);
      Vec3 eyePosition = context.entity().getEyePosition(partialTick);
      if (blockHit.getType() != Type.MISS) {
         interactionRange = blockHit.getLocation().distanceTo(eyePosition);
      }

      EntityHitResult entityHit = this.pickEntities(context, interactionRange, partialTick);
      if (entityHit != null) {
         double distance = eyePosition.distanceTo(entityHit.getLocation());
         if (distance < interactionRange || blockHit.getType() != Type.MISS) {
            return entityHit;
         }
      }

      return blockHit;
   }

   @Override
   public EntityHitResult pickEntities(PickContext context, double interactionRange, float partialTick) {
      Vec3 viewVector = new Vec3(context.camera().forwardVector()).scale(interactionRange);
      AABB aabb = context.entity().getBoundingBox().expandTowards(viewVector).inflate(1.0, 1.0, 1.0);
      Couple<Vec3> entityRay = context.entityTrace(interactionRange, partialTick);
      double interactionRangeSq = entityRay.left().distanceToSqr(entityRay.right());
      return ProjectileUtil.getEntityHitResult(context.entity(), entityRay.left(), entityRay.right(), aabb, context.entityFilter(), interactionRangeSq);
   }

   @Override
   public BlockHitResult pickBlocks(PickContext context, double interactionRange, float partialTick) {
      return context.entity().level().clip(context.toClipContext(interactionRange, partialTick));
   }

   @Override
   public BlockHitResult clip(BlockGetter level, ClipContext clipContext, BlockCollisionPredicate blockCollisionPredicate) {
      return (BlockHitResult)BlockGetter.traverseBlocks(
         clipContext.getFrom(),
         clipContext.getTo(),
         clipContext,
         (context, pos) -> {
            BlockState blockState = level.getBlockState(pos);
            FluidState fluidState = level.getFluidState(pos);
            Vec3 from = context.getFrom();
            Vec3 to = context.getTo();
            VoxelShape blockShape = context.getBlockShape(blockState, level, pos);
            BlockHitResult blockResult = level.clipWithInteractionOverride(from, to, pos, blockShape, blockState);
            if (blockCollisionPredicate.hasNoCollision(blockState, level, pos)) {
               blockResult = null;
            }

            VoxelShape fluidShape = context.getFluidShape(fluidState, level, pos);
            BlockHitResult liquidResult = fluidShape.clip(from, to, pos);
            double blockDistanceSquared = blockResult == null ? Double.MAX_VALUE : context.getFrom().distanceToSqr(blockResult.getLocation());
            double liquidDistanceSquared = liquidResult == null ? Double.MAX_VALUE : context.getFrom().distanceToSqr(liquidResult.getLocation());
            return blockDistanceSquared <= liquidDistanceSquared ? blockResult : liquidResult;
         },
         context -> BlockHitResult.miss(
            context.getTo(), Direction.getApproximateNearest(context.getFrom().subtract(context.getTo())), BlockPos.containing(context.getTo())
         )
      );
   }
}
