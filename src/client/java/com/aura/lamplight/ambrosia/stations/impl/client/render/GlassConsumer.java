package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;

final class GlassConsumer implements VertexConsumer {
   private final VertexConsumer delegate;
   private final float clarity;

   GlassConsumer(VertexConsumer delegate, float clarity) {
      this.delegate = delegate;
      this.clarity = clarity;
   }

   private float keep(float px, float py, float pz, float nx, float ny, float nz) {
      float length = (float)Math.sqrt(px * px + py * py + pz * pz);
      float facing = length < 1.0E-5F ? 1.0F : Math.abs(px * nx + py * ny + pz * nz) / length;
      float grazing = 1.0F - Math.min(1.0F, facing);
      return 1.0F - this.clarity * (1.0F - grazing * grazing);
   }

   public void addVertex(float px, float py, float pz, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
      int alphaValue = Math.round((color >>> 24) * this.keep(px, py, pz, nx, ny, nz));
      this.delegate.addVertex(px, py, pz, alphaValue << 24 | color & 16777215, u, v, overlay, light, nx, ny, nz);
   }

   public VertexConsumer addVertex(float px, float py, float pz) {
      this.delegate.addVertex(px, py, pz);
      return this;
   }

   public VertexConsumer setColor(int red, int green, int blue, int alphaValue) {
      this.delegate.setColor(red, green, blue, Math.round(alphaValue * (1.0F - this.clarity)));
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

   public VertexConsumer setNormal(float nx, float ny, float nz) {
      this.delegate.setNormal(nx, ny, nz);
      return this;
   }
}
