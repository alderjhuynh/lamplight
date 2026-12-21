package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.api.client.StationsParticles;
import com.aura.lamplight.ambrosia.stations.api.client.LiquidLook;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.PourOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.TankBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.Reaction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Easing;
import com.aura.lamplight.ambrosia.stations.impl.client.render.StationsRenderTypes;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class PourStreams {
   private static final float GRAVITY = 170.0F;
   private static final int SEGMENTS = 12;
   private static final float STALE = 0.2F;
   private static final float[] ACROSS = new float[]{-1.0F, -0.45F, 0.45F, 1.0F};
   private static final float[] SOLID = new float[]{0.12F, 0.95F, 0.95F, 0.12F};
   private final List<PourStreams.Stream> streams = new ArrayList<>();

   public boolean isEmpty() {
      return this.streams.isEmpty();
   }

   public void feed(NodeInstance source, NodeInstance target, float flow) {
      for (PourStreams.Stream stream : this.streams) {
         if (stream.source == source && stream.target == target && !stream.cut) {
            stream.flowWanted = flow;
            stream.silence = 0.0F;
            return;
         }
      }

      if (flow > 0.0F) {
         this.streams.add(new PourStreams.Stream(source, target, flow));
      }
   }

   public void feed(String key, Vector3fc from, Vector3fc to, int color, NodeInstance into, float flow) {
      for (PourStreams.Stream stream : this.streams) {
         if (key.equals(stream.key) && !stream.cut) {
            stream.flowWanted = flow;
            stream.silence = 0.0F;
            stream.aim(from, to, color, into);
            return;
         }
      }

      if (flow > 0.0F) {
         PourStreams.Stream stream = new PourStreams.Stream(key, flow);
         stream.aim(from, to, color, into);
         this.streams.add(stream);
      }
   }

   public void update(float dt, ClientStation station, PourOptions options) {
      Iterator<PourStreams.Stream> iterator = this.streams.iterator();

      while (iterator.hasNext()) {
         if (iterator.next().update(dt, station, options)) {
            iterator.remove();
         }
      }
   }

   public void render(PoseStack poseStack, SceneBuffers buffers, Vector3fc view, int light, float width) {
      this.render(poseStack, buffers, view, light, width, false);
   }

   public void render(PoseStack poseStack, SceneBuffers buffers, Vector3fc view, int light, float width, boolean overAll) {
      for (PourStreams.Stream stream : this.streams) {
         if (landsOverAll(stream) == overAll) {
            stream.render(poseStack, buffers, view, light, width);
         }
      }
   }

   public boolean anyOverAll() {
      return this.streams.stream().anyMatch(PourStreams::landsOverAll);
   }

   private static boolean landsOverAll(PourStreams.Stream stream) {
      NodeInstance into = stream.into != null ? stream.into : stream.target;
      return into != null && into.isOnTop();
   }

   public static Vector3f spout(NodeInstance source) {
      return source.matrix().transformPosition(new Vector3f(source.definition().tank().get().spout().get()));
   }

   public static Vector3f landing(NodeInstance target, Vector3fc from) {
      TankBinding binding = target.definition().tank().get();
      Box inner = binding.inner();
      Matrix4f toNode = target.matrix().invert(new Matrix4f());
      Vector3f local = toNode.transformPosition(new Vector3f(from));
      float marginX = Math.min(0.6F, (inner.to().x() - inner.from().x()) * 0.25F);
      float marginZ = Math.min(0.6F, (inner.to().z() - inner.from().z()) * 0.25F);
      local.x = Math.max(inner.from().x() + marginX, Math.min(inner.to().x() - marginX, local.x));
      local.z = Math.max(inner.from().z() + marginZ, Math.min(inner.to().z() - marginZ, local.z));
      local.y = inner.from().y() + (inner.to().y() - inner.from().y()) * target.liquid().fraction();
      return target.matrix().transformPosition(local);
   }

   private static final class Stream {
      private final NodeInstance source;
      private final NodeInstance target;
      private final String key;
      private NodeInstance into;
      private final Vector3f from = new Vector3f();
      private final Vector3f to = new Vector3f();
      private float flow;
      private float flowWanted;
      private float head;
      private float tail;
      private float silence;
      private float dropClock;
      private boolean cut;
      private boolean told;
      private int color;
      private LiquidLook look;

      Stream(NodeInstance source, NodeInstance target, float flow) {
         this.source = source;
         this.target = target;
         this.into = target;
         this.key = null;
         this.flowWanted = flow;
         this.look = source.liquid().look();
         this.color = source.liquid().color();
         this.from.set(PourStreams.spout(source));
         this.to.set(PourStreams.landing(target, this.from));
      }

      Stream(String key, float flow) {
         this.source = null;
         this.target = null;
         this.key = key;
         this.flowWanted = flow;
      }

      void aim(Vector3fc spout, Vector3fc landing, int liquid, NodeInstance tank) {
         if (!this.cut) {
            this.from.set(spout);
            this.to.set(landing);
            this.color = liquid;
            this.look = LiquidLook.of(liquid);
            this.into = tank != null && tank.liquid() != null ? tank : null;
         }
      }

      boolean update(float dt, ClientStation station, PourOptions options) {
         this.silence += dt;
         if (this.silence > 0.2F) {
            this.flowWanted = 0.0F;
         }

         if (!this.cut && this.source != null) {
            this.from.set(PourStreams.spout(this.source));
            this.to.set(PourStreams.landing(this.target, this.from));
            this.color = this.source.liquid().color();
            if (this.source.liquid().look() != null) {
               this.look = this.source.liquid().look();
            }
         }

         this.flow = Easing.approach(this.flow, this.flowWanted, 0.05F, dt);
         float fall = Math.max(0.05F, (float)Math.sqrt(2.0F * Math.max(0.5F, this.from.y - this.to.y) / 170.0F));
         float speed = dt / fall;
         this.head = Math.min(1.0F, this.head + speed);
         if (this.flowWanted <= 0.0F) {
            this.cut = true;
         }

         if (this.cut) {
            this.tail = Math.min(1.0F, this.tail + speed);
         }

         if (this.head >= 1.0F && this.tail < 1.0F) {
            if (!this.told) {
               this.told = true;
               this.tellLanded(station);
            }

            this.land(dt, station, options);
         }

         return this.cut && this.tail >= 1.0F;
      }

      private void tellLanded(ClientStation station) {
         if (station.isFocused()) {
            String sourceId = this.source == null ? null : this.source.id();
            String intoId = this.into == null ? null : this.into.id();
            Vector3f point = new Vector3f(this.to);
            station.onEvent(
               new SceneEvent.StreamLanded(sourceId, intoId, point, this.color), Reaction.On.STREAM_LANDED, sourceId, null, intoId, null, 0.0F, point
            );
         }
      }

      private void land(float dt, ClientStation station, PourOptions options) {
         float strength = Math.max(this.flow, 0.15F);
         if (this.into != null) {
            Box inner = this.into.definition().tank().get().inner();
            Vector3f local = this.into.matrix().invert(new Matrix4f()).transformPosition(new Vector3f(this.to));
            float u = (local.x - inner.from().x()) / Math.max(0.01F, inner.to().x() - inner.from().x());
            float v = 1.0F - (local.z - inner.from().z()) / Math.max(0.01F, inner.to().z() - inner.from().z());
            float wander = 0.05F;
            this.into.liquid().impulse(u + ((float)Math.random() - 0.5F) * wander, v + ((float)Math.random() - 0.5F) * wander, strength * 7.0F * dt);
         }

         this.dropClock -= dt;
         if (!(this.dropClock > 0.0F)) {
            this.dropClock = 0.05F + 0.1F * (1.0F - strength);
            int drops = 0xFF000000 | (this.color >> 16 & 0xFF) / 2 + 112 << 16 | (this.color >> 8 & 0xFF) / 2 + 112 << 8 | (this.color & 0xFF) / 2 + 112;
            if (!options.stream()) {
               Vector3f fallDown = new Vector3f(this.to).sub(this.from).mul(4.0F);
               station.spawnParticles(StationsParticles.DROPLET, this.from, fallDown, 0.1F, 2, drops);
            }

            if (Math.random() < 0.55) {
               station.spawnParticles(StationsParticles.SPLASH, this.to, new Vector3f(0.0F, 7.0F + 6.0F * strength, 0.0F), 0.45F, 1, drops);
            }

            if (this.into != null && Math.random() < 0.3 * strength && this.into.liquid().fraction() > 0.01F) {
               station.spawnInLiquid(StationsParticles.BUBBLE, this.into.id(), 1, 0, new Vector3f(0.0F, 4.0F, 0.0F));
            }
         }
      }

      private void at(float s, float time, float strength, Vector3f dest) {
         dest.set(this.from.x + (this.to.x - this.from.x) * s, this.from.y + (this.to.y - this.from.y) * s * s, this.from.z + (this.to.z - this.from.z) * s);
         float waver = s * (0.1F + 0.14F * (1.0F - strength));
         dest.x = dest.x + (float)Math.sin(s * 9.0F - time * 17.0F) * waver;
         dest.z = dest.z + (float)Math.cos(s * 7.0F - time * 13.0F) * waver;
      }

      void render(PoseStack poseStack, SceneBuffers buffers, Vector3fc view, int light, float width) {
         if (this.look != null && !(this.head <= this.tail)) {
            TextureAtlasSprite sprite = SceneDraw.blockSprite(this.look.sprite());
            VertexConsumer consumer = buffers.getBuffer(StationsRenderTypes.translucentCullBlockSheet());
            Pose pose = poseStack.last();
            int packed = this.look.emissive() ? 15728880 : light;
            float time = (float)(Util.getMillis() % 100000L) / 1000.0F;
            float strength = Math.max(0.1F, Math.min(1.0F, this.flow));
            float base = width * (float)Math.sqrt(strength);
            float red = (this.color >> 16 & 0xFF) / 255.0F;
            float green = (this.color >> 8 & 0xFF) / 255.0F;
            float blue = (this.color & 0xFF) / 255.0F;
            float alpha = Math.max(0.72F, (this.color >>> 24) / 255.0F);
            Vector3f toCamera = new Vector3f(view).negate();
            Vector3f a = new Vector3f();
            Vector3f b = new Vector3f();
            Vector3f tangent = new Vector3f();
            Vector3f side = new Vector3f();
            Vector3f nextSide = new Vector3f();

            for (int i = 0; i < 12; i++) {
               float s0 = this.tail + (this.head - this.tail) * i / 12.0F;
               float s1 = this.tail + (this.head - this.tail) * (i + 1) / 12.0F;
               this.at(s0, time, strength, a);
               this.at(s1, time, strength, b);
               tangent.set(b).sub(a);
               if (!(tangent.lengthSquared() < 1.0E-8F)) {
                  tangent.cross(toCamera, side).normalize();
                  nextSide.set(side);
                  float w0 = base * 0.5F / (float)Math.sqrt(1.0F + 3.0F * s0);
                  float w1 = base * 0.5F / (float)Math.sqrt(1.0F + 3.0F * s1);
                  float glow0 = 1.0F + 0.16F * (float)Math.sin(s0 * 13.0F - time * 21.0F);
                  float glow1 = 1.0F + 0.16F * (float)Math.sin(s1 * 13.0F - time * 21.0F);

                  for (int strip = 0; strip < PourStreams.ACROSS.length - 1; strip++) {
                     float e0 = PourStreams.ACROSS[strip];
                     float e1 = PourStreams.ACROSS[strip + 1];
                     float solid0 = PourStreams.SOLID[strip];
                     float solid1 = PourStreams.SOLID[strip + 1];
                     corner(consumer, pose, sprite, a, side, e0 * w0, e0, s0, time, red * glow0, green * glow0, blue * glow0, alpha * solid0, packed);
                     corner(consumer, pose, sprite, a, side, e1 * w0, e1, s0, time, red * glow0, green * glow0, blue * glow0, alpha * solid1, packed);
                     corner(consumer, pose, sprite, b, side, e1 * w1, e1, s1, time, red * glow1, green * glow1, blue * glow1, alpha * solid1, packed);
                     corner(consumer, pose, sprite, b, side, e0 * w1, e0, s1, time, red * glow1, green * glow1, blue * glow1, alpha * solid0, packed);
                  }
               }
            }
         }
      }

      private static void corner(
         VertexConsumer consumer,
         Pose pose,
         TextureAtlasSprite sprite,
         Vector3f at,
         Vector3f side,
         float offset,
         float across,
         float along,
         float time,
         float r,
         float g,
         float b,
         float a,
         int light
      ) {
         Vector3f point = pose.pose().transformPosition(at.x + side.x * offset, at.y + side.y * offset, at.z + side.z * offset, new Vector3f());
         Vector3f normal = pose.normal().transform(0.0F, 1.0F, 0.0F, new Vector3f());
         float running = along * 1.5F - time * 2.4F;
         float wave = 0.02F + Math.abs(running - (float)Math.floor(running) - 0.5F) * 1.92F;
         float u = sprite.getU0() + (sprite.getU1() - sprite.getU0()) * (0.5F + across * 0.1F);
         float v = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * wave;
         int color = ARGB.colorFromFloat(Math.max(0.0F, Math.min(a, 1.0F)), Math.min(r, 1.0F), Math.min(g, 1.0F), Math.min(b, 1.0F));
         consumer.addVertex(point.x, point.y, point.z, color, u, v, OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
      }
   }
}
