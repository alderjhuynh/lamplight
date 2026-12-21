package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.scene.ClearViewOptions;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class ClearView {
   private static final float NEAR_RADIUS = 0.2F;
   private static final float BEHIND = 0.5F;
   private static final Pattern TEXTURE = Pattern.compile("Optional\\[([a-z0-9_.-]+:[a-z0-9_/.-]+)]");
   private static final Map<RenderType, Optional<RenderType>> GHOSTS = new HashMap<>();
   private static final boolean STRICT_RENDERER = strictRenderer();
   private static final Matrix4f VIEW = new Matrix4f();
   private static final Vector3f AXIS = new Vector3f();
   private static final Vector3f POINT = new Vector3f();
   private static float strength;
   private static float length;
   private static float radius;
   private static float soft;
   private static boolean entities;
   private static boolean particles;
   private static double cameraX;
   private static double cameraY;
   private static double cameraZ;
   private static Entity current;
   private static ClearView.FadingParticle faded;
   private static volatile ClearView.Cone cone;
   private static int stationEntity = -1;

   private ClearView() {
   }

   public static void begin(Matrix4f view, Camera camera) {
      strength = 0.0F;
      cone = null;
      stationEntity = -1;
      FocusController focus = FocusController.get();
      ClientStation station = focus.station();
      if (focus.isActive() && station != null && station.scene() != null) {
         if (station.isEntity()) {
            stationEntity = station.entityFrame().entity();
         }

         ClearViewOptions options = station.scene().definition().clearView();
         Vec3 eye = camera.position();
         Vector3fc looked = focus.baseTarget();
         Vec3 target = station.toWorld(looked.x(), looked.y(), looked.z());
         VIEW.set(view);
         VIEW.transformDirection(AXIS.set((float)(target.x - eye.x), (float)(target.y - eye.y), (float)(target.z - eye.z)));
         length = AXIS.length();
         if (!(length < 0.01F)) {
            AXIS.div(length);
            cameraX = eye.x;
            cameraY = eye.y;
            cameraZ = eye.z;
            radius = options.radius() / 16.0F;
            soft = options.soft() / 16.0F;
            entities = options.entities();
            particles = options.particles();
            strength = focus.blend();
            if (particles && strength > 0.0F) {
               cone = new ClearView.Cone(new Matrix4f(VIEW), AXIS.x, AXIS.y, AXIS.z, length, radius, soft, strength, cameraX, cameraY, cameraZ);
            }
         }
      }
   }

   private static float fade(float x, float y, float z) {
      return fade(AXIS.x, AXIS.y, AXIS.z, length, radius, soft, strength, x, y, z);
   }

   private static float fade(float axisX, float axisY, float axisZ, float length, float radius, float soft, float strength, float x, float y, float z) {
      float along = x * axisX + y * axisY + z * axisZ;
      if (!(along <= 0.0F) && !(along >= length + 0.5F)) {
         float dx = x - axisX * along;
         float dy = y - axisY * along;
         float dz = z - axisZ * along;
         float width = 0.2F + (radius - 0.2F) * Math.min(1.0F, along / length);
         float inside = 1.0F - smooth(((float)Math.sqrt(dx * dx + dy * dy + dz * dz) - width) / soft);
         if (along > length) {
            inside *= 1.0F - smooth((along - length) / 0.5F);
         }

         return 1.0F - strength * inside;
      } else {
         return 1.0F;
      }
   }

   public static float particleFadeAt(double x, double y, double z) {
      ClearView.Cone c = cone;
      if (c == null) {
         return 1.0F;
      }

      Vector3f point = c.view().transformDirection(new Vector3f((float)(x - c.cameraX()), (float)(y - c.cameraY()), (float)(z - c.cameraZ())));
      return fade(c.axisX(), c.axisY(), c.axisZ(), c.length(), c.radius(), c.soft(), c.strength(), point.x, point.y, point.z);
   }

   private static float smooth(float t) {
      float clamped = Math.max(0.0F, Math.min(1.0F, t));
      return clamped * clamped * (3.0F - 2.0F * clamped);
   }

   public static void entity(Entity entity) {
      current = entity;
   }

   public static SceneBuffers buffers(SceneBuffers buffers) {
      return !(strength <= 0.0F)
            && entities
            && !STRICT_RENDERER
            && current != null
            && current.getId() != stationEntity
            && (current.getVehicle() == null || current.getVehicle().getId() != stationEntity)
            && !ShaderShadows.drawing()
            && mayBeInside(current.getBoundingBox())
            && !BodyAnimator.get().fadesItself(current)
         ? type -> {
            Optional<RenderType> ghost = GHOSTS.computeIfAbsent(type, ClearView::ghostOf);
            if (ghost.isEmpty()) {
               return buffers.getBuffer(type);
            }

            KeptTypes.keep(buffers, type);
            ClearView.Fading fading = new ClearView.Fading();
            fading.delegate = buffers.getBuffer(ghost.get());
            return fading;
         }
         : buffers;
   }

   private static boolean strictRenderer() {
      try {
         Class.forName("net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter", false, ClearView.class.getClassLoader())
            .getMethod("canUseIntrinsics");
         return false;
      } catch (ClassNotFoundException e) {
         return false;
      } catch (NoSuchMethodException e) {
         return true;
      }
   }

   private static boolean mayBeInside(AABB box) {
      Vec3 center = box.getCenter();
      float reach = (float)Math.max(box.getSize(), 1.0) + soft;
      VIEW.transformDirection(POINT.set((float)(center.x - cameraX), (float)(center.y - cameraY), (float)(center.z - cameraZ)));
      float along = POINT.dot(AXIS);
      if (!(along < -reach) && !(along > length + 0.5F + reach)) {
         float distance = POINT.fma(-along, AXIS).length();
         return distance < radius + reach;
      } else {
         return false;
      }
   }

   private static Optional<RenderType> ghostOf(RenderType type) {
      if (type.format() != DefaultVertexFormat.ENTITY) {
         return Optional.empty();
      }

      Matcher matcher = TEXTURE.matcher(type.toString());
      return matcher.find() ? Optional.of(StationsRenderTypes.ghostEntity(Identifier.parse(matcher.group(1)))) : Optional.empty();
   }

   public static float particleFade(double x, double y, double z) {
      restoreParticle();
      if (!(strength <= 0.0F) && particles) {
         VIEW.transformDirection(POINT.set((float)x, (float)y, (float)z));
         return fade(POINT.x, POINT.y, POINT.z);
      } else {
         return 1.0F;
      }
   }

   public static void fadedParticle(ClearView.FadingParticle particle) {
      faded = particle;
   }

   public static void restoreParticle() {
      ClearView.FadingParticle particle = faded;
      if (particle != null) {
         faded = null;
         particle.stations$restore();
      }
   }

   private record Cone(
      Matrix4f view,
      float axisX,
      float axisY,
      float axisZ,
      float length,
      float radius,
      float soft,
      float strength,
      double cameraX,
      double cameraY,
      double cameraZ
   ) {
   }

   private static final class Fading implements VertexConsumer {
      private VertexConsumer delegate;
      private float fade = 1.0F;

      private void look(float x, float y, float z) {
         ClearView.VIEW.transformDirection(ClearView.POINT.set(x, y, z));
         this.fade = ClearView.fade(ClearView.POINT.x, ClearView.POINT.y, ClearView.POINT.z);
      }

      public VertexConsumer addVertex(float x, float y, float z) {
         this.look(x, y, z);
         this.delegate.addVertex(x, y, z);
         return this;
      }

      public VertexConsumer setColor(int red, int green, int blue, int alpha) {
         this.delegate.setColor(red, green, blue, Math.round(alpha * this.fade));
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
         this.look(x, y, z);
         int alpha = Math.round((color >>> 24) * this.fade);
         this.delegate.addVertex(x, y, z, alpha << 24 | color & 16777215, u, v, overlay, light, normalX, normalY, normalZ);
      }
   }

   public interface FadingParticle {
      void stations$restore();
   }
}
