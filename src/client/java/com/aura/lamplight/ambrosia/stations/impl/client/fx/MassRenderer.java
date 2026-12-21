package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.LiquidLook;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.scene.MassLook;
import com.aura.lamplight.ambrosia.stations.api.scene.TankBinding;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.render.StationsRenderTypes;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class MassRenderer {
   static final float THINNEST = 0.002F;
   private static final int MOST_CELLS = 28;
   private static final int FEWEST_CELLS = 2;
   private static final float[] DETAIL_FROM = new float[]{4.0F, 10.0F, 20.0F};
   private static final int[] DETAIL_CELLS = new int[]{16, 8, 4};
   private static final int RELIEF_CELLS = 8;
   private static final int SHEEN_CELLS = 8;
   private static final int MOST_POINTS = 841;
   private static final float RELIEF_SIDE = 2.5F;
   private static final float AMBIENT = 0.4F;
   private static final float DIFFUSE = 0.6F;
   private static final float DARKEST = 0.65F;
   private static final float BRIGHTEST = 1.2F;
   private static final float BASE = 0.94F;
   private static final float CAVITY = 0.32F;
   private static final float CAVITY_MOST = 0.22F;
   private static final float RIDGE_MOST = 0.06F;
   private static final float CONTACT = 0.24F;
   private static final float CONTACT_WIDTH = 0.6F;
   private static final float MENISCUS = 0.28F;
   private static final float MENISCUS_WIDTH = 1.0F;
   private static final float MENISCUS_CLIMB = 0.6F;
   private static final float GRAIN = 0.2F;
   private static final float GRAIN_SCALE = 1.3F;
   private static final float GRAIN_DETAIL = 3.1F;
   private static final float LUMPS = 0.55F;
   private static final float LUMP_RISE = 0.14F;
   private static final float LUMP_EDGE = 5.0F;
   private static final float SHEEN = 0.9F;
   private static final float SHARP_LEAST = 0.8F;
   private static final float SHARP_MOST = 2.2F;
   private static final float SHINE_FROM = 0.004F;
   private static final float GLOSS_LIFT = 0.004F;
   private static final float HIGHLIGHT_R = 1.0F;
   private static final float HIGHLIGHT_G = 0.98F;
   private static final float HIGHLIGHT_B = 0.93F;
   private static final float TRAIL = 0.35F;
   private static final float[] PX = new float[841];
   private static final float[] PY = new float[841];
   private static final float[] PZ = new float[841];
   private static final float[] NX = new float[841];
   private static final float[] NY = new float[841];
   private static final float[] NZ = new float[841];
   private static final float[] SHADE = new float[841];
   private static final float[] SHINE = new float[841];
   private static final float[] TU = new float[841];
   private static final float[] TV = new float[841];
   private static final float[] TURNED_X = new float[841];
   private static final float[] TURNED_Z = new float[841];
   private static final float[] LUMP = new float[841];
   private static final Vector3f POINT = new Vector3f();
   private static final Vector3f NORMAL = new Vector3f();
   private static final Map<TextureAtlasSprite, Integer> AVERAGES = new WeakHashMap<>();

   private MassRenderer() {
   }

   static int toward(int argb, MassLook look, float thick) {
      int mass = average(look);
      float t = Clamp.clamp(thick, 0.0F, 1.0F);
      int a = Math.round(Mth.lerp(t, argb >>> 24, 255.0F));
      int r = Math.round(Mth.lerp(t, argb >> 16 & 0xFF, mass >> 16 & 0xFF));
      int g = Math.round(Mth.lerp(t, argb >> 8 & 0xFF, mass >> 8 & 0xFF));
      int b = Math.round(Mth.lerp(t, argb & 0xFF, mass & 0xFF));
      return a << 24 | r << 16 | g << 8 | b;
   }

   static int average(MassLook look) {
      TextureAtlasSprite sprite = SceneDraw.blockSprite(look.texture());
      int own = AVERAGES.computeIfAbsent(sprite, MassRenderer::measure);
      int tint = look.tint();
      return Math.round((own >> 16 & 0xFF) * (tint >> 16 & 0xFF) / 255.0F) << 16
         | Math.round((own >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255.0F) << 8
         | Math.round((own & 0xFF) * (tint & 0xFF) / 255.0F);
   }

   private static int measure(TextureAtlasSprite sprite) {
      Identifier name = sprite.contents().name();
      Identifier file = name.withPath("textures/" + name.getPath() + ".png");

      try (InputStream in = Minecraft.getInstance().getResourceManager().open(file)) {
         NativeImage image;
         label117: {
            image = NativeImage.read(in);

            int var20;
            try {
               long red = 0L;
               long green = 0L;
               long blue = 0L;
               int count = 0;

               for (int y = 0; y < Math.min(sprite.contents().height(), image.getHeight()); y++) {
                  for (int x = 0; x < Math.min(sprite.contents().width(), image.getWidth()); x++) {
                     int argb = image.getPixel(x, y);
                     if (argb >>> 24 != 0) {
                        red += argb >> 16 & 0xFF;
                        green += argb >> 8 & 0xFF;
                        blue += argb & 0xFF;
                        count++;
                     }
                  }
               }

               if (count <= 0) {
                  break label117;
               }

               var20 = (int)(red / count) << 16 | (int)(green / count) << 8 | (int)(blue / count);
            } catch (Throwable var17) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var16) {
                     var17.addSuppressed(var16);
                  }
               }

               throw var17;
            }

            if (image != null) {
               image.close();
            }

            return var20;
         }

         if (image != null) {
            image.close();
         }

         return 16777215;
      } catch (IOException | RuntimeException e) {
         StationsMod.LOGGER.debug("No colour read from {} for a mass: {}", file, e.toString());
         return 16777215;
      }
   }

   static void draw(
      LiquidRenderer.Pass pass,
      TankBinding binding,
      LiquidSim sim,
      MassLook look,
      float thick,
      Vector3fc lightDir,
      SceneBuffers buffers,
      int light,
      float distance
   ) {
      float hx = pass.hx;
      float hz = pass.hz;
      float cellPixels = look.cellPixels();
      int atWork = Clamp.clamp(Mth.ceil(2.0F * Math.max(hx, hz) / cellPixels - 0.01F), 2, 28);
      int cells = distance <= 0.0F ? atWork : 1;

      for (int i = 0; i < DETAIL_FROM.length && distance > 0.0F; i++) {
         if (distance < DETAIL_FROM[i]) {
            cells = Math.min(atWork, DETAIL_CELLS[i]);
            break;
         }
      }

      boolean detailed = cells >= Math.min(8, atWork);
      int side = cells + 1;
      float half = Math.min(hx, hz);
      boolean round = binding.round();
      float gap = binding.wallGap();
      Vector3fc up = pass.up;
      float level = pass.level;
      float cos = Mth.cos(sim.turned());
      float sin = Mth.sin(sim.turned());
      MassSim relief = sim.relief();
      float thin = 1.0F - thick;
      float waves = sim.isRippling() ? thin * thin : 0.0F;
      float grain = detailed ? look.grain() * 0.2F * thick * look.relief() : 0.0F;
      float tile = look.tile();
      boolean whole = thick >= 0.999F || !detailed && thick >= 0.5F;
      float threshold = -0.12F + 1.24F * thick;
      float lumpRise = 0.14F * thin * look.relief();

      for (int j = 0; j < side; j++) {
         float b = j * 2.0F / cells - 1.0F;

         for (int i = 0; i < side; i++) {
            float a = i * 2.0F / cells - 1.0F;
            boolean edge = i == 0 || j == 0 || i == cells || j == cells;
            float x;
            float z;
            float wall;
            if (round) {
               float sa = a * (float)Math.sqrt(Math.max(0.0F, 1.0F - b * b / 2.0F));
               float sb = b * (float)Math.sqrt(Math.max(0.0F, 1.0F - a * a / 2.0F));
               float out = edge && gap > 0.0F ? gap : 0.0F;
               x = sa * (hx + out);
               z = sb * (hz + out);
               wall = edge && gap > 0.0F ? -gap : (1.0F - (float)Math.sqrt(sa * sa + sb * sb)) * half;
            } else {
               x = a * hx;
               z = b * hz;
               wall = Math.min(hx - Math.abs(x), hz - Math.abs(z));
               if (edge && gap > 0.0F) {
                  x = i == 0 ? -hx - gap : (i == cells ? hx + gap : x);
                  z = j == 0 ? -hz - gap : (j == cells ? hz + gap : z);
                  wall = -gap;
               }
            }

            int k = j * side + i;
            float ux = x / (2.0F * hx);
            float uz = z / (2.0F * hz);
            float tx = x * cos + z * sin;
            float tz = z * cos - x * sin;
            float y = (level - up.x() * x - up.z() * z) / up.y();
            if (waves > 0.0F) {
               y -= sim.height(0.5F + ux, 0.5F - uz) * waves;
            }

            float lifted = 0.0F;
            if (relief != null) {
               lifted += relief.height(Clamp.clamp(ux, -0.5F, 0.5F), Clamp.clamp(uz, -0.5F, 0.5F), cos, sin) * thick;
            }

            if (grain > 0.0F) {
               float gx = tx / cellPixels;
               float gz = tz / cellPixels;
               float bumps = 0.65F * LiquidRenderer.Pass.noise(gx * 1.3F + 5.0F, gz * 1.3F + 11.0F)
                  + 0.35F * LiquidRenderer.Pass.noise(gx * 3.1F + 17.0F, gz * 3.1F + 2.0F);
               lifted += grain * (bumps - 0.5F) * 2.0F;
            }

            float lump = whole ? 0.0F : LiquidRenderer.Pass.noise(tx * 0.55F + 31.0F, tz * 0.55F + 17.0F);
            if (!whole) {
               lifted += lumpRise * Clamp.clamp((threshold - lump) * 5.0F, 0.0F, 1.0F);
            }

            float rise = !detailed ? 0.0F : (wall < 0.0F ? 0.28F + -wall * 0.6F : 0.28F * Mth.square(Math.max(0.0F, 1.0F - wall / 1.0F)));
            PX[k] = x;
            PY[k] = y + lifted + rise * thick;
            PZ[k] = z;
            float cavity = 1.0F + Clamp.clamp(lifted * 0.32F, -0.22F, 0.06F);
            float contact = detailed ? 1.0F - 0.24F * thick * Clamp.clamp(1.0F - wall / 0.6F, 0.0F, 1.0F) : 1.0F;
            SHADE[k] = cavity * contact;
            TU[k] = 0.5F + tx / tile;
            TV[k] = 0.5F + tz / tile;
            TURNED_X[k] = tx;
            TURNED_Z[k] = tz;
            LUMP[k] = lump;
         }
      }

      Vector3f relit = new Vector3f(lightDir.x() * 2.5F, lightDir.y(), lightDir.z() * 2.5F).normalize();
      float flatLit = 0.4F + 0.6F * Math.max(0.0F, up.x() * relit.x + up.y() * relit.y + up.z() * relit.z);
      float gloss = cells >= Math.min(8, atWork) ? look.gloss() * thick : 0.0F;
      float sharp = Mth.lerp(look.gloss(), 0.8F, 2.2F);
      Vector3f eye = pass.eye;
      Vector3f halfway = new Vector3f();

      for (int j = 0; j < side; j++) {
         int down = Math.max(0, j - 1);
         int upRow = Math.min(cells, j + 1);

         for (int i = 0; i < side; i++) {
            int left = Math.max(0, i - 1);
            int right = Math.min(cells, i + 1);
            int k = j * side + i;
            int l = j * side + left;
            int r = j * side + right;
            int d = down * side + i;
            int u = upRow * side + i;
            float ax = PX[r] - PX[l];
            float ay = PY[r] - PY[l];
            float az = PZ[r] - PZ[l];
            float bx = PX[u] - PX[d];
            float by = PY[u] - PY[d];
            float bz = PZ[u] - PZ[d];
            float nx = by * az - bz * ay;
            float ny = bz * ax - bx * az;
            float nz = bx * ay - by * ax;
            float length = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (!(length < 1.0E-6F) && !(ny <= 0.0F)) {
               nx /= length;
               ny /= length;
               nz /= length;
            } else {
               nx = up.x();
               ny = up.y();
               nz = up.z();
            }

            NX[k] = nx;
            NY[k] = ny;
            NZ[k] = nz;
            float lit = (0.4F + 0.6F * Math.max(0.0F, nx * relit.x + ny * relit.y + nz * relit.z)) / flatLit;
            SHADE[k] = SHADE[k] * Clamp.clamp(Mth.lerp(thick, 1.0F, lit), 0.65F, 1.2F);
            if (gloss > 0.001F) {
               halfway.set(eye.x - PX[k], eye.y - PY[k], eye.z - PZ[k]).normalize().add(lightDir).normalize();
               float flat = up.x() * halfway.x + up.y() * halfway.y + up.z() * halfway.z;
               float facing = nx * halfway.x + ny * halfway.y + nz * halfway.z;
               float over = Math.max(0.0F, (facing - flat) / Math.max(0.001F, 1.0F - flat));
               SHINE[k] = Math.min(1.0F, gloss * 0.9F * (float)Math.pow(over, sharp));
            } else {
               SHINE[k] = 0.0F;
            }
         }
      }

      TextureAtlasSprite sprite = SceneDraw.blockSprite(look.texture());
      TextureAtlasSprite white = SceneDraw.blockSprite(LiquidLook.LIQUID_SPRITE);
      float whiteU = (white.getU0() + white.getU1()) / 2.0F;
      float whiteV = (white.getV0() + white.getV1()) / 2.0F;
      VertexConsumer solid = buffers.getBuffer(StationsRenderTypes.cutoutBlockSheet());
      float red = (look.tint() >> 16 & 0xFF) / 255.0F * 0.94F;
      float green = (look.tint() >> 8 & 0xFF) / 255.0F * 0.94F;
      float blue = (look.tint() & 0xFF) / 255.0F * 0.94F;
      float liquidBase = 1.0F - 0.060000002F * thick;
      float strength = sim.mottle() * 0.24F;
      float surfaceAlpha = pass.thickness(0.85F);
      Pose pose = pass.pose;

      for (int j = 0; j < cells; j++) {
         for (int i = 0; i < cells; i++) {
            int k00 = j * side + i;
            int k01 = k00 + side;
            int k11 = k01 + 1;
            int k10 = k00 + 1;
            boolean mass = whole || (LUMP[k00] + LUMP[k01] + LUMP[k11] + LUMP[k10]) / 4.0F < threshold;
            if (mass) {
               float baseU = Mth.floor((TU[k00] + TU[k11]) / 2.0F);
               float baseV = Mth.floor((TV[k00] + TV[k11]) / 2.0F);
               float trail = 1.0F - Math.round(Math.min(1.0F, trailDepth(sim, k00, k11, hx, hz)) * 8.0F) / 8.0F * 0.35F * sim.wakeContrast();
               float cr = red * trail;
               float cg = green * trail;
               float cb = blue * trail;
               solidVertex(solid, pose, pass, sprite, k00, baseU, baseV, cr, cg, cb, light);
               solidVertex(solid, pose, pass, sprite, k01, baseU, baseV, cr, cg, cb, light);
               solidVertex(solid, pose, pass, sprite, k11, baseU, baseV, cr, cg, cb, light);
               solidVertex(solid, pose, pass, sprite, k10, baseU, baseV, cr, cg, cb, light);
               if (Math.max(Math.max(SHINE[k00], SHINE[k01]), Math.max(SHINE[k11], SHINE[k10])) > 0.004F) {
                  shine(pass, k00, whiteU, whiteV, light);
                  shine(pass, k01, whiteU, whiteV, light);
                  shine(pass, k11, whiteU, whiteV, light);
                  shine(pass, k10, whiteU, whiteV, light);
               }
            } else {
               float mx = (PX[k00] + PX[k01] + PX[k11] + PX[k10]) / 4.0F;
               float my = (PY[k00] + PY[k01] + PY[k11] + PY[k10]) / 4.0F;
               float mz = (PZ[k00] + PZ[k01] + PZ[k11] + PZ[k10]) / 4.0F;
               float sx = (TURNED_X[k00] + TURNED_X[k11]) / 2.0F;
               float sz = (TURNED_Z[k00] + TURNED_Z[k11]) / 2.0F;
               float value = 0.65F * LiquidRenderer.Pass.noise(sx * 0.6F, sz * 0.6F) + 0.35F * LiquidRenderer.Pass.noise(sx * 2.2F + 7.0F, sz * 2.2F + 3.0F);
               float stepped = Math.round(value * 7.0F) / 7.0F - 0.5F;
               float middle = 1.0F - Math.max(Math.abs(mx) / hx, Math.abs(mz) / hz);
               float body = (1.0F + stepped * strength * 2.0F + Math.max(0.0F, middle) * sim.mottle() * 0.12F) * liquidBase;
               float r = pass.red * body;
               float g = pass.green * body;
               float bl = pass.blue * body;
               float wake = 1.0F - Math.round(Math.min(1.0F, trailDepth(sim, k00, k11, hx, hz)) * 8.0F) / 8.0F * 0.35F * sim.wakeContrast();
               r *= wake;
               g *= wake;
               bl *= wake;
               pass.behind(mx, my, mz, r, g, bl, surfaceAlpha);
               float mr = pass.mixed[0];
               float mg = pass.mixed[1];
               float mb = pass.mixed[2];
               float ma = pass.mixed[3];
               liquidVertex(pass, k00, mr, mg, mb, ma);
               liquidVertex(pass, k01, mr, mg, mb, ma);
               liquidVertex(pass, k11, mr, mg, mb, ma);
               liquidVertex(pass, k10, mr, mg, mb, ma);
            }
         }
      }
   }

   private static float trailDepth(LiquidSim sim, int k00, int k11, float hx, float hz) {
      float mx = (PX[k00] + PX[k11]) / 2.0F;
      float mz = (PZ[k00] + PZ[k11]) / 2.0F;
      return sim.trail(mx / (2.0F * hx) + 0.5F, mz / (2.0F * hz) + 0.5F);
   }

   private static void solidVertex(
      VertexConsumer consumer,
      Pose pose,
      LiquidRenderer.Pass pass,
      TextureAtlasSprite sprite,
      int k,
      float baseU,
      float baseV,
      float red,
      float green,
      float blue,
      int light
   ) {
      float inset = 0.02F;
      float u = sprite.getU0() + (sprite.getU1() - sprite.getU0()) * Clamp.clamp(TU[k] - baseU, inset, 1.0F - inset);
      float v = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * Clamp.clamp(TV[k] - baseV, inset, 1.0F - inset);
      float shade = SHADE[k];
      pose.pose().transformPosition(PX[k] + pass.cx, PY[k] + pass.cy, PZ[k] + pass.cz, POINT);
      pose.normal().transform(NX[k], NY[k], NZ[k], NORMAL);
      consumer.addVertex(
         POINT.x,
         POINT.y,
         POINT.z,
         ARGB.colorFromFloat(1.0F, Math.min(1.0F, red * shade), Math.min(1.0F, green * shade), Math.min(1.0F, blue * shade)),
         u,
         v,
         OverlayTexture.NO_OVERLAY,
         light,
         NORMAL.x,
         NORMAL.y,
         NORMAL.z
      );
   }

   private static void shine(LiquidRenderer.Pass pass, int k, float u, float v, int light) {
      pass.pose.pose().transformPosition(PX[k] + NX[k] * 0.004F + pass.cx, PY[k] + NY[k] * 0.004F + pass.cy, PZ[k] + NZ[k] * 0.004F + pass.cz, POINT);
      pass.pose.normal().transform(NX[k], NY[k], NZ[k], NORMAL);
      pass.consumer
         .addVertex(
            POINT.x, POINT.y, POINT.z, ARGB.colorFromFloat(SHINE[k], 1.0F, 0.98F, 0.93F), u, v, OverlayTexture.NO_OVERLAY, light, NORMAL.x, NORMAL.y, NORMAL.z
         );
   }

   private static void liquidVertex(LiquidRenderer.Pass pass, int k, float r, float g, float b, float a) {
      float shade = SHADE[k];
      pass.emit(PX[k], PY[k], PZ[k], NX[k], NY[k], NZ[k], r * shade, g * shade, b * shade, a);
   }
}
