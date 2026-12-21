package com.aura.lamplight.ambrosia.stations.impl.client.scene;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.impl.client.render.BufferSubmits;
import com.aura.lamplight.ambrosia.stations.impl.client.render.StationsRenderTypes;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneRenderer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class PlacedShape implements Placing.Shape {
   private static final float THINNEST = 0.012F;
   private static final float SOLID_SIZE = 0.8F;
   private static final Map<Object, PlacedShape> CACHE = new ConcurrentHashMap<>();
   private static final Map<Object, PlacedShape> MODELLED = new ConcurrentHashMap<>();
   private static final Map<BlockStateModel, Boolean> SHOWS = new ConcurrentHashMap<>();
   private final BlockStateModel model;
   private final BlockState block;
   private final boolean translucent;
   private final Vector3f center;
   private final Vector3f half;
   private final float unit;
   private final int light;
   private final boolean flame;
   private final ItemDisplayContext context;
   private final Vector3f hitHalf;
   private final Quaternionf hitTurn;
   private static final int FIT_STEP = 1;
   private static final float FIT_GAIN = 0.9F;
   private static final float FIT_OVER = 1.03F;

   private PlacedShape(BlockStateModel model, BlockState block, PlacedShape.Box3 box, int light, boolean flame, ItemDisplayContext context) {
      this(model, block, box, null, light, flame, context);
   }

   private PlacedShape(BlockStateModel model, BlockState block, PlacedShape.Box3 box, PlacedShape.Fit fit, int light, boolean flame, ItemDisplayContext context) {
      this.context = context;
      this.model = model;
      this.block = block;
      this.translucent = block != null && SceneDraw.isTranslucent(model);
      this.center = new Vector3f(box.min).add(box.max).mul(0.5F);
      this.half = new Vector3f(box.max).sub(box.min).mul(0.5F).max(new Vector3f(0.012F));
      float longest = Math.max(this.half.x, Math.max(this.half.y, this.half.z));
      boolean solid = Math.min(this.half.x, Math.min(this.half.y, this.half.z)) > longest * 0.6F;
      this.unit = (solid ? 0.8F : 1.0F) * 0.5F / longest;
      this.light = light;
      this.flame = flame;
      this.hitHalf = fit == null ? new Vector3f(this.half) : new Vector3f(fit.half()).max(new Vector3f(0.012F));
      this.hitTurn = fit == null ? new Quaternionf() : new Quaternionf(fit.turn());
   }

   static void clearCache() {
      CACHE.clear();
      MODELLED.clear();
      SHOWS.clear();
   }

   public static PlacedShape of(ItemStack stack, ClientLevel level, boolean blockModels) {
      return of(stack, level, blockModels, true);
   }

   public static PlacedShape of(ItemStack stack, ClientLevel level, boolean blockModels, boolean framePose) {
      TrackingItemStackRenderState icon = new TrackingItemStackRenderState();
      SceneDraw.resolve(icon, stack, ItemDisplayContext.FIXED, level, 0);
      boolean special = SceneDraw.isSpecial(icon);
      boolean gui3d = icon.usesBlockLight() || special;
      BlockState state = stack.getItem() instanceof BlockItem item ? item.getBlock().defaultBlockState() : null;
      if (state != null && state.hasProperty(BlockStateProperties.LIT)) {
         state = (BlockState)state.setValue(BlockStateProperties.LIT, true);
      }

      int light = state == null ? 0 : state.getLightEmission();
      boolean flame = state != null && (state.getBlock() instanceof TorchBlock || state.getBlock() instanceof AbstractCandleBlock);
      if (blockModels && standsAsBlock(stack, gui3d, state)) {
         BlockStateModel model = SceneDraw.blockModel(state);
         BlockState shown = state;
         return CACHE.computeIfAbsent(model, key -> new PlacedShape(model, shown, blockBox(model), light, flame, ItemDisplayContext.FIXED));
      } else if (!framePose && gui3d && !special) {
         TrackingItemStackRenderState modelled = new TrackingItemStackRenderState();
         Minecraft.getInstance().getItemModelResolver().updateForTopItem(modelled, stack, ItemDisplayContext.NONE, level, null, 0);
         return MODELLED.computeIfAbsent(
            new ArrayList((List)modelled.getModelIdentity()),
            key -> new PlacedShape(null, null, itemBox(measure(stack, ItemDisplayContext.NONE, level), false), light, flame, ItemDisplayContext.NONE)
         );
      } else {
         return CACHE.computeIfAbsent(new ArrayList((List)icon.getModelIdentity()), key -> {
            List<float[]> quads = measure(stack, ItemDisplayContext.FIXED, level);
            PlacedShape.Box3 box = itemBox(quads, !gui3d);
            return new PlacedShape(null, null, box, gui3d ? null : flatFit(quads, box), light, flame, ItemDisplayContext.FIXED);
         });
      }
   }

   private static boolean standsAsBlock(ItemStack stack, boolean gui3d, BlockState state) {
      return state != null
         && !gui3d
         && !stack.getItem().getDescriptionId().startsWith("item.")
         && state.getRenderShape() == RenderShape.MODEL
         && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
         && shows(SceneDraw.blockModel(state));
   }

   private static boolean shows(BlockStateModel model) {
      return SHOWS.computeIfAbsent(model, key -> {
         boolean[] shown = new boolean[]{false};
         Set<TextureAtlasSprite> seen = new HashSet<>();
         SceneDraw.forEachQuad(key, quad -> {
            if (!shown[0] && seen.add(quad.materialInfo().sprite()) && drawn(quad.materialInfo().sprite())) {
               shown[0] = true;
            }
         });
         return shown[0];
      });
   }

   private static boolean drawn(TextureAtlasSprite sprite) {
      SpriteContents contents = sprite.contents();

      for (int y = 0; y < contents.height(); y++) {
         for (int x = 0; x < contents.width(); x++) {
            if (!contents.isTransparent(0, x, y)) {
               return true;
            }
         }
      }

      return false;
   }

   private static PlacedShape.Box3 blockBox(BlockStateModel model) {
      PlacedShape.Box3 box = new PlacedShape.Box3();
      SceneDraw.forEachQuad(model, quad -> {
         for (int vertex = 0; vertex < 4; vertex++) {
            box.add(quad.position(vertex));
         }
      });
      return box.orElse(0.0F, 1.0F);
   }

   private static List<float[]> measure(ItemStack stack, ItemDisplayContext context, ClientLevel level) {
      List<float[]> quads = new ArrayList<>();
      PlacedShape.QuadCollector collector = new PlacedShape.QuadCollector(quads);
      SceneDraw.item(stack, context, 0, OverlayTexture.NO_OVERLAY, new PoseStack(), type -> collector, level, 0);
      collector.finish();
      return quads;
   }

   private static boolean isBigFace(float[] quad, Vector3fc bigFacing) {
      return Math.abs(quad[12] * bigFacing.x() + quad[13] * bigFacing.y() + quad[14] * bigFacing.z()) > 0.99F;
   }

   private static Vector3f bigFacing(List<float[]> quads) {
      Vector3f best = new Vector3f(0.0F, 0.0F, 1.0F);
      float bestArea = -1.0F;

      for (float[] quad : quads) {
         Vector3f a = new Vector3f(quad[3] - quad[0], quad[4] - quad[1], quad[5] - quad[2]);
         Vector3f b = new Vector3f(quad[9] - quad[0], quad[10] - quad[1], quad[11] - quad[2]);
         float area = a.cross(b).length();
         if (area > bestArea) {
            bestArea = area;
            best.set(quad[12], quad[13], quad[14]);
         }
      }

      return best.lengthSquared() > 0.0F ? best.normalize() : best;
   }

   private static PlacedShape.Fit flatFit(List<float[]> quads, PlacedShape.Box3 box) {
      List<Vector3f> points = new ArrayList<>();
      Vector3f big = bigFacing(quads);

      for (float[] quad : quads) {
         if (!isBigFace(quad, big)) {
            for (int corner = 0; corner < 4; corner++) {
               points.add(new Vector3f(quad[corner * 3], quad[corner * 3 + 1], quad[corner * 3 + 2]));
            }
         }
      }

      if (points.size() >= 3 && !box.isEmpty()) {
         Vector3f size = new Vector3f(box.max).sub(box.min);
         Vector3f middle = new Vector3f(box.min).add(box.max).mul(0.5F);
         int thin = size.x <= size.y && size.x <= size.z ? 0 : (size.y <= size.z ? 1 : 2);
         int a = thin == 0 ? 1 : 0;
         int b = thin == 2 ? 1 : 2;
         float squareArea = size.get(a) * size.get(b) / 4.0F;
         float bestArea = squareArea;
         float bestAngle = 0.0F;
         float bestU = size.get(a) / 2.0F;
         float bestV = size.get(b) / 2.0F;

         for (int degrees = 1; degrees < 90; degrees++) {
            float angle = (float)Math.toRadians(degrees);
            float cos = (float)Math.cos(angle);
            float sin = (float)Math.sin(angle);
            float most = 0.0F;
            float mostV = 0.0F;

            for (Vector3f point : points) {
               float du = point.get(a) - middle.get(a);
               float dv = point.get(b) - middle.get(b);
               most = Math.max(most, Math.abs(cos * du + sin * dv));
               mostV = Math.max(mostV, Math.abs(-sin * du + cos * dv));
            }

            if (most * mostV < bestArea) {
               bestArea = most * mostV;
               bestAngle = angle;
               bestU = most;
               bestV = mostV;
            }
         }

         if (bestAngle != 0.0F && !(bestArea > squareArea * 0.9F)) {
            float cos = (float)Math.cos(bestAngle);
            float sin = (float)Math.sin(bestAngle);
            float roomA = a == 1 ? size.get(a) / 2.0F * 1.03F : Float.MAX_VALUE;
            float roomB = b == 1 ? size.get(b) / 2.0F * 1.03F : Float.MAX_VALUE;
            if (bestU >= bestV) {
               bestU = Math.max(0.0F, Math.min(bestU, Math.min((roomA - sin * bestV) / cos, (roomB - cos * bestV) / sin)));
               bestV = Math.max(0.0F, Math.min(bestV, Math.min((roomA - cos * bestU) / sin, (roomB - sin * bestU) / cos)));
            } else {
               bestV = Math.max(0.0F, Math.min(bestV, Math.min((roomA - cos * bestU) / sin, (roomB - sin * bestU) / cos)));
               bestU = Math.max(0.0F, Math.min(bestU, Math.min((roomA - sin * bestV) / cos, (roomB - cos * bestV) / sin)));
            }

            if (!(bestU <= 0.0F) && !(bestV <= 0.0F)) {
               Vector3f half = new Vector3f();
               half.setComponent(a, bestU);
               half.setComponent(b, bestV);
               half.setComponent(thin, size.get(thin) / 2.0F);
               Matrix3f sides = new Matrix3f();
               Vector3f first = new Vector3f();
               first.setComponent(a, (float)Math.cos(bestAngle));
               first.setComponent(b, (float)Math.sin(bestAngle));
               Vector3f second = new Vector3f();
               second.setComponent(a, (float)(-Math.sin(bestAngle)));
               second.setComponent(b, (float)Math.cos(bestAngle));
               Vector3f across = new Vector3f();
               across.setComponent(thin, 1.0F);
               sides.setColumn(a, first);
               sides.setColumn(b, second);
               sides.setColumn(thin, across);
               if (sides.determinant() < 0.0F) {
                  sides.setColumn(thin, across.negate());
               }

               return new PlacedShape.Fit(new Quaternionf().setFromNormalized(sides), half);
            } else {
               return null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static PlacedShape.Box3 itemBox(List<float[]> quads, boolean edgesOnly) {
      Vector3f big = bigFacing(quads);
      PlacedShape.Box3 edges = new PlacedShape.Box3();
      PlacedShape.Box3 all = new PlacedShape.Box3();

      for (float[] quad : quads) {
         boolean bigFace = isBigFace(quad, big);

         for (int corner = 0; corner < 4; corner++) {
            Vector3f point = new Vector3f(quad[corner * 3], quad[corner * 3 + 1], quad[corner * 3 + 2]);
            all.add(point);
            if (!bigFace) {
               edges.add(point);
            }
         }
      }

      return (edgesOnly && !edges.isEmpty() ? edges : all).orElse(-0.5F, 0.5F);
   }

   public int light() {
      return this.light;
   }

   public boolean hasFlame() {
      return this.flame;
   }

   public boolean castsShadow() {
      return true;
   }

   public float modelScale(float size) {
      return size * this.unit;
   }

   @Override
   public boolean isFlat() {
      float longest = Math.max(this.half.x, Math.max(this.half.y, this.half.z));
      return this.block == null && Math.min(this.half.x, Math.min(this.half.y, this.half.z)) < longest * 0.2F;
   }

   public Vector3fc half() {
      return this.half;
   }

   public Vector3fc center() {
      return this.center;
   }

   public float longest() {
      return Math.max(this.half.x, Math.max(this.half.y, this.half.z));
   }

   public Vector3fc hitHalf() {
      return this.hitHalf;
   }

   public Quaternionfc hitTurn() {
      return this.hitTurn;
   }

   public PlacedPhysics.Solid solid() {
      return new PlacedPhysics.Solid(this.hitHalf, this.hitTurn, this.unit, this.isFlat());
   }

   @Override
   public Vector3f extents(Quaternionfc rotation, float size) {
      Matrix4f turn = new Matrix4f().rotation(new Quaternionf(rotation));
      float scale = this.modelScale(size);
      return new Vector3f(
            Math.abs(turn.m00()) * this.half.x + Math.abs(turn.m10()) * this.half.y + Math.abs(turn.m20()) * this.half.z,
            Math.abs(turn.m01()) * this.half.x + Math.abs(turn.m11()) * this.half.y + Math.abs(turn.m21()) * this.half.z,
            Math.abs(turn.m02()) * this.half.x + Math.abs(turn.m12()) * this.half.y + Math.abs(turn.m22()) * this.half.z
         )
         .mul(scale);
   }

   public void draw(ItemStack stack, PoseStack poseStack, SceneBuffers buffers, int packedLight, ClientLevel level, int seed) {
      Minecraft minecraft = Minecraft.getInstance();
      poseStack.pushPose();
      poseStack.translate(-this.center.x, -this.center.y, -this.center.z);
      if (this.block != null) {
         VertexConsumer consumer = buffers.getBuffer(
            this.translucent ? StationsRenderTypes.translucentCullBlockSheet() : StationsRenderTypes.cutoutBlockSheet()
         );
         int[] tints = minecraft.getBlockColors()
            .getTintSources(this.block)
            .stream()
            .mapToInt(source -> source == null ? -1 : source.color(this.block))
            .toArray();
         BufferSubmits.putBlockModel(poseStack.last(), consumer, SceneDraw.parts(this.model), tints, -1, packedLight, OverlayTexture.NO_OVERLAY);
      } else {
         SceneDraw.item(stack, this.context, packedLight, OverlayTexture.NO_OVERLAY, poseStack, SceneRenderer.solidItems(buffers), level, seed);
      }

      poseStack.popPose();
   }

   private static final class Box3 {
      final Vector3f min = new Vector3f(Float.MAX_VALUE);
      final Vector3f max = new Vector3f(-Float.MAX_VALUE);

      void add(Vector3fc point) {
         this.min.min(point);
         this.max.max(point);
      }

      boolean isEmpty() {
         return this.min.x > this.max.x;
      }

      PlacedShape.Box3 orElse(float low, float high) {
         if (this.isEmpty()) {
            this.add(new Vector3f(low));
            this.add(new Vector3f(high));
         }

         return this;
      }
   }

   private record Fit(Quaternionf turn, Vector3f half) {
   }

   private static final class QuadCollector implements VertexConsumer {
      private final List<float[]> quads;
      private float[] quad = new float[15];
      private int corner;

      private QuadCollector(List<float[]> quads) {
         this.quads = quads;
      }

      public VertexConsumer addVertex(float x, float y, float z) {
         if (this.corner == 4) {
            this.finish();
         }

         this.quad[this.corner * 3] = x;
         this.quad[this.corner * 3 + 1] = y;
         this.quad[this.corner * 3 + 2] = z;
         this.corner++;
         return this;
      }

      void finish() {
         if (this.corner == 4) {
            this.quads.add(this.quad);
         }

         this.quad = new float[15];
         this.corner = 0;
      }

      public VertexConsumer setNormal(float x, float y, float z) {
         this.quad[12] = x;
         this.quad[13] = y;
         this.quad[14] = z;
         return this;
      }

      public VertexConsumer setColor(int r, int g, int b, int a) {
         return this;
      }

      public VertexConsumer setColor(int color) {
         return this;
      }

      public VertexConsumer setUv(float u, float v) {
         return this;
      }

      public VertexConsumer setUv1(int u, int v) {
         return this;
      }

      public VertexConsumer setUv2(int u, int v) {
         return this;
      }

      public VertexConsumer setLineWidth(float width) {
         return this;
      }
   }
}
