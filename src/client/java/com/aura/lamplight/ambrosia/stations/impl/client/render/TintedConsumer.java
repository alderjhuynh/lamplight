package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;

public final class TintedConsumer implements VertexConsumer {
   private final VertexConsumer delegate;
   private final float red;
   private final float green;
   private final float blue;
   private final float alpha;

   public TintedConsumer(VertexConsumer delegate, int argb) {
      this.delegate = delegate;
      this.alpha = (argb >>> 24) / 255.0F;
      this.red = (argb >> 16 & 0xFF) / 255.0F;
      this.green = (argb >> 8 & 0xFF) / 255.0F;
      this.blue = (argb & 0xFF) / 255.0F;
   }

   public VertexConsumer addVertex(float x, float y, float z) {
      this.delegate.addVertex(x, y, z);
      return this;
   }

   public VertexConsumer setColor(int redValue, int greenValue, int blueValue, int alphaValue) {
      this.delegate
         .setColor(Math.round(redValue * this.red), Math.round(greenValue * this.green), Math.round(blueValue * this.blue), Math.round(alphaValue * this.alpha));
      return this;
   }

   public VertexConsumer setColor(int argb) {
      return this.setColor(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24);
   }

   public VertexConsumer setUv(float u, float v) {
      this.delegate.setUv(u, v);
      return this;
   }

   public VertexConsumer setUv1(int u, int v) {
      this.delegate.setUv1(u, v);
      return this;
   }

   public VertexConsumer setUv2(int u, int v) {
      this.delegate.setUv2(u, v);
      return this;
   }

   public VertexConsumer setLineWidth(float width) {
      this.delegate.setLineWidth(width);
      return this;
   }

   public VertexConsumer setNormal(float x, float y, float z) {
      this.delegate.setNormal(x, y, z);
      return this;
   }

   public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
      int tinted = Math.round((color >>> 24) * this.alpha) << 24
         | Math.round((color >> 16 & 0xFF) * this.red) << 16
         | Math.round((color >> 8 & 0xFF) * this.green) << 8
         | Math.round((color & 0xFF) * this.blue);
      this.delegate.addVertex(x, y, z, tinted, u, v, overlay, light, normalX, normalY, normalZ);
   }
}
