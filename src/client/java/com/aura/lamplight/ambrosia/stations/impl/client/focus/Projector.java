package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class Projector {
   private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
   private static final Matrix4f INVERSE = new Matrix4f();
   private static Vec3 camera = Vec3.ZERO;
   private static boolean valid;

   private Projector() {
   }

   public static void capture(Matrix4f projection, Matrix4f view, Vec3 cameraPos) {
      projection.mul(view, VIEW_PROJECTION);
      VIEW_PROJECTION.invert(INVERSE);
      camera = cameraPos;
      valid = true;
   }

   public static boolean isValid() {
      return valid;
   }

   public static Vec3 camera() {
      return camera;
   }

   public static Projector.Ray rayAt(double guiX, double guiY) {
      Minecraft minecraft = Minecraft.getInstance();
      float ndcX = (float)(2.0 * guiX / minecraft.getWindow().getGuiScaledWidth() - 1.0);
      float ndcY = (float)(1.0 - 2.0 * guiY / minecraft.getWindow().getGuiScaledHeight());
      Vector4f near = INVERSE.transform(new Vector4f(ndcX, ndcY, -1.0F, 1.0F));
      Vector4f deeper = INVERSE.transform(new Vector4f(ndcX, ndcY, 0.0F, 1.0F));
      Vector3f nearPoint = new Vector3f(near.x / near.w, near.y / near.w, near.z / near.w);
      Vector3f deeperPoint = new Vector3f(deeper.x / deeper.w, deeper.y / deeper.w, deeper.z / deeper.w);
      Vector3f direction = deeperPoint.sub(nearPoint).normalize();
      return new Projector.Ray(camera.add(nearPoint.x, nearPoint.y, nearPoint.z), direction);
   }

   public static Vector2f toScreen(Vec3 world) {
      Vector4f clip = VIEW_PROJECTION.transform(new Vector4f((float)(world.x - camera.x), (float)(world.y - camera.y), (float)(world.z - camera.z), 1.0F));
      if (clip.w <= 1.0E-4F) {
         return null;
      }

      Minecraft minecraft = Minecraft.getInstance();
      float x = (clip.x / clip.w + 1.0F) * 0.5F * minecraft.getWindow().getGuiScaledWidth();
      float y = (1.0F - clip.y / clip.w) * 0.5F * minecraft.getWindow().getGuiScaledHeight();
      return new Vector2f(x, y);
   }

   public record Ray(Vec3 origin, Vector3f direction) {
   }
}
