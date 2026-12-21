package com.aura.lamplight.ambrosia.cookinganims.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.aura.lamplight.ambrosia.stations.api.client.NodePainter;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.impl.client.render.StationsRenderTypes;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class PanOil implements NodePainter {
   private static final Identifier SPRITE = CookingAnims.id("block/oil_film");
   private static final float SPREAD = 1.3F;
   private static final float GROW = 2.5F;
   private static final float DRY = 1.5F;
   private static final float SHIMMER = 0.12F;
   private float[][] places = new float[0][];
   private float size;
   private float amount;
   private float clock;

   void lay(float[][] places, float size) {
      this.places = places;
      this.size = size;
   }

   void frame(float dt, boolean frying) {
      this.clock += dt;
      this.amount = Clamp.clamp(this.amount + (frying ? dt / 2.5F : -dt / 1.5F), 0.0F, 1.0F);
   }

   public void paint(PoseStack poseStack, SceneBuffers buffers, int light) {
      if (!(this.amount <= 0.0F) && this.places.length != 0) {
         VertexConsumer consumer = buffers.getBuffer(StationsRenderTypes.translucentCullBlockSheet());
         TextureAtlasSprite sprite = SceneDraw.blockSprite(SPRITE);
         float grown = Mth.sqrt(this.amount);

         for (int i = 0; i < this.places.length; i++) {
            float half = this.size * 1.3F * 0.5F * (0.55F + 0.45F * grown);
            float shimmer = 0.88F + 0.12F * Mth.sin(this.clock * 2.6F + i * 1.9F);
            int alpha = Clamp.clamp(Math.round(255.0F * this.amount * shimmer), 0, 255);
            poseStack.pushPose();
            poseStack.translate(this.places[i][0], 0.0F, this.places[i][1]);
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F * i));
            quad(consumer, poseStack.last(), sprite, half, alpha, light);
            poseStack.popPose();
         }
      }
   }

   private static void quad(VertexConsumer consumer, Pose pose, TextureAtlasSprite sprite, float half, int alpha, int light) {
      float u0 = sprite.getU0();
      float u1 = sprite.getU1();
      float v0 = sprite.getV0();
      float v1 = sprite.getV1();
      vertex(consumer, pose, -half, -half, u0, v0, alpha, light);
      vertex(consumer, pose, -half, half, u0, v1, alpha, light);
      vertex(consumer, pose, half, half, u1, v1, alpha, light);
      vertex(consumer, pose, half, -half, u1, v0, alpha, light);
   }

   private static void vertex(VertexConsumer consumer, Pose pose, float x, float z, float u, float v, int alpha, int light) {
      consumer.addVertex(pose, x, 0.0F, z)
         .setColor(255, 255, 255, alpha)
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(light)
         .setNormal(pose, 0.0F, 1.0F, 0.0F);
   }
}
