package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.aura.lamplight.ambrosia.stations.impl.client.HiddenBlocks;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class BlockLit {
   private static final float SQUARE = 0.9999F;
   private static final float IN_FRONT = 0.1F;
   private static final Map<BlockStateModel, BlockStateModel[]> TURNED = new WeakHashMap<>();
   private static ModelBlockRenderer tesselator;
   private static boolean tesselatorSmooth;
   private static final long KEPT_FOR = 500000000L;
   private static final long FORGET_AFTER = 2000000000L;
   private static final int MOST_KEPT = 8192;
   private static final Map<BlockLit.KeptKey, BlockLit.Kept> KEPT = new HashMap<>();
   private static long lastSweep;
   private static final Direction[] SIDES = new Direction[]{
      Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null
   };

   private BlockLit() {
   }

   static void draw(BlockStateModel model, BlockState state, BlockPos pos, PoseStack poseStack, VertexConsumer consumer, Matrix4f toWorld, Vec3 camera) {
      Minecraft minecraft = Minecraft.getInstance();
      ClientLevel level = minecraft.level;
      if (level != null) {
         BlockAndTintGetter meshed = BlockLit.AsMeshed.of(level);
         Matrix4f world = new Matrix4f(toWorld).mul(poseStack.last().pose());
         Vector3f x = world.transformDirection(new Vector3f(1.0F, 0.0F, 0.0F)).normalize();
         Vector3f y = world.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
         boolean upright = y.y > 0.9999F;
         boolean square = upright && (Math.abs(x.x) > 0.9999F || Math.abs(x.z) > 0.9999F);
         if (square) {
            int quarters = Math.floorMod(Math.round((float)Math.atan2(-x.z, x.x) / (float) (Math.PI / 2)), 4);
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.0F, 0.5F);
            turnBack(poseStack, quarters);
            poseStack.translate(-0.5F, 0.0F, -0.5F);
            Pose pose = poseStack.last();
            BlockLit.Kept kept = kept(minecraft, model, state, pos, quarters, level);
            if (kept != null) {
               kept.replay(pose, consumer);
            } else {
               tesselator(minecraft).tesselateBlock((offsetX, offsetY, offsetZ, quadx, instancex) -> {
                  instancex.setOverlayCoords(OverlayTexture.NO_OVERLAY);
                  Pose at = pose.copy();
                  at.pose().translate(offsetX, offsetY, offsetZ);
                  consumer.putBakedQuad(at, quadx, instancex);
               }, 0.0F, 0.0F, 0.0F, meshed, pos, state, turned(model, quarters), 42L);
            }

            poseStack.popPose();
         } else {
            QuadInstance instance = new QuadInstance();
            instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);

            for (BlockStateModelPart part : SceneDraw.parts(model)) {
               for (Direction side : SIDES) {
                  for (BakedQuad quad : part.getQuads(side)) {
                     Vector3f normal = world.transformDirection(new Vector3f(quad.direction().getUnitVec3f())).normalize();
                     Direction shadeOverride = null;
                     float shade = diffuse(shadeOverride == null ? normal : world.transformDirection(new Vector3f(shadeOverride.getUnitVec3f())).normalize());
                     instance.setLightCoords(faceLight(meshed, quad, world, camera, normal, pos));
                     int grey = Math.round(shade * 255.0F);
                     instance.setColor(0xFF000000 | grey << 16 | grey << 8 | grey);
                     consumer.putBakedQuad(poseStack.last(), quad, instance);
                  }
               }
            }
         }
      }
   }

   private static ModelBlockRenderer tesselator(Minecraft minecraft) {
      boolean smooth = (Boolean)minecraft.options.ambientOcclusion().get();
      if (tesselator == null || tesselatorSmooth != smooth) {
         tesselator = new ModelBlockRenderer(smooth, false, minecraft.getBlockColors());
         tesselatorSmooth = smooth;
      }

      return tesselator;
   }

   private static void turnBack(PoseStack poseStack, int quarters) {
      poseStack.mulPose(Axis.YP.rotation(-quarters * (float) (Math.PI / 2)));
   }

   private static BlockLit.Kept kept(Minecraft minecraft, BlockStateModel model, BlockState state, BlockPos pos, int quarters, ClientLevel level) {
      long now = Util.getNanos();
      if (now - lastSweep > 1000000000L) {
         lastSweep = now;
         KEPT.values().removeIf(old -> now - old.used > 2000000000L);
      }

      BlockLit.KeptKey key = new BlockLit.KeptKey(model, state, pos.immutable(), quarters);
      Object cleared = ClearBlocks.hiddenNow();
      int hidden = HiddenBlocks.changes();
      BlockLit.Kept kept = KEPT.get(key);
      if (kept != null && kept.cleared == cleared && kept.hidden == hidden && now < kept.until) {
         kept.used = now;
         return kept;
      }

      if (kept == null && KEPT.size() >= 8192) {
         return null;
      }

      BlockLit.Kept made = new BlockLit.Kept(cleared, hidden, now + 500000000L - (long)(Math.random() * 5.0E8 / 4.0));
      tesselator(minecraft)
         .tesselateBlock(
            (offsetX, offsetY, offsetZ, quad, instance) -> made.quads.add(new BlockLit.KeptQuad(offsetX, offsetY, offsetZ, quad, copy(instance))),
            0.0F,
            0.0F,
            0.0F,
            BlockLit.AsMeshed.of(level),
            pos,
            state,
            turned(model, quarters),
            42L
         );
      made.used = now;
      KEPT.put(key, made);
      return made;
   }

   private static QuadInstance copy(QuadInstance instance) {
      QuadInstance copy = new QuadInstance();
      copy.setColor(-1);

      for (int vertex = 0; vertex < 4; vertex++) {
         copy.setColor(vertex, instance.getColor(vertex));
         copy.setLightCoords(vertex, instance.getLightCoords(vertex));
      }

      copy.setOverlayCoords(OverlayTexture.NO_OVERLAY);
      return copy;
   }

   private static int faceLight(BlockAndTintGetter level, BakedQuad quad, Matrix4f world, Vec3 camera, Vector3f normal, BlockPos pos) {
      if (camera != null) {
         Vector3f middle = new Vector3f();

         for (int vertex = 0; vertex < 4; vertex++) {
            middle.add(quad.position(vertex));
         }

         world.transformPosition(middle.div(4.0F));
         BlockPos front = BlockPos.containing(
            camera.x + middle.x + normal.x * 0.1F, camera.y + middle.y + normal.y * 0.1F, camera.z + middle.z + normal.z * 0.1F
         );
         if (open(level, front)) {
            return LightCoordsUtil.getLightCoords(level, front);
         }
      }

      BlockPos lit = pos.relative(Direction.getApproximateNearest(normal.x, normal.y, normal.z));
      return LightCoordsUtil.getLightCoords(level, open(level, lit) ? lit : pos);
   }

   private static boolean open(BlockAndTintGetter level, BlockPos pos) {
      return OpenLight.isOpen(pos) || !level.getBlockState(pos).isSolidRender();
   }

   private static float diffuse(Vector3f normal) {
      float up = normal.y * normal.y * (3.0F + normal.y) / 4.0F;
      return Math.min(1.0F, normal.x * normal.x * 0.6F + up + normal.z * normal.z * 0.8F);
   }

   private static BlockStateModel turned(BlockStateModel model, int quarters) {
      if (quarters == 0) {
         return model;
      }

      BlockStateModel[] turns = TURNED.computeIfAbsent(model, key -> new BlockStateModel[4]);
      if (turns[quarters] == null) {
         turns[quarters] = new BlockLit.Turned(model, quarters);
      }

      return turns[quarters];
   }

   private record AsMeshed(ClientLevel level) implements BlockAndTintGetter {
      private static BlockLit.AsMeshed last;

      static BlockLit.AsMeshed of(ClientLevel level) {
         BlockLit.AsMeshed view = last;
         if (view == null || view.level != level) {
            view = new BlockLit.AsMeshed(level);
            last = view;
         }

         return view;
      }

      public BlockState getBlockState(BlockPos pos) {
         return ClearBlocks.hides(pos) ? Blocks.AIR.defaultBlockState() : this.level.getBlockState(pos);
      }

      public FluidState getFluidState(BlockPos pos) {
         return ClearBlocks.hides(pos) ? Fluids.EMPTY.defaultFluidState() : this.level.getFluidState(pos);
      }

      public BlockEntity getBlockEntity(BlockPos pos) {
         return this.level.getBlockEntity(pos);
      }

      public CardinalLighting cardinalLighting() {
         return this.level.cardinalLighting();
      }

      public LevelLightEngine getLightEngine() {
         return this.level.getLightEngine();
      }

      public int getBlockTint(BlockPos pos, ColorResolver resolver) {
         return this.level.getBlockTint(pos, resolver);
      }

      public int getHeight() {
         return this.level.getHeight();
      }

      public int getMinY() {
         return this.level.getMinY();
      }
   }

   private static final class Kept {
      private final Object cleared;
      private final int hidden;
      private final long until;
      private long used;
      private final List<BlockLit.KeptQuad> quads = new ArrayList<>();

      private Kept(Object cleared, int hidden, long until) {
         this.cleared = cleared;
         this.hidden = hidden;
         this.until = until;
      }

      void replay(Pose pose, VertexConsumer consumer) {
         for (BlockLit.KeptQuad kept : this.quads) {
            Pose at = pose;
            if (kept.x != 0.0F || kept.y != 0.0F || kept.z != 0.0F) {
               at = pose.copy();
               at.pose().translate(kept.x, kept.y, kept.z);
            }

            consumer.putBakedQuad(at, kept.quad, kept.instance);
         }
      }
   }

   private record KeptKey(BlockStateModel model, BlockState state, BlockPos pos, int quarters) {
   }

   private record KeptQuad(float x, float y, float z, BakedQuad quad, QuadInstance instance) {
   }

   private record Turned(BlockStateModel model, int quarters) implements BlockStateModel {
      public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
         List<BlockStateModelPart> parts = new ArrayList<>();
         this.model.collectParts(random, parts);

         for (BlockStateModelPart part : parts) {
            output.add(new BlockLit.TurnedPart(part, this.quarters));
         }
      }

      public Baked particleMaterial() {
         return this.model.particleMaterial();
      }

      public int materialFlags() {
         return this.model.materialFlags();
      }
   }

   private static final class TurnedPart implements BlockStateModelPart {
      private final BlockStateModelPart part;
      private final int quarters;
      private final Map<Direction, List<BakedQuad>> sides = new EnumMap<>(Direction.class);
      private List<BakedQuad> unsided;

      private TurnedPart(BlockStateModelPart part, int quarters) {
         this.part = part;
         this.quarters = quarters;
      }

      public List<BakedQuad> getQuads(Direction side) {
         if (side == null) {
            if (this.unsided == null) {
               this.unsided = this.turn(this.part.getQuads(null));
            }

            return this.unsided;
         } else {
            return this.sides.computeIfAbsent(side, key -> this.turn(this.part.getQuads(this.turnBack(key))));
         }
      }

      private Direction turnBack(Direction side) {
         Direction back = side;

         for (int i = 0; i < this.quarters; i++) {
            back = back.getAxis().isHorizontal() ? back.getClockWise() : back;
         }

         return back;
      }

      private List<BakedQuad> turn(List<BakedQuad> quads) {
         List<BakedQuad> turned = new ArrayList<>(quads.size());
         float cos = Mth.cos(this.quarters * (float) (Math.PI / 2));
         float sin = Mth.sin(this.quarters * (float) (Math.PI / 2));

         for (BakedQuad quad : quads) {
            Vector3fc[] corners = new Vector3fc[4];

            for (int vertex = 0; vertex < corners.length; vertex++) {
               Vector3fc position = quad.position(vertex);
               float x = position.x() - 0.5F;
               float z = position.z() - 0.5F;
               corners[vertex] = new Vector3f(
                  Math.round((cos * x + sin * z) * 100000.0F) / 100000.0F + 0.5F, position.y(), Math.round((-sin * x + cos * z) * 100000.0F) / 100000.0F + 0.5F
               );
            }

            Vector3fc facing = quad.direction().getUnitVec3f();
            Direction side = Direction.getApproximateNearest(cos * facing.x() + sin * facing.z(), facing.y(), -sin * facing.x() + cos * facing.z());
            turned.add(
               new BakedQuad(
                  corners[0],
                  corners[1],
                  corners[2],
                  corners[3],
                  quad.packedUV0(),
                  quad.packedUV1(),
                  quad.packedUV2(),
                  quad.packedUV3(),
                  side,
                  quad.materialInfo()
               )
            );
         }

         return turned;
      }

      public boolean useAmbientOcclusion() {
         return this.part.useAmbientOcclusion();
      }

      public Baked particleMaterial() {
         return this.part.particleMaterial();
      }

      public int materialFlags() {
         return this.part.materialFlags();
      }
   }
}
