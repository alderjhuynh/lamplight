package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.api.scene.PlaceSurface;
import java.util.List;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class SceneLitConsumer implements VertexConsumer {
   private static final float PAST = 0.05F;
   private static final float PIECE = 1.5F;
   private static final int MOST_PIECES = 10;
   private static final int FULL = 240;
   private final VertexConsumer delegate;
   private final Matrix4f toStation;
   private final Matrix3f normalToStation;
   private final List<float[]> lights;
   private final List<PlaceSurface> surfaces;
   private final Vector3f position = new Vector3f();
   private final Vector3f normal = new Vector3f();

   SceneLitConsumer(VertexConsumer delegate, Matrix4f toStation, Matrix3f normalToStation, List<float[]> lights, List<PlaceSurface> surfaces) {
      this.delegate = delegate;
      this.toStation = toStation;
      this.normalToStation = normalToStation;
      this.lights = lights;
      this.surfaces = surfaces;
   }

   public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
      this.delegate.addVertex(x, y, z, color, u, v, overlay, this.lit(x, y, z, light, normalX, normalY, normalZ), normalX, normalY, normalZ);
   }

   private int lit(float x, float y, float z, int light, float normalX, float normalY, float normalZ) {
      this.toStation.transformPosition(this.position.set(x, y, z));
      this.normalToStation.transform(this.normal.set(normalX, normalY, normalZ));
      if (this.normal.lengthSquared() > 1.0E-8F) {
         this.normal.normalize();
      }

      float block = light & 65535;

      for (float[] source : this.lights) {
         block = Math.max(block, this.levelFrom(source) * 16.0F);
      }

      return Math.min(240, Math.round(block)) | light & -65536;
   }

   public void putBakedQuad(Pose pose, BakedQuad quad, QuadInstance instance) {
      Vector3f normal = pose.transformNormal(quad.direction().getUnitVec3f(), new Vector3f());
      int emission = quad.materialInfo().lightEmission();
      int overlay = instance.overlayCoords();
      float[][] corner = new float[4][];

      for (int k = 0; k < 4; k++) {
         Vector3f position = pose.pose().transformPosition(quad.position(k), new Vector3f());
         int color = instance.getColor(k);
         int light = instance.getLightCoordsWithEmission(k, emission);
         long uv = quad.packedUV(k);
         corner[k] = new float[]{
            position.x(),
            position.y(),
            position.z(),
            (color >> 16 & 0xFF) / 255.0F,
            (color >> 8 & 0xFF) / 255.0F,
            (color & 0xFF) / 255.0F,
            UVPair.unpackU(uv),
            UVPair.unpackV(uv),
            light & 65535,
            light >>> 16 & 65535,
            (color >>> 24) / 255.0F
         };
      }

      int across = this.pieces(corner[0], corner[1]);
      int down = this.pieces(corner[0], corner[3]);
      float[] point = new float[11];

      for (int i = 0; i < across; i++) {
         for (int j = 0; j < down; j++) {
            this.emit(corner, (float)i / across, (float)j / down, point, overlay, normal);
            this.emit(corner, (float)(i + 1) / across, (float)j / down, point, overlay, normal);
            this.emit(corner, (float)(i + 1) / across, (float)(j + 1) / down, point, overlay, normal);
            this.emit(corner, (float)i / across, (float)(j + 1) / down, point, overlay, normal);
         }
      }
   }

   private int pieces(float[] a, float[] b) {
      Vector3f from = this.toStation.transformPosition(new Vector3f(a[0], a[1], a[2]));
      Vector3f to = this.toStation.transformPosition(new Vector3f(b[0], b[1], b[2]));
      return Math.max(1, Math.min(10, (int)Math.ceil(from.distance(to) / 1.5F)));
   }

   private void emit(float[][] corner, float s, float t, float[] point, int overlay, Vector3f normal) {
      float w0 = (1.0F - s) * (1.0F - t);
      float w1 = s * (1.0F - t);
      float w2 = s * t;
      float w3 = (1.0F - s) * t;

      for (int n = 0; n < point.length; n++) {
         point[n] = corner[0][n] * w0 + corner[1][n] * w1 + corner[2][n] * w2 + corner[3][n] * w3;
      }

      int light = Math.round(point[8]) | Math.round(point[9]) << 16;
      int color = argb(point[10]) << 24 | argb(point[3]) << 16 | argb(point[4]) << 8 | argb(point[5]);
      this.addVertex(point[0], point[1], point[2], color, point[6], point[7], overlay, light, normal.x(), normal.y(), normal.z());
   }

   private static int argb(float channel) {
      return Math.max(0, Math.min(255, Math.round(channel * 255.0F)));
   }

   private float levelFrom(float[] source) {
      float dx = source[0] - this.position.x;
      float dy = source[1] - this.position.y;
      float dz = source[2] - this.position.z;
      float distance = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      float near = 1.0F - distance / source[4];
      if (near <= 0.0F) {
         return 0.0F;
      }

      float facing = distance < 1.0E-4F ? 1.0F : (this.normal.x * dx + this.normal.y * dy + this.normal.z * dz) / distance;
      return !(facing <= -0.05F) && !hidden(source, this.position, this.surfaces)
         ? source[3] * near * (2.0F - near) * Math.min(1.0F, 0.45F + Math.max(0.0F, facing))
         : 0.0F;
   }

   static boolean hidden(float[] source, Vector3f position, List<PlaceSurface> surfaces) {
      for (PlaceSurface surface : surfaces) {
         float plane = surface.height();
         float fromLight = source[1] - plane;
         float fromVertex = position.y - plane;
         if (fromLight > 0.05F && fromVertex < -0.05F || fromLight < -0.05F && fromVertex > 0.05F) {
            float t = fromLight / (fromLight - fromVertex);
            float x = source[0] + (position.x - source[0]) * t;
            float z = source[2] + (position.z - source[2]) * t;
            if (x >= Math.min(surface.from().x(), surface.to().x())
               && x <= Math.max(surface.from().x(), surface.to().x())
               && z >= Math.min(surface.from().y(), surface.to().y())
               && z <= Math.max(surface.from().y(), surface.to().y())) {
               return true;
            }
         }
      }

      return false;
   }

   public VertexConsumer addVertex(float x, float y, float z) {
      this.delegate.addVertex(x, y, z);
      return this;
   }

   public VertexConsumer setColor(int red, int green, int blue, int alpha) {
      this.delegate.setColor(red, green, blue, alpha);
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
}
