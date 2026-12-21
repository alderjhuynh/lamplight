package com.aura.lamplight.ambrosia.stations.impl.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.aura.lamplight.ambrosia.stations.impl.body.BodyMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.model.object.book.BookModel.State;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3fc;

final class BookRenderer {
   private static final float SCALE = 0.7F;
   private static final float PAGE_EVERY = 4.5F;
   private static final float PAGE_TURNS = 0.17F;
   private static BookModel model;

   private BookRenderer() {
   }

   static void reload() {
      model = null;
   }

   static void draw(PoseStack poseStack, SubmitNodeCollector collector, int light, float yaw, BodyAnimation animation) {
      if (model == null) {
         model = new BookModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.BOOK));
      }

      Vector3fc at = animation.bookAt();
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
      poseStack.scale(0.05859375F, 0.05859375F, 0.05859375F);
      poseStack.translate(at.x(), at.y(), at.z());
      poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
      poseStack.mulPose(Axis.ZP.rotationDegrees(animation.bookTilt()));
      float scale = 11.2F * animation.bookSize();
      poseStack.scale(scale, scale, scale);
      float open = animation.bookOpen();
      float page = animation.clock() / 4.5F;
      float turned = BodyMath.smoothstep(0.0F, 0.17F, page - Mth.floor(page)) * BodyMath.smoothstep(0.9F, 1.0F, open);
      State state = State.forAnimation(animation.clock() * 20.0F, Mth.lerp(turned, 0.03F, 0.97F), 0.97F, open);
      collector.submitModel(model, state, poseStack, RenderTypes.entitySolid(animation.bookTexture()), light, OverlayTexture.NO_OVERLAY, 0, null);
      poseStack.popPose();
   }
}
