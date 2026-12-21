package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.api.client.LiquidLook;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.MassLook;
import com.aura.lamplight.ambrosia.stations.api.scene.TankBinding;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientRegistry;
import com.aura.lamplight.ambrosia.stations.impl.client.render.StationsRenderTypes;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.stations.impl.liquid.LiquidVolume;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class LiquidRenderer {
   private static final int SEGMENTS = 14;
   private static final int MAX_POINTS = 18;
   private static final int WAVE_POINTS = 24;
   private static final float[] CALM_RINGS = new float[]{0.0F, 0.86F, 1.0F};
   private static final float[] WAVE_RINGS = new float[]{0.0F, 0.22F, 0.44F, 0.64F, 0.8F, 0.92F, 1.0F};
   private static final int MAX_VERTICES = 168;
   private static final float SKY_R = 0.85F;
   private static final float SKY_G = 0.93F;
   private static final float SKY_B = 1.0F;
   private static final float NEAR_PATH = 0.6F;
   private static final float NEAR_PATH_DEEP = 0.7F;
   private static final float FAR_PATH = 0.35F;
   private static final float FAR_PATH_DEEP = 0.35F;
   static final float SURFACE_PATH = 0.85F;
   private static final float SPRITE_SIZE = 16.0F;
   static final float SPRITE_INSET = 0.02F;
   private static final int MOTTLE_CELLS = 16;
   private static final float HALF_CELLS_FROM = 16.0F;
   private static final float QUARTER_CELLS_FROM = 28.0F;
   private static final float MOTTLE_UPRIGHT = 0.985F;
   static final float MOTTLE_SCALE = 0.6F;
   static final float MOTTLE_DETAIL = 2.2F;
   static final float MOTTLE_STEPS = 7.0F;
   static final float MOTTLE_STRENGTH = 0.24F;
   private static final int SEETHE_CELLS = 2;
   private static final float SEETHE_BEAT = 5.0F;
   private static final float SEETHE_AT_WALL = 0.5F;
   private static final float SEETHE_INSIDE = 0.2F;
   private static final float SEETHE_LIGHT = 0.32F;
   private static final float FOAM_SCALE = 0.45F;
   private static final float FOAM_DETAIL = 1.7F;
   private static final float FOAM_SHADE = 0.14F;
   private static final float FOAM_EDGE = 0.07F;
   static final float WAKE_STEPS = 8.0F;
   static final float WAKE_GLOSS = 0.3F;
   private static final float MIN_WAVE_SIZE = 3.0F;
   private static final float FULLEST = 0.995F;
   private static final float MOTTLE_WAVE_LIGHT = 6.0F;
   private static final float[] RING_X = new float[14];
   private static final float[] RING_Z = new float[14];
   private static final float[] POLY_A = new float[54];
   private static final float[] POLY_B = new float[54];
   private static final float[] CUT = new float[126];
   private static final float[] ANGLES = new float[42];
   private static final float[] EDGE = new float[72];
   private static final float[] VERTS = new float[504];
   private static final float[] NORMALS = new float[504];
   private static final float[] COLORS = new float[672];
   private static final Vector3f POINT = new Vector3f();
   private static final Vector3f NORMAL = new Vector3f();
   private static final float[] MIXED = new float[4];
   private static final int FAR_STEPS = 32;
   private static final float[] FAR_SHADE = new float[33];
   private static final float[] FAR_OPACITY = new float[33];
   private static final float OPAQUE = 0.985F;

   private LiquidRenderer() {
   }

   public static void render(TankBinding binding, LiquidSim sim, Vector3fc up, Vector3fc lightDir, PoseStack poseStack, SceneBuffers buffers, int light) {
      render(binding, sim, up, lightDir, poseStack, buffers, light, 0.0F);
   }

   public static void render(
      TankBinding binding, LiquidSim sim, Vector3fc up, Vector3fc lightDir, PoseStack poseStack, SceneBuffers buffers, int light, float distance
   ) {
      LiquidLook look = sim.look();
      float fraction = sim.fraction();
      if (look != null && !(fraction < 0.002F)) {
         MassLook mass = sim.massLook();
         float thick = sim.thickness();
         boolean massy = mass != null && thick > 0.002F;
         int color = sim.color();
         if (massy) {
            up = new Vector3f(up).lerp(new Vector3f(0.0F, 1.0F, 0.0F), thick).normalize();
            color = MassRenderer.toward(color, mass, thick);
         }

         Box inner = binding.inner();
         float cx = (inner.from().x() + inner.to().x()) / 2.0F;
         float cy = (inner.from().y() + inner.to().y()) / 2.0F;
         float cz = (inner.from().z() + inner.to().z()) / 2.0F;
         float hx = Math.max(0.05F, (inner.to().x() - inner.from().x()) / 2.0F - binding.inset());
         float hy = (inner.to().y() - inner.from().y()) / 2.0F;
         float hz = Math.max(0.05F, (inner.to().z() - inner.from().z()) / 2.0F - binding.inset());
         float level = LiquidVolume.level(hx, hy, hz, up.x(), up.y(), up.z(), Math.min(fraction, 0.995F));
         int count = binding.round() ? 14 : 4;

         for (int i = 0; i < count; i++) {
            if (binding.round()) {
               double angle = (Math.PI * 2) * i / count;
               RING_X[i] = (float)Math.cos(angle) * hx;
               RING_Z[i] = (float)Math.sin(angle) * hz;
            } else {
               RING_X[i] = i != 0 && i != 3 ? -hx : hx;
               RING_Z[i] = i != 0 && i != 1 ? -hz : hz;
            }
         }

         TextureAtlasSprite sprite = SceneDraw.blockSprite(look.sprite());
         LiquidRenderer.Pass pass = new LiquidRenderer.Pass(
            buffers.getBuffer(StationsRenderTypes.translucentCullBlockSheet()),
            poseStack.last(),
            sprite,
            look.emissive() ? 15728880 : light,
            color,
            cx,
            cy,
            cz,
            Math.max(hy, 0.5F),
            up,
            level,
            Math.max(16.0F, (hx + hz / 2.0F) * 2.0F),
            Math.max(16.0F, (hz + hy) * 2.0F)
         );
         pass.eye = poseStack.last().pose().invert(new Matrix4f()).transformPosition(new Vector3f()).sub(cx, cy, cz);
         pass.sheen = 1.0F - 0.75F * look.viscosity();
         pass.hx = hx;
         pass.hy = hy;
         pass.hz = hz;
         pass.round = binding.round();
         if (!massy || binding.wallGap() <= 0.0F) {
            for (int i = 0; i < count; i++) {
               int j = (i + 1) % count;
               set(POLY_A, 0, RING_X[i], -hy, RING_Z[i]);
               set(POLY_A, 1, RING_X[i], hy, RING_Z[i]);
               set(POLY_A, 2, RING_X[j], hy, RING_Z[j]);
               set(POLY_A, 3, RING_X[j], -hy, RING_Z[j]);
               int points = clip(POLY_A, 4, POLY_B, up, level);
               float nx = (RING_X[i] + RING_X[j]) / 2.0F;
               float nz = (RING_Z[i] + RING_Z[j]) / 2.0F;
               float length = Math.max(1.0E-4F, (float)Math.hypot(nx, nz));
               float out = ((pass.eye.x - nx) * nx + (pass.eye.z - nz) * nz) / length;
               if (!(out <= 0.0F)) {
                  pass.wall(POLY_B, points, nx / length, 0.0F, nz / length);
               }
            }

            for (int i = 0; i < count; i++) {
               set(POLY_A, i, RING_X[i], -hy, RING_Z[i]);
            }

            pass.wall(POLY_B, clip(POLY_A, count, POLY_B, up, level), 0.0F, -1.0F, 0.0F);

            for (int i = 0; i < count; i++) {
               set(POLY_A, i, RING_X[count - 1 - i], hy, RING_Z[count - 1 - i]);
            }

            pass.wall(POLY_B, clip(POLY_A, count, POLY_B, up, level), 0.0F, 1.0F, 0.0F);
         }

         int cuts = surfacePoints(count, hy, up, level);
         if (cuts >= 3 && mass != null && up.y() > 0.985F && pass.eye.y > 0.0F) {
            MassRenderer.draw(pass, binding, sim, mass, thick, lightDir, buffers, light, distance);
         } else if (cuts >= 3) {
            boolean waves = sim.isRippling() && Math.min(hx, hz) * 2.0F >= 3.0F;
            if ((sim.mottle() > 0.01F || sim.edgeBoil() > 0.01F || sim.foam() > 0.01F || sim.hasWake())
               && !binding.round()
               && up.y() > 0.985F
               && pass.eye.y > 0.0F) {
               int cells = distance < 16.0F ? 16 : (distance < 28.0F ? 8 : 4);
               pass.mottled(hx, hz, sim, lightDir, cells);
            } else {
               pass.surface(cuts, sim, lightDir, waves);
            }
         }
      }
   }

   private static void set(float[] points, int index, float x, float y, float z) {
      points[index * 3] = x;
      points[index * 3 + 1] = y;
      points[index * 3 + 2] = z;
   }

   private static int clip(float[] from, int count, float[] to, Vector3fc up, float level) {
      int out = 0;

      for (int i = 0; i < count; i++) {
         int j = (i + 1) % count;
         float x0 = from[i * 3];
         float y0 = from[i * 3 + 1];
         float z0 = from[i * 3 + 2];
         float x1 = from[j * 3];
         float y1 = from[j * 3 + 1];
         float z1 = from[j * 3 + 2];
         float d0 = up.x() * x0 + up.y() * y0 + up.z() * z0 - level;
         float d1 = up.x() * x1 + up.y() * y1 + up.z() * z1 - level;
         if (d0 <= 0.0F && out < 18) {
            set(to, out++, x0, y0, z0);
         }

         if (d0 < 0.0F != d1 < 0.0F && d0 != d1 && out < 18) {
            float t = d0 / (d0 - d1);
            set(to, out++, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t);
         }
      }

      return out;
   }

   private static int surfacePoints(int count, float hy, Vector3fc up, float level) {
      int found = 0;

      for (int i = 0; i < count; i++) {
         int j = (i + 1) % count;
         found = cut(found, RING_X[i], -hy, RING_Z[i], RING_X[i], hy, RING_Z[i], up, level);
         found = cut(found, RING_X[i], -hy, RING_Z[i], RING_X[j], -hy, RING_Z[j], up, level);
         found = cut(found, RING_X[i], hy, RING_Z[i], RING_X[j], hy, RING_Z[j], up, level);
      }

      return found;
   }

   private static int cut(int found, float x0, float y0, float z0, float x1, float y1, float z1, Vector3fc up, float level) {
      float d0 = up.x() * x0 + up.y() * y0 + up.z() * z0 - level;
      float d1 = up.x() * x1 + up.y() * y1 + up.z() * z1 - level;
      if (d0 < 0.0F != d1 < 0.0F && d0 != d1) {
         float t = d0 / (d0 - d1);
         set(CUT, found, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t);
         return found + 1;
      } else {
         return found;
      }
   }

   public static LiquidLook look(TankContents contents) {
      float a = 0.0F;
      float r = 0.0F;
      float g = 0.0F;
      float b = 0.0F;
      int total = Math.max(contents.amount(), 1);

      for (TankContents.Portion portion : contents.portions()) {
         int color = ClientRegistry.liquid(portion.liquid()).color();
         float weight = (float)portion.amount() / total;
         a += (color >>> 24) * weight;
         r += (color >> 16 & 0xFF) * weight;
         g += (color >> 8 & 0xFF) * weight;
         b += (color & 0xFF) * weight;
      }

      Identifier main = contents.main();
      LiquidLook mainLook = ClientRegistry.liquid(main);
      int blended = Math.round(a) << 24 | Math.round(r) << 16 | Math.round(g) << 8 | Math.round(b);
      return new LiquidLook(blended, mainLook.sprite(), mainLook.emissive(), mainLook.viscosity());
   }

   static final class Pass {
      final VertexConsumer consumer;
      final Pose pose;
      private final float u0;
      private final float uSpan;
      private final float v0;
      private final float vSpan;
      final int light;
      final float red;
      final float green;
      final float blue;
      private final float clearness;
      final float cx;
      final float cy;
      final float cz;
      private final float depthScale;
      final Vector3fc up;
      final float level;
      private final float spriteWidth;
      private final float spriteHeight;
      Vector3f eye;
      private float sheen = 1.0F;
      float hx;
      float hy;
      float hz;
      private boolean round;
      final float[] mixed = LiquidRenderer.MIXED;
      private float farDeepest = -1.0F;

      Pass(
         VertexConsumer consumer,
         Pose pose,
         TextureAtlasSprite sprite,
         int light,
         int color,
         float cx,
         float cy,
         float cz,
         float depthScale,
         Vector3fc up,
         float level,
         float spriteWidth,
         float spriteHeight
      ) {
         this.consumer = consumer;
         this.pose = pose;
         this.u0 = sprite.getU0();
         this.uSpan = sprite.getU1() - this.u0;
         this.v0 = sprite.getV0();
         this.vSpan = sprite.getV1() - this.v0;
         this.light = light;
         this.clearness = (float)Math.log(Math.max(1.0F - (color >>> 24) / 255.0F, 0.002F));
         this.red = (color >> 16 & 0xFF) / 255.0F;
         this.green = (color >> 8 & 0xFF) / 255.0F;
         this.blue = (color & 0xFF) / 255.0F;
         this.cx = cx;
         this.cy = cy;
         this.cz = cz;
         this.depthScale = depthScale;
         this.up = up;
         this.level = level;
         this.spriteWidth = spriteWidth;
         this.spriteHeight = spriteHeight;
      }

      void wall(float[] points, int count, float nx, float ny, float nz) {
         if (count >= 3) {
            for (int first = 1; first < count - 1; first += 2) {
               int second = Math.min(first + 1, count - 1);
               int third = Math.min(first + 2, count - 1);
               this.vertexOf(points, 0, nx, ny, nz);
               this.vertexOf(points, first, nx, ny, nz);
               this.vertexOf(points, second, nx, ny, nz);
               this.vertexOf(points, third, nx, ny, nz);
            }
         }
      }

      private void vertexOf(float[] points, int index, float nx, float ny, float nz) {
         float x = points[index * 3];
         float y = points[index * 3 + 1];
         float z = points[index * 3 + 2];
         float deep = this.deepAt(x, y, z);
         float shade = 1.0F - 0.42F * deep;
         this.behind(x, y, z, this.red * shade, this.green * shade, this.blue * shade, this.thickness(0.6F + 0.7F * deep));
         this.emit(x, y, z, nx, ny, nz, this.mixed[0], this.mixed[1], this.mixed[2], this.mixed[3]);
      }

      private float deepAt(float x, float y, float z) {
         float depth = Math.max(0.0F, this.level - (this.up.x() * x + this.up.y() * y + this.up.z() * z));
         return 1.0F - (float)Math.exp(-depth / (this.depthScale * 1.1F));
      }

      float thickness(float path) {
         return 1.0F - (float)Math.exp(this.clearness * path);
      }

      void behind(float x, float y, float z, float r, float g, float b, float a) {
         float front = Clamp.clamp(a, 0.0F, 1.0F);
         if (front >= 0.985F) {
            this.mixed[0] = r;
            this.mixed[1] = g;
            this.mixed[2] = b;
            this.mixed[3] = front;
         } else {
            float dx = x - this.eye.x;
            float dy = y - this.eye.y;
            float dz = z - this.eye.z;
            float leaves = Float.MAX_VALUE;
            if (dy < 0.0F) {
               leaves = (-this.hy - y) / dy;
            }

            if (this.round) {
               float qa = dx * dx / (this.hx * this.hx) + dz * dz / (this.hz * this.hz);
               float qb = 2.0F * (x * dx / (this.hx * this.hx) + z * dz / (this.hz * this.hz));
               float qc = x * x / (this.hx * this.hx) + z * z / (this.hz * this.hz) - 1.0F;
               float under = qb * qb - 4.0F * qa * qc;
               if (qa > 1.0E-9F && under >= 0.0F) {
                  leaves = Math.min(leaves, Math.max(0.0F, (-qb + (float)Math.sqrt(under)) / (2.0F * qa)));
               }
            } else {
               if (dx > 1.0E-6F) {
                  leaves = Math.min(leaves, (this.hx - x) / dx);
               } else if (dx < -1.0E-6F) {
                  leaves = Math.min(leaves, (-this.hx - x) / dx);
               }

               if (dz > 1.0E-6F) {
                  leaves = Math.min(leaves, (this.hz - z) / dz);
               } else if (dz < -1.0E-6F) {
                  leaves = Math.min(leaves, (-this.hz - z) / dz);
               }
            }

            float rise = this.up.x() * dx + this.up.y() * dy + this.up.z() * dz;
            float below = this.level - (this.up.x() * x + this.up.y() * y + this.up.z() * z);
            boolean throughSurface = rise > 1.0E-6F && below / rise < leaves;
            if (!throughSurface && leaves != Float.MAX_VALUE && !(leaves < 0.0F)) {
               if (this.farDeepest < 0.0F) {
                  this.farSide();
               }

               float depth = this.level - (this.up.x() * (x + dx * leaves) + this.up.y() * (y + dy * leaves) + this.up.z() * (z + dz * leaves));
               float at = Clamp.clamp(depth / this.farDeepest, 0.0F, 1.0F) * 32.0F;
               int step = Math.min((int)at, 31);
               float shade = Mth.lerp(at - step, LiquidRenderer.FAR_SHADE[step], LiquidRenderer.FAR_SHADE[step + 1]);
               float back = Mth.lerp(at - step, LiquidRenderer.FAR_OPACITY[step], LiquidRenderer.FAR_OPACITY[step + 1]) * (1.0F - front);
               float both = front + back;
               if (both < 1.0E-4F) {
                  this.mixed[0] = r;
                  this.mixed[1] = g;
                  this.mixed[2] = b;
                  this.mixed[3] = front;
               } else {
                  this.mixed[0] = (r * front + this.red * shade * back) / both;
                  this.mixed[1] = (g * front + this.green * shade * back) / both;
                  this.mixed[2] = (b * front + this.blue * shade * back) / both;
                  this.mixed[3] = both;
               }
            } else {
               this.mixed[0] = r;
               this.mixed[1] = g;
               this.mixed[2] = b;
               this.mixed[3] = front;
            }
         }
      }

      private void farSide() {
         this.farDeepest = Math.max(0.001F, this.level + Math.abs(this.up.x()) * this.hx + Math.abs(this.up.y()) * this.hy + Math.abs(this.up.z()) * this.hz);

         for (int step = 0; step <= 32; step++) {
            float deep = 1.0F - (float)Math.exp(-this.farDeepest * step / 32.0F / (this.depthScale * 1.1F));
            LiquidRenderer.FAR_SHADE[step] = 0.8F - 0.3F * deep;
            LiquidRenderer.FAR_OPACITY[step] = this.thickness(0.35F + 0.35F * deep);
         }
      }

      void emit(float x, float y, float z, float nx, float ny, float nz, float r, float g, float b, float a) {
         this.pose.pose().transformPosition(x + this.cx, y + this.cy, z + this.cz, LiquidRenderer.POINT);
         this.pose.normal().transform(nx, ny, nz, LiquidRenderer.NORMAL);
         float u = this.u0 + this.uSpan * Clamp.clamp(0.5F + (x + z * 0.5F) / this.spriteWidth, 0.02F, 0.98F);
         float v = this.v0 + this.vSpan * Clamp.clamp(0.5F + (z + y) / this.spriteHeight, 0.02F, 0.98F);
         this.consumer
            .addVertex(
               LiquidRenderer.POINT.x,
               LiquidRenderer.POINT.y,
               LiquidRenderer.POINT.z,
               ARGB.colorFromFloat(Clamp.clamp(a, 0.0F, 1.0F), Math.min(r, 1.0F), Math.min(g, 1.0F), Math.min(b, 1.0F)),
               u,
               v,
               OverlayTexture.NO_OVERLAY,
               this.light,
               LiquidRenderer.NORMAL.x,
               LiquidRenderer.NORMAL.y,
               LiquidRenderer.NORMAL.z
            );
      }

      void mottled(float hx, float hz, LiquidSim sim, Vector3fc lightDir, int cells) {
         int span = 16 / cells;
         int seethe = Math.max(1, 2 / span);
         float rimLight = 0.2F / span;
         float rimAlpha = 0.15F / span;
         boolean waves = sim.isRippling();
         float cos = Mth.cos(sim.turned());
         float sin = Mth.sin(sim.turned());
         float strength = sim.mottle() * 0.24F;
         float a = this.thickness(0.85F);

         for (int row = 0; row < cells; row++) {
            float z0 = -hz + 2.0F * hz * row / cells;
            float z1 = -hz + 2.0F * hz * (row + 1) / cells;

            for (int column = 0; column < cells; column++) {
               float x0 = -hx + 2.0F * hx * column / cells;
               float x1 = -hx + 2.0F * hx * (column + 1) / cells;
               float mx = (x0 + x1) / 2.0F;
               float mz = (z0 + z1) / 2.0F;
               float sx = mx * cos + mz * sin;
               float sz = mz * cos - mx * sin;
               float value = 0.65F * noise(sx * 0.6F, sz * 0.6F) + 0.35F * noise(sx * 2.2F + 7.0F, sz * 2.2F + 3.0F);
               float stepped = Math.round(value * 7.0F) / 7.0F - 0.5F;
               float middle = 1.0F - Math.max(Math.abs(mx) / hx, Math.abs(mz) / hz);
               float body = 1.0F + stepped * strength * 2.0F + middle * sim.mottle() * 0.12F;
               boolean rim = row == 0 || column == 0 || row == cells - 1 || column == cells - 1;
               float r = this.red * body;
               float g = this.green * body;
               float b = this.blue * body;
               if (rim) {
                  r += (1.0F - r) * rimLight;
                  g += (1.0F - g) * rimLight;
                  b += (1.0F - b) * rimLight;
               }

               int fromWall = Math.min(Math.min(row, column), Math.min(cells - 1 - row, cells - 1 - column));
               if (fromWall < seethe && sim.edgeBoil() > 0.01F) {
                  int spot = row * cells + column;
                  int beat = Mth.floor(sim.clock() * 5.0F + hash(spot, 5) * 7.0F);
                  float chance = sim.edgeBoil() * (fromWall == 0 ? 0.5F : 0.2F);
                  if (hash(spot, beat) < chance) {
                     r += (1.0F - r) * 0.32F;
                     g += (1.0F - g) * 0.32F;
                     b += (1.0F - b) * 0.32F;
                  }
               }

               float alpha = rim ? a + rimAlpha : a;
               if (sim.foam() > 0.01F) {
                  float inward = fromWall / Math.max(1.0F, (cells - 1) / 2.0F);
                  float lace = 0.6F * noise(sx * 0.45F + 11.0F, sz * 0.45F + 5.0F) + 0.4F * (1.0F - inward);
                  float over = lace - (1.0F - sim.foam());
                  if (over > 0.0F) {
                     int foamColor = sim.foamColor();
                     float shade = 1.0F - 0.14F * (Math.round(noise(sx * 1.7F + 3.0F, sz * 1.7F + 9.0F) * 3.0F) / 3.0F);
                     float edge = over < 0.07F ? 0.55F : 1.0F;
                     r = Mth.lerp(edge, r, (foamColor >> 16 & 0xFF) / 255.0F * shade);
                     g = Mth.lerp(edge, g, (foamColor >> 8 & 0xFF) / 255.0F * shade);
                     b = Mth.lerp(edge, b, (foamColor & 0xFF) / 255.0F * shade);
                     alpha = Mth.lerp(edge, alpha, (foamColor >>> 24) / 255.0F);
                  }
               }

               if (waves) {
                  float u = 0.5F + mx / (2.0F * hx);
                  float v = 0.5F - mz / (2.0F * hz);
                  float e = 0.5F / cells;
                  float slopeX = (sim.height(u + e, v) - sim.height(u - e, v)) / (4.0F * e * hx);
                  float slopeZ = -(sim.height(u, v + e) - sim.height(u, v - e)) / (4.0F * e * hz);
                  float lit = Clamp.clamp((slopeX * lightDir.x() + slopeZ * lightDir.z()) * 6.0F, -0.3F, 0.45F);
                  lit = Math.round(lit * 8.0F) / 8.0F;
                  r = r * (1.0F + Math.min(0.0F, lit)) + (1.0F - r) * Math.max(0.0F, lit);
                  g = g * (1.0F + Math.min(0.0F, lit)) + (1.0F - g) * Math.max(0.0F, lit);
                  b = b * (1.0F + Math.min(0.0F, lit)) + (1.0F - b) * Math.max(0.0F, lit);
               }

               float wake = Math.round(sim.wakeShade(column * span + span / 2, row * span + span / 2) * 8.0F) / 8.0F;
               float gloss = Math.max(0.0F, wake) * 0.3F;
               r = r * (1.0F + wake) + (1.0F - r) * gloss;
               g = g * (1.0F + wake) + (1.0F - g) * gloss;
               b = b * (1.0F + wake) + (1.0F - b) * gloss;
               this.behind(mx, (this.level - this.up.x() * mx - this.up.z() * mz) / this.up.y(), mz, r, g, b, alpha);
               r = this.mixed[0];
               g = this.mixed[1];
               b = this.mixed[2];
               alpha = this.mixed[3];
               this.cell(x0, z0, sim, hx, hz, r, g, b, alpha);
               this.cell(x0, z1, sim, hx, hz, r, g, b, alpha);
               this.cell(x1, z1, sim, hx, hz, r, g, b, alpha);
               this.cell(x1, z0, sim, hx, hz, r, g, b, alpha);
            }
         }
      }

      private void cell(float x, float z, LiquidSim sim, float hx, float hz, float r, float g, float b, float a) {
         float flat = (this.level - this.up.x() * x - this.up.z() * z) / this.up.y();
         float wave = sim.height(0.5F + x / (2.0F * hx), 0.5F - z / (2.0F * hz));
         this.emit(x, flat - wave, z, this.up.x(), this.up.y(), this.up.z(), r, g, b, a);
      }

      static float noise(float x, float z) {
         int ix = Mth.floor(x);
         int iz = Mth.floor(z);
         float fx = x - ix;
         float fz = z - iz;
         fx = fx * fx * (3.0F - 2.0F * fx);
         fz = fz * fz * (3.0F - 2.0F * fz);
         float near = Mth.lerp(fx, hash(ix, iz), hash(ix + 1, iz));
         float far = Mth.lerp(fx, hash(ix, iz + 1), hash(ix + 1, iz + 1));
         return Mth.lerp(fz, near, far);
      }

      static float hash(int x, int z) {
         int h = x * 374761393 + z * 668265263;
         h = (h ^ h >>> 13) * 1274126177;
         return ((h ^ h >>> 16) & 65535) / 65535.0F;
      }

      void surface(int cuts, LiquidSim sim, Vector3fc lightDir, boolean waves) {
         Vector3f t1 = new Vector3f(1.0F, 0.0F, 0.0F).fma(-this.up.x(), this.up);
         if (t1.lengthSquared() < 1.0E-4F) {
            t1.set(0.0F, 0.0F, 1.0F).fma(-this.up.z(), this.up);
         }

         t1.normalize();
         Vector3f t2 = new Vector3f(this.up).cross(t1);
         float mx = 0.0F;
         float my = 0.0F;
         float mz = 0.0F;

         for (int i = 0; i < cuts; i++) {
            mx += LiquidRenderer.CUT[i * 3];
            my += LiquidRenderer.CUT[i * 3 + 1];
            mz += LiquidRenderer.CUT[i * 3 + 2];
         }

         mx /= cuts;
         my /= cuts;
         mz /= cuts;
         float extent1 = 0.001F;
         float extent2 = 0.001F;

         for (int i = 0; i < cuts; i++) {
            float dx = LiquidRenderer.CUT[i * 3] - mx;
            float dy = LiquidRenderer.CUT[i * 3 + 1] - my;
            float dz = LiquidRenderer.CUT[i * 3 + 2] - mz;
            float a = dx * t1.x + dy * t1.y + dz * t1.z;
            float b = dx * t2.x + dy * t2.y + dz * t2.z;
            extent1 = Math.max(extent1, Math.abs(a));
            extent2 = Math.max(extent2, Math.abs(b));
            LiquidRenderer.ANGLES[i] = (float)Math.atan2(b, a);
         }

         for (int i = 1; i < cuts; i++) {
            float angle = LiquidRenderer.ANGLES[i];
            float x = LiquidRenderer.CUT[i * 3];
            float y = LiquidRenderer.CUT[i * 3 + 1];
            float z = LiquidRenderer.CUT[i * 3 + 2];

            int j;
            for (j = i - 1; j >= 0 && LiquidRenderer.ANGLES[j] > angle; j--) {
               LiquidRenderer.ANGLES[j + 1] = LiquidRenderer.ANGLES[j];
               LiquidRenderer.set(LiquidRenderer.CUT, j + 1, LiquidRenderer.CUT[j * 3], LiquidRenderer.CUT[j * 3 + 1], LiquidRenderer.CUT[j * 3 + 2]);
            }

            LiquidRenderer.ANGLES[j + 1] = angle;
            LiquidRenderer.set(LiquidRenderer.CUT, j + 1, x, y, z);
         }

         int points = waves ? 24 : Math.min(cuts, 24);

         for (int i = 0; i < points; i++) {
            float at = (float)i / points * cuts;
            int a = (int)at % cuts;
            int b = (a + 1) % cuts;
            float t = at - (int)at;
            LiquidRenderer.set(
               LiquidRenderer.EDGE,
               i,
               LiquidRenderer.CUT[a * 3] + (LiquidRenderer.CUT[b * 3] - LiquidRenderer.CUT[a * 3]) * t,
               LiquidRenderer.CUT[a * 3 + 1] + (LiquidRenderer.CUT[b * 3 + 1] - LiquidRenderer.CUT[a * 3 + 1]) * t,
               LiquidRenderer.CUT[a * 3 + 2] + (LiquidRenderer.CUT[b * 3 + 2] - LiquidRenderer.CUT[a * 3 + 2]) * t
            );
         }

         float[] rings = waves ? LiquidRenderer.WAVE_RINGS : LiquidRenderer.CALM_RINGS;
         Vector3f view = new Vector3f();
         Vector3f half = new Vector3f();
         Vector3f normal = new Vector3f();
         float mean = this.up.x() * mx + this.up.y() * my + this.up.z() * mz;
         boolean above = this.up.x() * this.eye.x + this.up.y() * this.eye.y + this.up.z() * this.eye.z >= mean;

         for (int ring = 0; ring < rings.length; ring++) {
            float out = rings[ring];
            boolean rim = ring == rings.length - 1;

            for (int i = 0; i < points; i++) {
               int at = ring * points + i;
               float x = mx + (LiquidRenderer.EDGE[i * 3] - mx) * out;
               float y = my + (LiquidRenderer.EDGE[i * 3 + 1] - my) * out;
               float z = mz + (LiquidRenderer.EDGE[i * 3 + 2] - mz) * out;
               float s1 = (x - mx) * t1.x + (y - my) * t1.y + (z - mz) * t1.z;
               float s2 = (x - mx) * t2.x + (y - my) * t2.y + (z - mz) * t2.z;
               float u = 0.5F + s1 / (extent1 * 2.0F);
               float v = 0.5F + s2 / (extent2 * 2.0F);
               normal.set(this.up);
               if (waves) {
                  float lift = rim ? 0.0F : -sim.height(u, v);
                  x += this.up.x() * lift;
                  y += this.up.y() * lift;
                  z += this.up.z() * lift;
                  float e = 0.09F;
                  float slopeU = (sim.height(u + e, v) - sim.height(u - e, v)) / (4.0F * e * extent1);
                  float slopeV = (sim.height(u, v + e) - sim.height(u, v - e)) / (4.0F * e * extent2);
                  normal.fma(slopeU * 2.2F, t1).fma(slopeV * 2.2F, t2).normalize();
               }

               LiquidRenderer.set(LiquidRenderer.VERTS, at, x, y, z);
               LiquidRenderer.set(LiquidRenderer.NORMALS, at, normal.x, normal.y, normal.z);
               view.set(this.eye).sub(x, y, z).normalize();
               float facing = Math.abs(normal.dot(view));
               float grazing = 1.0F - facing;
               float fresnel = 0.04F + 0.96F * grazing * grazing * grazing * grazing;
               float highlight = 0.0F;
               if (above) {
                  half.set(lightDir).add(view).normalize();
                  float dot = Math.max(0.0F, normal.dot(half));
                  highlight = (float)Math.pow(dot, 48.0) * this.sheen;
               }

               float sky = above ? fresnel * 0.75F : 0.0F;
               float slope = waves
                  ? (normal.dot(lightDir) - this.up.x() * lightDir.x() - this.up.y() * lightDir.y() - this.up.z() * lightDir.z()) * 2.4F * this.sheen
                  : 0.0F;
               float body = (above ? 1.06F : 0.7F) + Clamp.clamp(slope, -0.35F, 0.6F);
               float r = this.red * body * (1.0F - sky) + 0.85F * sky + highlight;
               float g = this.green * body * (1.0F - sky) + 0.93F * sky + highlight;
               float b = this.blue * body * (1.0F - sky) + 1.0F * sky + highlight;
               float a = this.thickness(0.85F) + fresnel * 0.4F + highlight * 0.6F;
               if (rim) {
                  r += (1.0F - r) * 0.45F;
                  g += (1.0F - g) * 0.45F;
                  b += (1.0F - b) * 0.45F;
                  a += 0.22F;
               }

               if (above) {
                  this.behind(x, y, z, r, g, b, a);
                  r = this.mixed[0];
                  g = this.mixed[1];
                  b = this.mixed[2];
                  a = this.mixed[3];
               }

               LiquidRenderer.COLORS[at * 4] = r;
               LiquidRenderer.COLORS[at * 4 + 1] = g;
               LiquidRenderer.COLORS[at * 4 + 2] = b;
               LiquidRenderer.COLORS[at * 4 + 3] = a;
            }
         }

         for (int ring = 0; ring < rings.length - 1; ring++) {
            for (int i = 0; i < points; i++) {
               int j = (i + 1) % points;
               int innerA = ring * points + i;
               int outerA = innerA + points;
               int innerB = ring * points + j;
               int outerB = innerB + points;
               if (above) {
                  this.surfaceVertex(innerA, 1.0F);
                  this.surfaceVertex(outerA, 1.0F);
                  this.surfaceVertex(outerB, 1.0F);
                  this.surfaceVertex(innerB, 1.0F);
               } else {
                  this.surfaceVertex(innerB, -1.0F);
                  this.surfaceVertex(outerB, -1.0F);
                  this.surfaceVertex(outerA, -1.0F);
                  this.surfaceVertex(innerA, -1.0F);
               }
            }
         }
      }

      private void surfaceVertex(int index, float side) {
         this.emit(
            LiquidRenderer.VERTS[index * 3],
            LiquidRenderer.VERTS[index * 3 + 1],
            LiquidRenderer.VERTS[index * 3 + 2],
            LiquidRenderer.NORMALS[index * 3] * side,
            LiquidRenderer.NORMALS[index * 3 + 1] * side,
            LiquidRenderer.NORMALS[index * 3 + 2] * side,
            LiquidRenderer.COLORS[index * 4],
            LiquidRenderer.COLORS[index * 4 + 1],
            LiquidRenderer.COLORS[index * 4 + 2],
            LiquidRenderer.COLORS[index * 4 + 3]
         );
      }
   }
}
