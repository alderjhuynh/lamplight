package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Vector3fc;

final class LitFaces implements VertexConsumer {
   private static final int FLOATS = 8;
   private final VertexConsumer delegate;
   private final Vector3fc light;
   private final float[] vertices = new float[32];
   private final int[] packed = new int[12];
   private int count;
   private boolean pending;
   private float x;
   private float y;
   private float z;
   private int color = -1;
   private float u;
   private float v;
   private int overlay;
   private int lightmap;

   LitFaces(VertexConsumer delegate, Vector3fc light) {
      this.delegate = delegate;
      this.light = light;
   }

   public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
      this.finishPending(0.0F, 1.0F, 0.0F);
      int at = this.count * 8;
      this.vertices[at] = x;
      this.vertices[at + 1] = y;
      this.vertices[at + 2] = z;
      this.vertices[at + 3] = u;
      this.vertices[at + 4] = v;
      this.vertices[at + 5] = normalX;
      this.vertices[at + 6] = normalY;
      this.vertices[at + 7] = normalZ;
      this.packed[this.count * 3] = color;
      this.packed[this.count * 3 + 1] = overlay;
      this.packed[this.count * 3 + 2] = light;
      if (++this.count == 4) {
         this.flush();
      }
   }

   private void flush() {
      this.count = 0;
      float facing = 0.0F;

      for (int i = 0; i < 4; i++) {
         int at = i * 8;
         facing += this.vertices[at + 5] * this.light.x() + this.vertices[at + 6] * this.light.y() + this.vertices[at + 7] * this.light.z();
      }

      if (!(facing <= 0.0F)) {
         for (int i = 0; i < 4; i++) {
            int at = i * 8;
            this.delegate
               .addVertex(
                  this.vertices[at],
                  this.vertices[at + 1],
                  this.vertices[at + 2],
                  this.packed[i * 3],
                  this.vertices[at + 3],
                  this.vertices[at + 4],
                  this.packed[i * 3 + 1],
                  this.packed[i * 3 + 2],
                  this.vertices[at + 5],
                  this.vertices[at + 6],
                  this.vertices[at + 7]
               );
         }
      }
   }

   private void finishPending(float normalX, float normalY, float normalZ) {
      if (this.pending) {
         this.pending = false;
         this.addVertex(this.x, this.y, this.z, this.color, this.u, this.v, this.overlay, this.lightmap, normalX, normalY, normalZ);
      }
   }

   public VertexConsumer addVertex(float x, float y, float z) {
      this.finishPending(0.0F, 1.0F, 0.0F);
      this.pending = true;
      this.x = x;
      this.y = y;
      this.z = z;
      return this;
   }

   public VertexConsumer setColor(int red, int green, int blue, int alpha) {
      this.color = alpha << 24 | red << 16 | green << 8 | blue;
      return this;
   }

   public VertexConsumer setColor(int argb) {
      return this.setColor(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24);
   }

   public VertexConsumer setUv(float u, float v) {
      this.u = u;
      this.v = v;
      return this;
   }

   public VertexConsumer setUv1(int u, int v) {
      this.overlay = u & 65535 | v << 16;
      return this;
   }

   public VertexConsumer setUv2(int u, int v) {
      this.lightmap = u & 65535 | v << 16;
      return this;
   }

   public VertexConsumer setLineWidth(float width) {
      return this;
   }

   public VertexConsumer setNormal(float x, float y, float z) {
      this.finishPending(x, y, z);
      return this;
   }
}
