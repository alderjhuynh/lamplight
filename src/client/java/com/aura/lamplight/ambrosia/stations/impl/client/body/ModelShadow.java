package com.aura.lamplight.ambrosia.stations.impl.client.body;

import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState.ShadowPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ModelShadow {
   private static final float FALLOFF = 0.5F;

   private ModelShadow() {
   }

   static void cast(Entity entity, EntityRenderState state, Vec3 offset, Vec3 ground, float air) {
      if (!(offset.lengthSqr() < 1.0E-8) && !(state.shadowRadius <= 0.0F)) {
         state.shadowPieces.clear();
         Minecraft minecraft = Minecraft.getInstance();
         Camera camera = minecraft.gameRenderer.mainCamera();
         double feetX = state.x + ground.x;
         double feetY = state.y + ground.y;
         double feetZ = state.z + ground.z;
         float weight = (float)(1.0 - camera.position().distanceToSqr(feetX, feetY, feetZ) / 256.0);
         if (!(weight <= 0.0F)) {
            Level level = entity.level();
            float size = state.shadowRadius;
            float depth = Math.min(weight / 0.5F - 1.0F, size);
            MutableBlockPos at = new MutableBlockPos();

            for (int z = Mth.floor(feetZ - size); z <= Mth.floor(feetZ + size); z++) {
               for (int x = Mth.floor(feetX - size); x <= Mth.floor(feetX + size); x++) {
                  at.set(x, 0, z);
                  ChunkAccess chunk = level.getChunk(at);

                  for (int y = Mth.floor(feetY - depth); y <= Mth.floor(feetY); y++) {
                     at.setY(y);
                     float strength = weight - (float)(feetY + air - y) * 0.5F;
                     piece(state, level, chunk, at, strength, state.x + offset.x, state.y + offset.y, state.z + offset.z);
                  }
               }
            }
         }
      }
   }

   private static void piece(EntityRenderState state, Level level, ChunkAccess chunk, BlockPos pos, float strength, double x, double y, double z) {
      BlockPos below = pos.below();
      BlockState block = chunk.getBlockState(below);
      int light = level.getMaxLocalRawBrightness(pos);
      if (block.getRenderShape() != RenderShape.INVISIBLE && light > 3 && block.isCollisionShapeFullBlock(chunk, below)) {
         VoxelShape shape = block.getShape(chunk, below);
         if (!shape.isEmpty()) {
            float alpha = Clamp.clamp(strength * 0.5F * Lightmap.getBrightness(level.dimensionType(), light), 0.0F, 1.0F);
            state.shadowPieces.add(new ShadowPiece((float)(pos.getX() - x), (float)(pos.getY() - y), (float)(pos.getZ() - z), shape, alpha));
         }
      }
   }
}
