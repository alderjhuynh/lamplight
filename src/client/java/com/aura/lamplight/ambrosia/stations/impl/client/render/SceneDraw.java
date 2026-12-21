package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

public final class SceneDraw {
   private static final int[] NO_TINTS = new int[0];
   private static final ItemStackRenderState ITEM = new ItemStackRenderState();
   private static final RandomSource RANDOM = RandomSource.create();
   private static final List<BlockStateModelPart> PARTS = new ArrayList<>();
   private static boolean thingAtStation;

   private SceneDraw() {
   }

   public static TextureAtlasSprite blockSprite(Identifier id) {
      return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(id);
   }

   public static TextureAtlasSprite sprite(Identifier id) {
      AtlasManager atlases = Minecraft.getInstance().getAtlasManager();
      TextureAtlas blocks = atlases.getAtlasOrThrow(AtlasIds.BLOCKS);
      TextureAtlasSprite sprite = blocks.getSprite(id);
      if (sprite != blocks.missingSprite()) {
         return sprite;
      }

      TextureAtlas items = atlases.getAtlasOrThrow(AtlasIds.ITEMS);
      TextureAtlasSprite item = items.getSprite(id);
      return item != items.missingSprite() ? item : sprite;
   }

   public static RenderType sheet(TextureAtlasSprite sprite, boolean translucent) {
      return sheet(sprite.atlasLocation(), translucent);
   }

   public static RenderType sheet(Identifier atlas, boolean translucent) {
      if (atlas.equals(TextureAtlas.LOCATION_BLOCKS)) {
         return translucent ? StationsRenderTypes.translucentCullBlockSheet() : StationsRenderTypes.cutoutBlockSheet();
      } else {
         return translucent ? RenderTypes.entityTranslucentCullItemTarget(atlas) : RenderTypes.entityCutout(atlas);
      }
   }

   public static BlockStateModel blockModel(BlockState state) {
      return Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
   }

   public static BlockStateModel missingModel() {
      return Minecraft.getInstance().getModelManager().getBlockStateModelSet().missingModel();
   }

   public static boolean isTranslucent(BlockStateModel model) {
      return model.hasMaterialFlag(1);
   }

   public static List<BlockStateModelPart> parts(BlockStateModel model) {
      PARTS.clear();
      RANDOM.setSeed(42L);
      model.collectParts(RANDOM, PARTS);
      return PARTS;
   }

   public static void forEachQuad(BlockStateModel model, Consumer<BakedQuad> action) {
      for (BlockStateModelPart part : parts(model)) {
         for (Direction side : Direction.values()) {
            part.getQuads(side).forEach(action);
         }

         part.getQuads(null).forEach(action);
      }
   }

   public static void model(Pose pose, VertexConsumer consumer, BlockStateModel model, int light, int overlay) {
      BufferSubmits.putBlockModel(pose, consumer, parts(model), NO_TINTS, -1, light, overlay);
   }

   public static void model(Pose pose, Function<Identifier, VertexConsumer> sheets, BlockStateModel model, int light, int overlay) {
      List<Identifier> atlases = new ArrayList<>(1);
      forEachQuad(model, quad -> {
         Identifier atlasx = quad.materialInfo().sprite().atlasLocation();
         if (!atlases.contains(atlasx)) {
            atlases.add(atlasx);
         }
      });
      if (atlases.size() <= 1) {
         model(pose, sheets.apply(atlases.isEmpty() ? TextureAtlas.LOCATION_BLOCKS : atlases.getFirst()), model, light, overlay);
      } else {
         QuadInstance instance = new QuadInstance();
         instance.setLightCoords(light);
         instance.setOverlayCoords(overlay);
         instance.setColor(-1);

         for (Identifier atlas : atlases) {
            VertexConsumer consumer = sheets.apply(atlas);
            forEachQuad(model, quad -> {
               if (quad.materialInfo().sprite().atlasLocation().equals(atlas)) {
                  consumer.putBakedQuad(pose, quad, instance);
               }
            });
         }
      }
   }

   public static void item(
      ItemStack stack, ItemDisplayContext context, int light, int overlay, PoseStack poseStack, SceneBuffers buffers, @Nullable Level level, int seed
   ) {
      if (!stack.isEmpty()) {
         resolve(ITEM, stack, context, level, seed);
         ITEM.submit(poseStack, buffers.submits(), light, overlay, 0);
      }
   }

   public static boolean isThingAtStation() {
      return thingAtStation;
   }

   public static void resolve(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, @Nullable Level level, int seed) {
      thingAtStation = context == ItemDisplayContext.FIXED;

      try {
         Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, context, level, null, seed);
      } finally {
         thingAtStation = false;
      }
   }

   public static ItemStackRenderState itemState(ItemStack stack, ItemDisplayContext context, @Nullable Level level, int seed) {
      resolve(ITEM, stack, context, level, seed);
      return ITEM;
   }

   public static boolean isGui3d(ItemStack stack, ItemDisplayContext context, @Nullable Level level, int seed) {
      if (stack.isEmpty()) {
         return false;
      }

      TrackingItemStackRenderState state = new TrackingItemStackRenderState();
      resolve(state, stack, context, level, seed);
      return state.usesBlockLight() || isSpecial(state);
   }

   public static boolean isSpecial(TrackingItemStackRenderState state) {
      for (Object element : (List)state.getModelIdentity()) {
         if (element instanceof SpecialModelWrapper) {
            return true;
         }
      }

      return false;
   }

   public static void text(SceneBuffers buffers, String text, float x, float y, int color, Matrix4fc matrix, DisplayMode mode, int light) {
      text(buffers, text, x, y, color, matrix, mode, 0, light);
   }

   public static void text(
      final SceneBuffers buffers, String text, float x, float y, int color, final Matrix4fc matrix, final DisplayMode mode, int background, final int light
   ) {
      Minecraft.getInstance().font.prepareText(text, x, y, color, false, background).visit(new GlyphVisitor() {
         public void acceptRenderable(TextRenderable renderable) {
            renderable.render(matrix, buffers.getBuffer(renderable.renderType(mode)), light, false);
         }
      });
   }
}
