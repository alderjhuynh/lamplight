package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;

final class BackFaceConsumer implements VertexConsumer {
   private static final int FLOATS = 8;
   private final VertexConsumer delegate;
   private final float[][] quad = new float[4][8];
   private final int[][] packed = new int[4][3];
   private int count;
   private final float[] building = new float[8];
   private final int[] buildingPacked = new int[]{-1, 0, 0};

   BackFaceConsumer(VertexConsumer delegate) {
      this.delegate = delegate;
   }

   public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
      float[] vertex = this.quad[this.count];
      vertex[0] = x;
      vertex[1] = y;
      vertex[2] = z;
      vertex[3] = u;
      vertex[4] = v;
      vertex[5] = -normalX;
      vertex[6] = -normalY;
      vertex[7] = -normalZ;
      this.packed[this.count][0] = color;
      this.packed[this.count][1] = overlay;
      this.packed[this.count][2] = light;
      if (++this.count >= 4) {
         this.count = 0;

         for (int i = 3; i >= 0; i--) {
            float[] out = this.quad[i];
            this.delegate.addVertex(out[0], out[1], out[2], this.packed[i][0], out[3], out[4], this.packed[i][1], this.packed[i][2], out[5], out[6], out[7]);
         }
      }
   }

   public VertexConsumer addVertex(float x, float y, float z) {
      this.building[0] = x;
      this.building[1] = y;
      this.building[2] = z;
      return this;
   }

   public VertexConsumer setColor(int red, int green, int blue, int alpha) {
      this.buildingPacked[0] = (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
      return this;
   }

   public VertexConsumer setColor(int argb) {
      return this.setColor(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24);
   }

   public VertexConsumer setUv(float u, float v) {
      this.building[3] = u;
      this.building[4] = v;
      return this;
   }

   public VertexConsumer setUv1(int u, int v) {
      this.buildingPacked[1] = u & 65535 | v << 16;
      return this;
   }

   public VertexConsumer setUv2(int u, int v) {
      this.buildingPacked[2] = u & 65535 | v << 16;
      return this;
   }

   public VertexConsumer setLineWidth(float width) {
      return this;
   }

   public VertexConsumer setNormal(float x, float y, float z) {
      this.addVertex(
         this.building[0],
         this.building[1],
         this.building[2],
         this.buildingPacked[0],
         this.building[3],
         this.building[4],
         this.buildingPacked[1],
         this.buildingPacked[2],
         x,
         y,
         z
      );
      return this;
   }
}
