package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.MatrixUtil;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState.LeashState;
import net.minecraft.client.renderer.entity.state.EntityRenderState.ShadowPiece;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives.Group;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

public final class BufferSubmits implements SubmitNodeCollector {
   private static final Direction[] DIRECTIONS = Direction.values();
   private final SceneBuffers buffers;
   private final QuadInstance quad = new QuadInstance();
   private final @Nullable Consumer<Matrix4fc> itemPoses;

   public BufferSubmits(SceneBuffers buffers) {
      this(buffers, null);
   }

   private BufferSubmits(SceneBuffers buffers, @Nullable Consumer<Matrix4fc> itemPoses) {
      this.buffers = buffers;
      this.itemPoses = itemPoses;
   }

   public static void itemPoses(ItemStackRenderState state, Consumer<Matrix4fc> poses) {
      state.submit(new PoseStack(), new BufferSubmits(new RecordedBuffers(), poses), 0, 0, 0);
   }

   public OrderedSubmitNodeCollector order(int order) {
      return this;
   }

   public void submitShadow(PoseStack poseStack, float radius, List<ShadowPiece> pieces) {
   }

   public void submitNameTag(
      PoseStack poseStack, @Nullable Vec3 nameTagAttachment, int offset, Component name, boolean seeThrough, int lightCoords, CameraRenderState camera
   ) {
   }

   public void submitText(
      PoseStack poseStack,
      float x,
      float y,
      FormattedCharSequence string,
      boolean dropShadow,
      DisplayMode displayMode,
      int lightCoords,
      int color,
      int backgroundColor,
      int outlineColor
   ) {
      Font font = Minecraft.getInstance().font;
      Matrix4f pose = new Matrix4f(poseStack.last().pose());
      if (outlineColor == 0) {
         font.prepareText(string, x, y, color, dropShadow, false, backgroundColor).visit(this.glyphs(pose, displayMode, lightCoords));
      } else {
         font.prepare8xTextOutline(string, x, y, outlineColor).visit(this.glyphs(pose, DisplayMode.NORMAL, lightCoords));
         font.prepareText(string, x, y, color, false, false, 0).visit(this.glyphs(pose, DisplayMode.POLYGON_OFFSET, lightCoords));
      }
   }

   private GlyphVisitor glyphs(final Matrix4fc pose, final DisplayMode displayMode, final int lightCoords) {
      return new GlyphVisitor() {
         public void acceptRenderable(TextRenderable renderable) {
            renderable.render(pose, BufferSubmits.this.buffers.getBuffer(renderable.renderType(displayMode)), lightCoords, false);
         }
      };
   }

   public void submitFlame(PoseStack poseStack, EntityRenderState renderState, Quaternionf rotation) {
   }

   public void submitLeash(PoseStack poseStack, LeashState leashState) {
   }

   public <S> void submitModel(
      Model<? super S> model,
      S state,
      PoseStack poseStack,
      RenderType renderType,
      int lightCoords,
      int overlayCoords,
      int tintedColor,
      @Nullable TextureAtlasSprite sprite,
      int outlineColor,
      @Nullable CrumblingOverlay crumblingOverlay
   ) {
      VertexConsumer buffer = this.buffers.getBuffer(renderType);
      if (sprite != null) {
         buffer = sprite.wrap(buffer);
      }

      model.setupAnim(state);
      model.renderToBuffer(poseStack, buffer, lightCoords, overlayCoords, tintedColor);
   }

   public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState movingBlockRenderState, int outlineColor) {
   }

   public void submitBlockModel(
      PoseStack poseStack, RenderType renderType, List<BlockStateModelPart> parts, int[] tintLayers, int lightCoords, int overlayCoords, int outlineColor
   ) {
      putBlockModel(poseStack.last(), this.buffers.getBuffer(renderType), parts, tintLayers, -1, lightCoords, overlayCoords);
   }

   public static void putBlockModel(
      Pose pose, VertexConsumer buffer, List<BlockStateModelPart> parts, int[] tintLayers, int tint, int lightCoords, int overlayCoords
   ) {
      QuadInstance instance = new QuadInstance();
      instance.setLightCoords(lightCoords);
      instance.setOverlayCoords(overlayCoords);

      for (BlockStateModelPart part : parts) {
         for (Direction direction : DIRECTIONS) {
            for (BakedQuad quad : part.getQuads(direction)) {
               putBlockQuad(pose, quad, instance, tint, tintLayers, buffer);
            }
         }

         for (BakedQuad quad : part.getQuads(null)) {
            putBlockQuad(pose, quad, instance, tint, tintLayers, buffer);
         }
      }
   }

   private static void putBlockQuad(Pose pose, BakedQuad quad, QuadInstance instance, int tint, int[] tintLayers, VertexConsumer buffer) {
      int tintIndex = quad.materialInfo().tintIndex();
      boolean layered = tintIndex != -1 && tintIndex < tintLayers.length;
      instance.setColor(layered ? ARGB.multiply(tint, tintLayers[tintIndex]) : tint);
      buffer.putBakedQuad(pose, quad, instance);
   }

   public void submitBreakingBlockModel(PoseStack poseStack, List<BlockStateModelPart> parts, int progress) {
   }

   public void submitShapeOutline(PoseStack poseStack, VoxelShape shape, RenderType renderType, int color, float width, boolean afterTerrain) {
   }

   public void submitItem(
      PoseStack poseStack,
      ItemDisplayContext displayContext,
      int lightCoords,
      int overlayCoords,
      int outlineColor,
      int[] tintLayers,
      List<BakedQuad> quads,
      FoilType foilType
   ) {
      if (this.itemPoses != null) {
         this.itemPoses.accept(poseStack.last().pose());
      } else {
         Pose pose = poseStack.last();
         Pose decalPose = foilType == FoilType.SPECIAL ? foilDecalPose(displayContext, pose) : null;
         this.quad.setLightCoords(lightCoords);
         this.quad.setOverlayCoords(overlayCoords);

         for (BakedQuad baked : quads) {
            MaterialInfo material = baked.materialInfo();
            int tintIndex = material.tintIndex();
            this.quad.setColor(material.isTinted() && tintIndex < tintLayers.length ? tintLayers[tintIndex] : -1);
            this.buffers.getBuffer(material.itemRenderType()).putBakedQuad(pose, baked, this.quad);
            if (foilType != FoilType.NONE) {
               VertexConsumer glint = this.buffers.getBuffer(RenderTypes.glint());
               if (decalPose != null) {
                  glint = new SheetedDecalTextureGenerator(glint, decalPose, 0.0078125F);
               }

               glint.putBakedQuad(pose, baked, this.quad);
            }
         }
      }
   }

   private static Pose foilDecalPose(ItemDisplayContext context, Pose pose) {
      Pose decal = pose.copy();
      if (context == ItemDisplayContext.GUI) {
         MatrixUtil.mulComponentWise(decal.pose(), 0.5F);
      } else if (context.firstPerson()) {
         MatrixUtil.mulComponentWise(decal.pose(), 0.75F);
      }

      return decal;
   }

   public void submitCustomGeometry(PoseStack poseStack, RenderType renderType, CustomGeometryRenderer customGeometryRenderer) {
      customGeometryRenderer.render(poseStack.last(), this.buffers.getBuffer(renderType));
   }

   public void submitQuadParticleGroup(QuadParticleRenderState particles) {
   }

   public void submitGizmoPrimitives(Group group, CameraRenderState camera, boolean onTop) {
   }
}
