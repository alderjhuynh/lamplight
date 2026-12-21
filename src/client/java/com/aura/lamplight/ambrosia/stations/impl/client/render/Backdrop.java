package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraBackdrop;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class Backdrop {
   static final RenderType TYPE = StationsRenderTypes.ghostEntity(Identifier.fromNamespaceAndPath("lamplight", "textures/block/white.png"));
   private static final int COLUMNS = 24;
   private static final int ROWS = 14;
   private static final float FALLOFF_FROM = 0.3F;
   private static final float OVERSCAN = 1.05F;

   private Backdrop() {
   }

   static void submit(ClientStation station, CameraBackdrop backdrop, Matrix4f projection, Camera camera, SceneBuffers buffers) {
      float shown = FocusController.get().arrival();
      if (!(shown <= 0.0F) && (!(backdrop.middle() <= 0.0F) || !(backdrop.edge() <= 0.0F))) {
         Vector3fc target = FocusController.get().rig().target();
         Vec3 middle = station.toWorld(target.x(), target.y(), target.z());
         Vec3 eye = camera.position();
         Vector3fc look = camera.forwardVector();
         double ahead = (middle.x - eye.x) * look.x() + (middle.y - eye.y) * look.y() + (middle.z - eye.z) * look.z();
         float distance = (float)Math.max(0.1, ahead + backdrop.behind() / 16.0);
         float halfWide = distance / Math.abs(projection.m00()) * 1.05F;
         float halfHigh = distance / Math.abs(projection.m11()) * 1.05F;
         Quaternionf turn = new Quaternionf(camera.rotation());
         VertexConsumer consumer = buffers.getBuffer(TYPE);
         int red = backdrop.color() >> 16 & 0xFF;
         int green = backdrop.color() >> 8 & 0xFF;
         int blue = backdrop.color() & 0xFF;
         Vector3f normal = turn.transform(new Vector3f(0.0F, 0.0F, 1.0F));

         for (int row = 0; row < 14; row++) {
            for (int column = 0; column < 24; column++) {
               corner(consumer, turn, normal, column, row, distance, halfWide, halfHigh, backdrop, shown, red, green, blue);
               corner(consumer, turn, normal, column + 1, row, distance, halfWide, halfHigh, backdrop, shown, red, green, blue);
               corner(consumer, turn, normal, column + 1, row + 1, distance, halfWide, halfHigh, backdrop, shown, red, green, blue);
               corner(consumer, turn, normal, column, row + 1, distance, halfWide, halfHigh, backdrop, shown, red, green, blue);
            }
         }
      }
   }

   private static void corner(
      VertexConsumer consumer,
      Quaternionf turn,
      Vector3f normal,
      int column,
      int row,
      float distance,
      float halfWide,
      float halfHigh,
      CameraBackdrop backdrop,
      float shown,
      int red,
      int green,
      int blue
   ) {
      float x = column * 2.0F / 24.0F - 1.0F;
      float y = row * 2.0F / 14.0F - 1.0F;
      float out = Clamp.clamp((float)Math.sqrt((x * x + y * y) / 2.0F), 0.0F, 1.0F);
      float t = Clamp.clamp((out - 0.3F) / 0.7F, 0.0F, 1.0F);
      t = t * t * (3.0F - 2.0F * t);
      float alpha = Mth.lerp(t, backdrop.middle(), backdrop.edge()) * shown;
      Vector3f at = turn.transform(new Vector3f(x * halfWide, y * halfHigh, -distance));
      consumer.addVertex(at.x(), at.y(), at.z())
         .setColor(red, green, blue, Math.round(alpha * 255.0F))
         .setUv(0.5F, 0.5F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(normal.x(), normal.y(), normal.z());
   }
}
