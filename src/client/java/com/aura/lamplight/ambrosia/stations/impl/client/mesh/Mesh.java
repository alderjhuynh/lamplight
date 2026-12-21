package com.aura.lamplight.ambrosia.stations.impl.client.mesh;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.core.Direction;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class Mesh {
   public static final int STRIDE = 8;
   private final float[] vertices;
   private final Box bounds;

   Mesh(float[] vertices, Box bounds) {
      this.vertices = vertices;
      this.bounds = bounds;
   }

   public static Mesh of(float[] vertices) {
      Vector3f min = new Vector3f(Float.MAX_VALUE);
      Vector3f max = new Vector3f(-Float.MAX_VALUE);
      Vector3f point = new Vector3f();

      for (int i = 0; i < vertices.length; i += 8) {
         point.set(vertices[i], vertices[i + 1], vertices[i + 2]);
         min.min(point);
         max.max(point);
      }

      return vertices.length == 0 ? new Mesh(vertices, new Box(new Vector3f(), new Vector3f())) : new Mesh(vertices, new Box(min, max));
   }

   public Box bounds() {
      return this.bounds;
   }

   public int faces() {
      return this.vertices.length / 8 / 4;
   }

   public float intersect(Vector3f origin, Vector3f direction) {
      float best = -1.0F;

      for (int face = 0; face < this.vertices.length; face += 32) {
         best = closer(best, this.triangle(origin, direction, face, face + 8, face + 16));
         best = closer(best, this.triangle(origin, direction, face, face + 16, face + 24));
      }

      return best;
   }

   private static float closer(float best, float t) {
      return !(t >= 0.0F) || !(best < 0.0F) && !(t < best) ? best : t;
   }

   private float triangle(Vector3f origin, Vector3f direction, int a, int b, int c) {
      float e1x = this.vertices[b] - this.vertices[a];
      float e1y = this.vertices[b + 1] - this.vertices[a + 1];
      float e1z = this.vertices[b + 2] - this.vertices[a + 2];
      float e2x = this.vertices[c] - this.vertices[a];
      float e2y = this.vertices[c + 1] - this.vertices[a + 1];
      float e2z = this.vertices[c + 2] - this.vertices[a + 2];
      float px = direction.y * e2z - direction.z * e2y;
      float py = direction.z * e2x - direction.x * e2z;
      float pz = direction.x * e2y - direction.y * e2x;
      float determinant = e1x * px + e1y * py + e1z * pz;
      if (Math.abs(determinant) < 1.0E-9F) {
         return -1.0F;
      } else {
         float inverse = 1.0F / determinant;
         float tx = origin.x - this.vertices[a];
         float ty = origin.y - this.vertices[a + 1];
         float tz = origin.z - this.vertices[a + 2];
         float u = (tx * px + ty * py + tz * pz) * inverse;
         if (!(u < 0.0F) && !(u > 1.0F)) {
            float qx = ty * e1z - tz * e1y;
            float qy = tz * e1x - tx * e1z;
            float qz = tx * e1y - ty * e1x;
            float v = (direction.x * qx + direction.y * qy + direction.z * qz) * inverse;
            return !(v < 0.0F) && !(u + v > 1.0F) ? (e2x * qx + e2y * qy + e2z * qz) * inverse : -1.0F;
         } else {
            return -1.0F;
         }
      }
   }

   public List<BakedQuad> quads(TextureAtlasSprite sprite) {
      List<BakedQuad> quads = new ArrayList<>(this.faces());
      MaterialInfo material = new MaterialInfo(
         sprite,
         ChunkSectionLayer.CUTOUT,
         Sheets.cutoutBlockItemSheet(),
         -1,
         true,
         0
      );

      for (int face = 0; face < this.vertices.length; face += 32) {
         Vector3f[] corners = new Vector3f[4];
         long[] uvs = new long[4];
         float nx = 0.0F;
         float ny = 0.0F;
         float nz = 0.0F;

         for (int corner = 0; corner < 4; corner++) {
            int i = face + corner * 8;
            corners[corner] = new Vector3f(this.vertices[i] / 16.0F + 0.5F, this.vertices[i + 1] / 16.0F, this.vertices[i + 2] / 16.0F + 0.5F);
            uvs[corner] = UVPair.pack(
               sprite.getU0() + this.vertices[i + 3] * (sprite.getU1() - sprite.getU0()),
               sprite.getV0() + this.vertices[i + 4] * (sprite.getV1() - sprite.getV0())
            );
            nx += this.vertices[i + 5];
            ny += this.vertices[i + 6];
            nz += this.vertices[i + 7];
         }

         quads.add(
            new BakedQuad(corners[0], corners[1], corners[2], corners[3], uvs[0], uvs[1], uvs[2], uvs[3], Direction.getApproximateNearest(nx, ny, nz), material)
         );
      }

      return List.copyOf(quads);
   }

   public void draw(Pose pose, VertexConsumer consumer, TextureAtlasSprite sprite, int light) {
      Matrix4f matrix = pose.pose();
      Matrix3f normalMatrix = pose.normal();
      Vector4f point = new Vector4f();
      Vector3f normal = new Vector3f();
      float u0 = sprite.getU0();
      float uSpan = sprite.getU1() - u0;
      float v0 = sprite.getV0();
      float vSpan = sprite.getV1() - v0;

      for (int i = 0; i < this.vertices.length; i += 8) {
         point.set(this.vertices[i], this.vertices[i + 1], this.vertices[i + 2], 1.0F);
         matrix.transform(point);
         normal.set(this.vertices[i + 5], this.vertices[i + 6], this.vertices[i + 7]);
         normalMatrix.transform(normal).normalize();
         consumer.addVertex(
            point.x,
            point.y,
            point.z,
            -1,
            u0 + this.vertices[i + 3] * uSpan,
            v0 + this.vertices[i + 4] * vSpan,
            OverlayTexture.NO_OVERLAY,
            light,
            normal.x,
            normal.y,
            normal.z
         );
      }
   }
}
