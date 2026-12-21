package com.aura.lamplight.ambrosia.stations.impl.client.book;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class IconLight implements VertexConsumer {
   private static final Vector3f LIGHT_0 = new Vector3f(0.2F, 1.0F, -0.7F).normalize();
   private static final Vector3f LIGHT_1 = new Vector3f(-0.2F, 1.0F, 0.7F).normalize();
   private static final Vector3f[] BLOCK_LIGHTS = lights(
      new Matrix4f().rotationYXZ(1.0821041F, 3.2375858F, 0.0F).rotateYXZ((float) (-Math.PI / 8), (float) (Math.PI * 3.0 / 4.0), 0.0F)
   );
   private static final Vector3f[] FLAT_LIGHTS = lights(
      new Matrix4f().scaling(1.0F, -1.0F, 1.0F).rotateY((float) (-Math.PI / 8)).rotateX((float) (Math.PI * 3.0 / 4.0))
   );
   private static final float POWER = 0.6F;
   private static final float AMBIENT = 0.4F;
   private final VertexConsumer delegate;
   private final Matrix3f toIcon;
   private final Vector3f[] lights;
   private final Vector3f face = new Vector3f();

   private IconLight(VertexConsumer delegate, Matrix3f toIcon, Vector3f[] lights) {
      this.delegate = delegate;
      this.toIcon = toIcon;
      this.lights = lights;
   }

   public static SceneBuffers of(SceneBuffers buffers, Matrix3f facing, boolean blockLight) {
      Matrix3f toIcon = new Matrix3f(facing).invert();
      Vector3f[] lights = blockLight ? BLOCK_LIGHTS : FLAT_LIGHTS;
      return type -> new IconLight(buffers.getBuffer(type), toIcon, lights);
   }

   private static Vector3f[] lights(Matrix4f turn) {
      return new Vector3f[]{turn.transformDirection(new Vector3f(LIGHT_0)), turn.transformDirection(new Vector3f(LIGHT_1))};
   }

   private float shade(float x, float y, float z) {
      this.toIcon.transform(this.face.set(x, y, z));
      float length = this.face.length();
      if (length < 1.0E-6F) {
         return 1.0F;
      }

      this.face.div(length);
      return Math.min(1.0F, 0.6F * (Math.max(0.0F, this.face.dot(this.lights[0])) + Math.max(0.0F, this.face.dot(this.lights[1]))) + 0.4F);
   }

   public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
      float shade = this.shade(normalX, normalY, normalZ);
      int red = Math.round((color >> 16 & 0xFF) * shade);
      int green = Math.round((color >> 8 & 0xFF) * shade);
      int blue = Math.round((color & 0xFF) * shade);
      this.delegate.addVertex(x, y, z, color & 0xFF000000 | red << 16 | green << 8 | blue, u, v, overlay, light, LIGHT_0.x(), LIGHT_0.y(), LIGHT_0.z());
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

   public VertexConsumer setLineWidth(float width) {
      this.delegate.setLineWidth(width);
      return this;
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

   public VertexConsumer setNormal(float x, float y, float z) {
      this.delegate.setNormal(LIGHT_0.x(), LIGHT_0.y(), LIGHT_0.z());
      return this;
   }
}
