package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class ItemBars {
   private static final float WIDTH = 13.0F;
   private static final float HEIGHT = 2.0F;
   private static final float BELOW = 5.0F;
   private static final Identifier WHITE = Identifier.fromNamespaceAndPath("lamplight", "block/white");

   private ItemBars() {
   }

   static void paint(ItemStack stack, PoseStack poseStack, float pixel, float reach, SceneBuffers buffers) {
      if (!stack.isEmpty() && stack.isBarVisible()) {
         Matrix4f pose = poseStack.last().pose();
         Vector3f at = pose.getTranslation(new Vector3f());
         float unit = new Vector3f(pose.m00(), pose.m01(), pose.m02()).length();
         float distance = at.length();
         float nearer = 1.0F;
         if (distance > 1.0E-4F) {
            nearer = Math.max(distance * 0.1F, distance - reach * unit) / distance;
            at.mul(nearer);
         }

         float size = pixel * unit * nearer;
         Matrix4f matrix = new Matrix4f().translation(at).rotate(Minecraft.getInstance().gameRenderer.mainCamera().rotation()).scale(size, -size, size);
         TextureAtlasSprite white = SceneDraw.blockSprite(WHITE);
         VertexConsumer consumer = buffers.getBuffer(RenderTypes.text(TextureAtlas.LOCATION_BLOCKS));
         float left = -6.5F;
         float filled = left + stack.getBarWidth();
         rect(consumer, matrix, white, left, 5.0F, filled, 6.0F, 0xFF000000 | stack.getBarColor());
         rect(consumer, matrix, white, filled, 5.0F, left + 13.0F, 6.0F, -16777216);
         rect(consumer, matrix, white, left, 6.0F, left + 13.0F, 7.0F, -16777216);
      }
   }

   private static void rect(VertexConsumer consumer, Matrix4f matrix, TextureAtlasSprite white, float x0, float y0, float x1, float y1, int argb) {
      if (!(x1 <= x0)) {
         int a = argb >>> 24;
         int r = argb >> 16 & 0xFF;
         int g = argb >> 8 & 0xFF;
         int b = argb & 0xFF;
         int light = 15728880;
         consumer.addVertex(matrix, x0, y0, 0.0F).setColor(r, g, b, a).setUv(white.getU0(), white.getV0()).setLight(light);
         consumer.addVertex(matrix, x0, y1, 0.0F).setColor(r, g, b, a).setUv(white.getU0(), white.getV1()).setLight(light);
         consumer.addVertex(matrix, x1, y1, 0.0F).setColor(r, g, b, a).setUv(white.getU1(), white.getV1()).setLight(light);
         consumer.addVertex(matrix, x1, y0, 0.0F).setColor(r, g, b, a).setUv(white.getU1(), white.getV0()).setLight(light);
      }
   }
}
