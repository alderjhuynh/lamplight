package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.api.client.ParticleStyle;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientRegistry;
import com.aura.lamplight.ambrosia.stations.impl.client.render.StationsRenderTypes;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class SceneParticles {
   private static final int MAX = 400;
   public static final RenderType TYPE = StationsRenderTypes.ghostEntity(TextureAtlas.LOCATION_PARTICLES);
   private static final float POP_RIPPLE = 0.09F;
   private static final float EDGE_GAP = 0.3F;
   private static final float EDGE_BAND = 0.8F;
   private static final float MURK = 0.4F;
   private final List<SceneParticles.Particle> particles = new ArrayList<>();
   private final RandomSource random = RandomSource.create();

   public boolean isEmpty() {
      return this.particles.isEmpty();
   }

   public void spawn(ParticleStyle style, Vector3fc at, Vector3fc velocity, float spread, int count, int color) {
      this.spawn(style, at, velocity, spread, count, color, 1.0F);
   }

   public void spawn(ParticleStyle style, Vector3fc at, Vector3fc velocity, float spread, int count, int color, float scale) {
      for (int i = 0; i < count; i++) {
         if (this.particles.size() >= 400) {
            this.particles.remove(0);
         }

         Vector3f pos = new Vector3f(at).add(this.gauss() * spread, this.gauss() * spread, this.gauss() * spread);
         float jitter = Math.max(0.3F, velocity.length() * 0.25F);
         Vector3f vel = new Vector3f(velocity).add(this.gauss() * jitter, this.gauss() * jitter, this.gauss() * jitter);
         float life = Mth.lerp(this.random.nextFloat(), style.life()[0], style.life()[1]);
         float size = Mth.lerp(this.random.nextFloat(), style.size()[0], style.size()[1]) * scale;
         this.particles
            .add(
               new SceneParticles.Particle(
                  style, pos, vel, life, size, color != 0 ? color : style.color(), this.random.nextFloat() * 100.0F, Float.POSITIVE_INFINITY
               )
            );
      }
   }

   public void spawnOnLiquid(ParticleStyle style, Matrix4fc node, Box inner, float fill, Vector3fc velocity, int count, int color, float scale) {
      for (int i = 0; i < count; i++) {
         float x = Mth.lerp(0.1F + 0.8F * this.random.nextFloat(), inner.from().x(), inner.to().x());
         float z = Mth.lerp(0.1F + 0.8F * this.random.nextFloat(), inner.from().z(), inner.to().z());
         this.spawn(style, node.transformPosition(new Vector3f(x, fill, z)), velocity, 0.0F, 1, color, scale);
      }
   }

   public void spawnAtEdge(ParticleStyle style, Matrix4fc node, Box inner, float fill, int count, int color, float scale, LiquidSim sim) {
      float width = inner.to().x() - inner.from().x();
      float depth = inner.to().z() - inner.from().z();

      for (int i = 0; i < count; i++) {
         if (this.particles.size() >= 400) {
            this.particles.remove(0);
         }

         float along = this.random.nextFloat();
         float off = 0.3F + this.random.nextFloat() * 0.8F;
         int wall = this.random.nextInt(4);
         float u = wall < 2 ? along : (wall == 2 ? off / width : 1.0F - off / width);
         float v = wall >= 2 ? along : (wall == 0 ? off / depth : 1.0F - off / depth);
         float x = inner.from().x() + width * u;
         float z = inner.from().z() + depth * v;
         Vector3f pos = node.transformPosition(new Vector3f(x, fill + 0.05F, z));
         float life = Mth.lerp(this.random.nextFloat(), style.life()[0], style.life()[1]);
         float size = Mth.lerp(this.random.nextFloat(), style.size()[0], style.size()[1]) * scale;
         SceneParticles.Particle particle = new SceneParticles.Particle(
            style, pos, new Vector3f(), life, size, color != 0 ? color : style.color(), this.random.nextFloat() * 100.0F, Float.POSITIVE_INFINITY
         );
         particle.sim = sim;
         particle.surfaceU = u;
         particle.surfaceV = 1.0F - v;
         this.particles.add(particle);
      }
   }

   public void spawnInLiquid(ParticleStyle style, Matrix4fc node, Box inner, float fill, Vector3fc velocity, int count, int color, float scale, LiquidSim sim) {
      float bottom = inner.from().y();
      if (!(fill <= bottom + 0.2F)) {
         for (int i = 0; i < count; i++) {
            if (this.particles.size() >= 400) {
               this.particles.remove(0);
            }

            float x = Mth.lerp(0.15F + 0.7F * this.random.nextFloat(), inner.from().x(), inner.to().x());
            float z = Mth.lerp(0.15F + 0.7F * this.random.nextFloat(), inner.from().z(), inner.to().z());
            float y = Mth.lerp(this.random.nextFloat() * 0.6F, bottom + 0.2F, fill);
            Vector3f pos = node.transformPosition(new Vector3f(x, y, z));
            float ceiling = node.transformPosition(new Vector3f(x, fill, z)).y;
            float jitter = Math.max(0.3F, velocity.length() * 0.25F);
            Vector3f vel = new Vector3f(velocity).add(this.gauss() * jitter * 0.3F, this.gauss() * jitter, this.gauss() * jitter * 0.3F);
            float life = Mth.lerp(this.random.nextFloat(), style.life()[0], style.life()[1]) * 3.0F;
            float size = Mth.lerp(this.random.nextFloat(), style.size()[0], style.size()[1]) * scale;
            SceneParticles.Particle particle = new SceneParticles.Particle(
               style, pos, vel, life, size, color != 0 ? color : style.color(), this.random.nextFloat() * 100.0F, ceiling
            );
            particle.sim = sim;
            particle.surfaceU = (x - inner.from().x()) / Math.max(0.01F, inner.to().x() - inner.from().x());
            particle.surfaceV = 1.0F - (z - inner.from().z()) / Math.max(0.01F, inner.to().z() - inner.from().z());
            this.particles.add(particle);
         }
      }
   }

   private float gauss() {
      return (float)this.random.nextGaussian() * 0.5F;
   }

   public void update(float dt) {
      List<SceneParticles.Particle> surfaced = null;
      Iterator<SceneParticles.Particle> iterator = this.particles.iterator();

      while (iterator.hasNext()) {
         SceneParticles.Particle particle = iterator.next();
         particle.age += dt;
         if (particle.pos.y >= particle.ceiling) {
            iterator.remove();
            ParticleStyle next = particle.style.surface() == null ? null : ClientRegistry.particle(particle.style.surface());
            if (next != null) {
               surfaced = surfaced == null ? new ArrayList<>() : surfaced;
               surfaced.add(this.onSurface(particle, next));
            }
         } else if (particle.age >= particle.life) {
            iterator.remove();
            if (particle.sim != null && !Float.isFinite(particle.ceiling)) {
               particle.sim.impulse(particle.surfaceU, particle.surfaceV, 0.09F);
            }
         } else {
            ParticleStyle style = particle.style;
            particle.vel.y = particle.vel.y - style.gravity() * dt;
            particle.vel.mul((float)Math.pow(1.0F - Clamp.clamp(style.drag(), 0.0F, 0.999F), dt));
            if (style.wobble() > 0.0F) {
               float t = particle.age * 6.0F + particle.seed;
               particle.vel.x = particle.vel.x + (float)Math.sin(t) * style.wobble() * dt * 6.0F;
               particle.vel.z = particle.vel.z + (float)Math.cos(t * 1.3F) * style.wobble() * dt * 6.0F;
            }

            particle.pos.fma(dt, particle.vel);
         }
      }

      if (surfaced != null) {
         this.particles.addAll(surfaced);
      }
   }

   private SceneParticles.Particle onSurface(SceneParticles.Particle from, ParticleStyle style) {
      float life = Mth.lerp(this.random.nextFloat(), style.life()[0], style.life()[1]);
      float size = Mth.lerp(this.random.nextFloat(), style.size()[0], style.size()[1]);
      Vector3f pos = new Vector3f(from.pos.x, from.ceiling + 0.05F, from.pos.z);
      SceneParticles.Particle particle = new SceneParticles.Particle(style, pos, new Vector3f(), life, size, from.color, from.seed, Float.POSITIVE_INFINITY);
      particle.sim = from.sim;
      particle.surfaceU = from.surfaceU;
      particle.surfaceV = from.surfaceV;
      return particle;
   }

   public void render(PoseStack poseStack, SceneBuffers buffers, Vector3fc right, Vector3fc up, Vector3fc view, int light) {
      if (!this.particles.isEmpty()) {
         TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
         VertexConsumer consumer = buffers.getBuffer(TYPE);
         Pose pose = poseStack.last();
         Vector3f a = new Vector3f();
         Vector3f b = new Vector3f();

         for (SceneParticles.Particle particle : this.particles) {
            ParticleStyle style = particle.style;
            float t = particle.age / particle.life;
            int frame = Math.min(style.sprites().size() - 1, (int)(t * style.sprites().size()));
            TextureAtlasSprite sprite = atlas.getSprite(style.sprites().get(frame));
            float size = particle.size * Mth.lerp(t, 1.0F, style.grow()) / 2.0F;
            float alpha = (particle.color >>> 24) / 255.0F * (style.fade() ? 1.0F - t * t : 1.0F);
            if (style.fadeIn() > 0.0F) {
               alpha *= Math.min(1.0F, t / style.fadeIn());
            }

            if (particle.sim != null && Float.isFinite(particle.ceiling)) {
               float opacity = (particle.sim.color() >>> 24) / 255.0F;
               float clearness = (float)Math.log(Math.max(1.0F - opacity, 0.02F));
               alpha *= (float)Math.exp(clearness * 0.4F * Math.max(0.0F, particle.ceiling - particle.pos.y));
            }

            if (style.stretch() && particle.vel.lengthSquared() > 0.01F) {
               Vector3f along = new Vector3f(particle.vel).normalize();
               a.set(along).mul(size * (1.0F + particle.vel.length() * 0.06F));
               b.set(along).cross(view).normalize().mul(size * 0.5F);
            } else {
               a.set(up).mul(size);
               b.set(right).mul(size);
            }

            int packed = style.emissive() ? 15728880 : light;
            int color = particle.color;
            Vector3f p = particle.pos;
            corner(consumer, pose, p.x - b.x - a.x, p.y - b.y - a.y, p.z - b.z - a.z, sprite.getU1(), sprite.getV1(), color, alpha, packed);
            corner(consumer, pose, p.x - b.x + a.x, p.y - b.y + a.y, p.z - b.z + a.z, sprite.getU1(), sprite.getV0(), color, alpha, packed);
            corner(consumer, pose, p.x + b.x + a.x, p.y + b.y + a.y, p.z + b.z + a.z, sprite.getU0(), sprite.getV0(), color, alpha, packed);
            corner(consumer, pose, p.x + b.x - a.x, p.y + b.y - a.y, p.z + b.z - a.z, sprite.getU0(), sprite.getV1(), color, alpha, packed);
         }
      }
   }

   private static void corner(VertexConsumer consumer, Pose pose, float x, float y, float z, float u, float v, int color, float alpha, int light) {
      Vector3f point = pose.pose().transformPosition(new Vector3f(x, y, z));
      consumer.addVertex(
         point.x,
         point.y,
         point.z,
         ARGB.color(Math.round(Clamp.clamp(alpha, 0.0F, 1.0F) * 255.0F), color),
         u,
         v,
         OverlayTexture.NO_OVERLAY,
         light,
         0.0F,
         1.0F,
         0.0F
      );
   }

   private static final class Particle {
      private final ParticleStyle style;
      private final Vector3f pos;
      private final Vector3f vel;
      private final float life;
      private final float size;
      private final int color;
      private final float seed;
      private final float ceiling;
      private float age;
      private LiquidSim sim;
      private float surfaceU;
      private float surfaceV;

      Particle(ParticleStyle style, Vector3f pos, Vector3f vel, float life, float size, int color, float seed, float ceiling) {
         this.style = style;
         this.pos = pos;
         this.vel = vel;
         this.life = life;
         this.size = size;
         this.color = color;
         this.seed = seed;
         this.ceiling = ceiling;
      }
   }
}
