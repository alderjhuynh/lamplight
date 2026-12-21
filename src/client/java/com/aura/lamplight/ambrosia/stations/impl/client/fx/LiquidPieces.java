package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.api.client.Floater;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Easing;
import com.aura.lamplight.ambrosia.stations.impl.client.render.StationsRenderTypes;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class LiquidPieces {
   private static final int MAX = 48;
   private static final float APPEAR_HALF_LIFE = 0.16F;
   private static final float GONE = 0.02F;
   private static final float REACH = 0.9F;
   private static final float LIFT = 0.16F;
   private static final float GOLDEN_ANGLE = 2.3999631F;
   private static final float OUTWARD_STEP = 0.7548777F;
   private static final float RISE_DEPTH = 2.2F;
   private static final float RISE_TIME = 0.55F;
   private static final float RISE_RING = 0.14F;
   private static final float PUSH_HALF_LIFE = 0.6F;
   private static final float HELD_PUSH_HALF_LIFE = 1.5F;
   private static final float LEANING_SLOWER = 2.0F;
   private static final float CLEARANCE = 0.36F;
   private static final int SEPARATE_PASSES = 3;
   private static final float HELD_YIELD = 0.15F;
   private static final float WAKE = 0.7F;
   private static final float WAKE_STEP = 0.4F;
   private static final float WAKE_FROM = 0.4F;
   private static final float WAKE_RANGE = 1.6F;
   private static final float OVERSHOOT = 2.6F;
   private static final float THICKNESS = 1.3F;
   private static final float TUMBLE_FROM = 0.35F;
   private static final float TUMBLE_RATE = 0.3F;
   private static final float TUMBLE_TIME = 0.6F;
   private static final float TUMBLE_HOP = 0.45F;
   private static final float HELD_TUMBLES = 0.3F;
   private static final float HELD_SPAN = 0.3F;
   private static final float HELD_SUNK = 0.05F;
   private static final float HELD_HALF = 0.5F;
   private static final float HELD_FLAT_FROM = 6.0F;
   private static final float HELD_DRAWN_UNTIL = 20.0F;
   private static final float FLAT_FROM = 16.0F;
   private static final float UNDERSIDE = 0.8F;
   private static final float SIDE_X = 0.62F;
   private static final float SIDE_Z = 0.78F;
   private static final Map<Identifier, int[][]> SHAPES = new HashMap<>();
   private final List<LiquidPieces.Piece> pieces = new ArrayList<>();
   private final RandomSource random = RandomSource.create();
   private List<Floater> sources = List.of();
   private int wanted;
   private float current;
   private float[] obstacles = new float[0];
   private float wake = 0.7F;
   private float time;
   private int made;
   private float held;
   private float clearance = 0.36F;
   private float lastStep = 0.016666668F;

   public void set(List<Floater> floaters, int count) {
      this.wanted = floaters.isEmpty() ? 0 : Math.min(count, 48);
      if (!floaters.equals(this.sources)) {
         this.sources = List.copyOf(floaters);
         this.pieces.forEach(piece -> piece.leaving = true);
      }
   }

   public void setObstacles(float... xzRadius) {
      this.obstacles = xzRadius;
   }

   public void setCurrent(float radiansPerSecond) {
      this.current = radiansPerSecond;
   }

   public void setWake(float strength) {
      this.wake = strength;
   }

   public void setClearance(float share) {
      this.clearance = Math.max(0.1F, Math.min(1.0F, share));
   }

   public void setHeld(float amount) {
      this.held = Math.max(0.0F, Math.min(1.0F, amount));
   }

   public void update(float dt) {
      this.time += dt;
      this.lastStep = dt;
      int staying = 0;

      for (LiquidPieces.Piece piece : this.pieces) {
         if (!piece.leaving) {
            staying++;
            piece.leaving = staying > this.wanted;
         }
      }

      if (staying < this.wanted && !this.sources.isEmpty() && (this.pieces.isEmpty() || this.pieces.get(this.pieces.size() - 1).grown > 0.3F)) {
         this.pieces.add(new LiquidPieces.Piece(this.sources.get(this.made % this.sources.size()), this.made, this.random));
         this.made++;
      }

      Iterator<LiquidPieces.Piece> iterator = this.pieces.iterator();

      while (iterator.hasNext()) {
         LiquidPieces.Piece piece = iterator.next();
         piece.grown = Easing.approach(piece.grown, piece.leaving ? 0.0F : 1.0F, 0.16F, dt);
         piece.rise = Math.min(1.0F, piece.rise + dt / 0.55F);
         piece.wakeClock += dt;
         if (piece.tumble > 0.0F) {
            piece.tumble += dt / 0.6F;
            if (piece.tumble >= 1.0F) {
               piece.tumble = 0.0F;
               piece.over = !piece.over;
            }
         } else if (piece.floater.solid() && this.held < 0.3F && Math.abs(this.current) > 0.35F && this.random.nextFloat() < dt * 0.3F * Math.abs(this.current)
            )
          {
            piece.tumble = 0.001F;
         }

         float halfLife = Mth.lerp(this.held, 0.6F, 1.5F) * (piece.touching ? 2.0F : 1.0F);
         float settle = (float)Math.pow(0.5, dt / halfLife);
         piece.pushX *= settle;
         piece.pushZ *= settle;
         piece.touching = false;
         if (piece.leaving && piece.grown < 0.02F) {
            iterator.remove();
         } else {
            piece.angle = piece.angle
               + dt * (this.current * Mth.lerp(this.held, 0.45F + 0.75F * piece.reach, 1.0F) + 0.02F * piece.wander * (1.0F - this.held));
         }
      }
   }

   public void render(Box inner, LiquidSim sim, PoseStack poseStack, SceneBuffers buffers, int light) {
      this.render(inner, sim, poseStack, buffers, light, 0.0F);
   }

   public void render(Box inner, LiquidSim sim, PoseStack poseStack, SceneBuffers buffers, int light, float distance) {
      boolean inMass = this.held > 0.5F;
      if (!this.pieces.isEmpty() && (!inMass || !(distance >= 20.0F))) {
         VertexConsumer consumer = buffers.getBuffer(StationsRenderTypes.cutoutBlockSheet());
         float halfX = (inner.to().x() - inner.from().x()) / 2.0F;
         float halfZ = (inner.to().z() - inner.from().z()) / 2.0F;
         float centerX = inner.from().x() + halfX;
         float centerZ = inner.from().z() + halfZ;
         float surface = inner.from().y() + (inner.to().y() - inner.from().y()) * sim.fraction();

         for (LiquidPieces.Piece piece : this.pieces) {
            float cos = Mth.cos(piece.angle);
            float sin = Mth.sin(piece.angle);
            float stretch = piece.reach * 0.9F / Math.max(Math.abs(cos), Math.abs(sin));
            piece.u = cos * stretch;
            piece.v = sin * stretch;
            float size = piece.floater.size() * piece.grown;
            piece.radius = size * this.clearance;
            piece.wayX = centerX + piece.u * (halfX - size * 0.3F);
            piece.wayZ = centerZ + piece.v * (halfZ - size * 0.3F);
            piece.x = piece.wayX + piece.pushX;
            piece.z = piece.wayZ + piece.pushZ;
         }

         float frameGive = 1.0F - (float)Math.exp(-this.lastStep / 0.15F);
         float give = Mth.lerp(this.held, 1.0F, 1.0F - (float)Math.pow(1.0F - frameGive, 0.33333334F));

         for (int pass = 0; pass < 3; pass++) {
            this.separate(centerX, centerZ, halfX, halfZ, give);
         }

         Quaternionf turn = new Quaternionf();
         boolean flat = distance >= (inMass ? 6.0F : 16.0F);

         for (LiquidPieces.Piece piece : this.pieces) {
            piece.pushX = piece.x - piece.wayX;
            piece.pushZ = piece.z - piece.wayZ;
            this.leaveWake(piece, sim, centerX, centerZ, halfX, halfZ);
            float rock = Mth.sin(this.time * 0.9F + piece.wander * 3.0F) * 0.06F * (1.0F - this.held);
            float size = piece.floater.size() * piece.grown;
            float risen = overshot(piece.rise);
            float waveU = 0.5F + piece.u / 2.0F;
            float waveV = 0.5F - piece.v / 2.0F;
            if (!piece.rang && risen >= 0.9F) {
               piece.rang = true;
               sim.impulse(waveU, waveV, 0.14F);
            }

            float below = 2.2F * (1.0F - risen);
            float eased = piece.tumble * piece.tumble * (3.0F - 2.0F * piece.tumble);
            float hop = Mth.sin(piece.tumble * (float) Math.PI) * 0.45F;
            float y = surface + 0.16F + piece.floater.size() * 0.1F + hop - below - sim.height(waveU, waveV);
            poseStack.pushPose();
            if (this.held > 0.0F) {
               float x = (piece.x - centerX) / (2.0F * halfX);
               float z = (piece.z - centerZ) / (2.0F * halfZ);
               float stepX = size * 0.3F / (2.0F * halfX);
               float stepZ = size * 0.3F / (2.0F * halfZ);
               float east = sim.relief(x + stepX, z);
               float west = sim.relief(x - stepX, z);
               float south = sim.relief(x, z + stepZ);
               float north = sim.relief(x, z - stepZ);
               float top = Math.max(sim.relief(x, z), Math.max(Math.max(east, west), Math.max(south, north)));
               float thick = size / 16.0F * 1.3F;
               float thin = 1.0F - this.held;
               float sunk = surface + top - thick * 0.05F - below - sim.height(waveU, waveV) * thin * thin;
               y = Mth.lerp(this.held, y, sunk);
               poseStack.translate(piece.x, y, piece.z);
               float slopeX = (east - west) / (2.0F * size * 0.3F);
               float slopeZ = (south - north) / (2.0F * size * 0.3F);
               poseStack.mulPose(turn.rotationZ((float)Math.atan(slopeX) * this.held).rotateX(-((float)Math.atan(slopeZ)) * this.held));
            } else {
               poseStack.translate(piece.x, y, piece.z);
            }

            turn.rotationY(piece.yaw).rotateX(rock + (piece.over ? (float) Math.PI : 0.0F) + eased * (float) Math.PI);
            poseStack.mulPose(turn);
            piece.draw(consumer, poseStack.last(), SceneDraw.blockSprite(piece.floater.sprite()), size, light, flat);
            poseStack.popPose();
         }
      }
   }

   private void leaveWake(LiquidPieces.Piece piece, LiquidSim sim, float centerX, float centerZ, float halfX, float halfZ) {
      float wentX = piece.x - piece.wakeX;
      float wentZ = piece.z - piece.wakeZ;
      float travelled = Mth.sqrt(wentX * wentX + wentZ * wentZ);
      if (!(travelled < 0.4F)) {
         float speed = travelled / Math.max(piece.wakeClock, 0.001F);
         piece.wakeX = piece.x;
         piece.wakeZ = piece.z;
         piece.wakeClock = 0.0F;
         float strength = this.wake * Math.min(1.0F, (speed - 0.4F) / 1.6F);
         if (strength > 0.0F && piece.rise >= 1.0F && !piece.leaving) {
            sim.leaveWake(0.5F + (piece.x - centerX) / (2.0F * halfX), 0.5F + (piece.z - centerZ) / (2.0F * halfZ), piece.radius / (2.0F * halfX), strength);
         }
      }
   }

   private void separate(float centerX, float centerZ, float halfX, float halfZ, float give) {
      for (int i = 0; i < this.pieces.size(); i++) {
         LiquidPieces.Piece one = this.pieces.get(i);

         for (int j = i + 1; j < this.pieces.size(); j++) {
            LiquidPieces.Piece other = this.pieces.get(j);
            float dx = other.x - one.x;
            float dz = other.z - one.z;
            float clear = one.radius + other.radius;
            float squared = dx * dx + dz * dz;
            if (squared < clear * clear) {
               float apart = Mth.sqrt(squared);
               float nx = apart > 0.001F ? dx / apart : Mth.cos(i + j);
               float nz = apart > 0.001F ? dz / apart : Mth.sin(i + j);
               float move = (clear - apart) / 2.0F;
               one.x -= nx * move;
               one.z -= nz * move;
               other.x += nx * move;
               other.z += nz * move;
               one.touching = true;
               other.touching = true;
            }
         }

         for (int o = 0; o + 2 < this.obstacles.length; o += 3) {
            float dx = one.x - this.obstacles[o];
            float dz = one.z - this.obstacles[o + 1];
            float clear = this.obstacles[o + 2] + one.radius;
            float squared = dx * dx + dz * dz;
            if (squared < clear * clear) {
               float apart = Mth.sqrt(squared);
               float out = clear / Math.max(apart, 0.01F);
               one.x = one.x + (this.obstacles[o] + dx * out - one.x) * give;
               one.z = one.z + (this.obstacles[o + 1] + dz * out - one.z) * give;
               one.touching = true;
            }
         }
      }

      for (LiquidPieces.Piece piece : this.pieces) {
         float half = piece.floater.size() * piece.grown * 0.5F;
         float roomX = Math.max(0.0F, halfX - half);
         float roomZ = Math.max(0.0F, halfZ - half);
         piece.x = Clamp.clamp(piece.x, centerX - roomX, centerX + roomX);
         piece.z = Clamp.clamp(piece.z, centerZ - roomZ, centerZ + roomZ);
      }
   }

   private static int[][] shape(Identifier id, TextureAtlasSprite sprite) {
      return SHAPES.computeIfAbsent(id, key -> {
         int[][] steps = new int[sprite.contents().width()][sprite.contents().height()];

         for (int x = 0; x < steps.length; x++) {
            for (int y = 0; y < steps[x].length; y++) {
               steps[x][y] = sprite.contents().isTransparent(0, x, y) ? 0 : 1;
            }
         }

         return steps;
      });
   }

   private static int at(int[][] steps, int x, int y) {
      return x >= 0 && y >= 0 && x < steps.length && y < steps[x].length ? steps[x][y] : 0;
   }

   private static float overshot(float t) {
      float back = t - 1.0F;
      return 1.0F + 3.6F * back * back * back + 2.6F * back * back;
   }

   private static final class Piece {
      private final Floater floater;
      private final float reach;
      private final float wander;
      private final float shade;
      private final boolean mirrored;
      private float angle;
      private float yaw;
      private float grown;
      private float rise;
      private float tumble;
      private boolean over;
      private float u;
      private float v;
      private float wayX;
      private float wayZ;
      private float x;
      private float z;
      private float radius;
      private boolean touching;
      private float pushX;
      private float pushZ;
      private float wakeX;
      private float wakeZ;
      private float wakeClock;
      private boolean rang;
      private boolean leaving;

      Piece(Floater floater, int index, RandomSource random) {
         this.floater = floater;
         this.reach = (float)Math.sqrt(0.06F + 0.94F * (index * 0.7548777F % 1.0F));
         this.wander = random.nextFloat() * 2.0F - 1.0F;
         this.angle = index * 2.3999631F;
         this.yaw = floater.solid() ? random.nextFloat() * (float) (Math.PI * 2) : (random.nextFloat() - 0.5F) * 0.9F;
         this.shade = Mth.lerp(random.nextFloat(), 0.9F, 1.0F);
         this.mirrored = random.nextBoolean();
      }

      void draw(VertexConsumer consumer, Pose pose, TextureAtlasSprite sprite, float size, int light, boolean flat) {
         float red = (this.floater.color() >> 16 & 0xFF) / 255.0F * this.shade;
         float green = (this.floater.color() >> 8 & 0xFF) / 255.0F * this.shade;
         float blue = (this.floater.color() & 0xFF) / 255.0F * this.shade;
         if (this.floater.solid() && flat) {
            this.slice(consumer, pose, sprite, size, red, green, blue, light);
         } else if (this.floater.solid()) {
            this.voxels(consumer, pose, sprite, size, red, green, blue, light);
         } else {
            this.quad(consumer, pose, sprite, size, 0.0F, 0.0F, 0.0F, red, green, blue, light);
         }
      }

      private void voxels(VertexConsumer consumer, Pose pose, TextureAtlasSprite sprite, float size, float red, float green, float blue, int light) {
         int[][] steps = LiquidPieces.shape(this.floater.sprite(), sprite);
         int width = steps.length;
         float cell = size / width;
         float rise = cell * 1.3F;
         float half = rise / 2.0F;
         this.slice(consumer, pose, sprite, size, red, green, blue, light);
         Vector3f east = pose.normal().transform(new Vector3f(1.0F, 0.0F, 0.0F));
         Vector3f west = new Vector3f(east).negate();
         Vector3f south = pose.normal().transform(new Vector3f(0.0F, 0.0F, 1.0F));
         Vector3f north = new Vector3f(south).negate();
         float sideXr = red * 0.62F;
         float sideXg = green * 0.62F;
         float sideXb = blue * 0.62F;
         float sideZr = red * 0.78F;
         float sideZg = green * 0.78F;
         float sideZb = blue * 0.78F;

         for (int px = 0; px < width; px++) {
            for (int py = 0; py < steps[px].length; py++) {
               int step = steps[px][py];
               if (step != 0) {
                  int texel = this.mirrored ? width - 1 - px : px;
                  float u = sprite.getU0() + (sprite.getU1() - sprite.getU0()) * (texel + 0.5F) / width;
                  float v = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * (py + 0.5F) / steps[px].length;
                  float x0 = (px - width / 2.0F) * cell;
                  float x1 = x0 + cell;
                  float z0 = (py - steps[px].length / 2.0F) * cell;
                  float z1 = z0 + cell;
                  float top = half;
                  float low = -half;
                  if (LiquidPieces.at(steps, px + 1, py) == 0) {
                     corner(consumer, pose, x1, low, z1, u, v, sideXr, sideXg, sideXb, light, east);
                     corner(consumer, pose, x1, low, z0, u, v, sideXr, sideXg, sideXb, light, east);
                     corner(consumer, pose, x1, top, z0, u, v, sideXr, sideXg, sideXb, light, east);
                     corner(consumer, pose, x1, top, z1, u, v, sideXr, sideXg, sideXb, light, east);
                  }

                  if (LiquidPieces.at(steps, px - 1, py) == 0) {
                     corner(consumer, pose, x0, low, z0, u, v, sideXr, sideXg, sideXb, light, west);
                     corner(consumer, pose, x0, low, z1, u, v, sideXr, sideXg, sideXb, light, west);
                     corner(consumer, pose, x0, top, z1, u, v, sideXr, sideXg, sideXb, light, west);
                     corner(consumer, pose, x0, top, z0, u, v, sideXr, sideXg, sideXb, light, west);
                  }

                  if (LiquidPieces.at(steps, px, py + 1) == 0) {
                     corner(consumer, pose, x0, low, z1, u, v, sideZr, sideZg, sideZb, light, south);
                     corner(consumer, pose, x1, low, z1, u, v, sideZr, sideZg, sideZb, light, south);
                     corner(consumer, pose, x1, top, z1, u, v, sideZr, sideZg, sideZb, light, south);
                     corner(consumer, pose, x0, top, z1, u, v, sideZr, sideZg, sideZb, light, south);
                  }

                  if (LiquidPieces.at(steps, px, py - 1) == 0) {
                     corner(consumer, pose, x1, low, z0, u, v, sideZr, sideZg, sideZb, light, north);
                     corner(consumer, pose, x0, low, z0, u, v, sideZr, sideZg, sideZb, light, north);
                     corner(consumer, pose, x0, top, z0, u, v, sideZr, sideZg, sideZb, light, north);
                     corner(consumer, pose, x1, top, z0, u, v, sideZr, sideZg, sideZb, light, north);
                  }
               }
            }
         }
      }

      private void slice(VertexConsumer consumer, Pose pose, TextureAtlasSprite sprite, float size, float red, float green, float blue, int light) {
         int[][] steps = LiquidPieces.shape(this.floater.sprite(), sprite);
         float cell = size / steps.length;
         float half = cell * 1.3F / 2.0F;
         float hx = size / 2.0F;
         float hz = steps[0].length * cell / 2.0F;
         float u0 = this.mirrored ? sprite.getU1() : sprite.getU0();
         float u1 = this.mirrored ? sprite.getU0() : sprite.getU1();
         float v0 = sprite.getV0();
         float v1 = sprite.getV1();
         Vector3f up = pose.normal().transform(new Vector3f(0.0F, 1.0F, 0.0F));
         corner(consumer, pose, -hx, half, -hz, u0, v0, red, green, blue, light, up);
         corner(consumer, pose, -hx, half, hz, u0, v1, red, green, blue, light, up);
         corner(consumer, pose, hx, half, hz, u1, v1, red, green, blue, light, up);
         corner(consumer, pose, hx, half, -hz, u1, v0, red, green, blue, light, up);
         Vector3f down = pose.normal().transform(new Vector3f(0.0F, -1.0F, 0.0F));
         float r = red * 0.8F;
         float g = green * 0.8F;
         float b = blue * 0.8F;
         corner(consumer, pose, hx, -half, -hz, u1, v0, r, g, b, light, down);
         corner(consumer, pose, hx, -half, hz, u1, v1, r, g, b, light, down);
         corner(consumer, pose, -hx, -half, hz, u0, v1, r, g, b, light, down);
         corner(consumer, pose, -hx, -half, -hz, u0, v0, r, g, b, light, down);
      }

      private void quad(
         VertexConsumer consumer, Pose pose, TextureAtlasSprite sprite, float size, float x, float y, float z, float red, float green, float blue, int light
      ) {
         float h = size / 2.0F;
         float u0 = this.mirrored ? sprite.getU1() : sprite.getU0();
         float u1 = this.mirrored ? sprite.getU0() : sprite.getU1();
         Vector3f normal = pose.normal().transform(new Vector3f(0.0F, 1.0F, 0.0F));
         corner(consumer, pose, x - h, y, z - h, u0, sprite.getV0(), red, green, blue, light, normal);
         corner(consumer, pose, x - h, y, z + h, u0, sprite.getV1(), red, green, blue, light, normal);
         corner(consumer, pose, x + h, y, z + h, u1, sprite.getV1(), red, green, blue, light, normal);
         corner(consumer, pose, x + h, y, z - h, u1, sprite.getV0(), red, green, blue, light, normal);
      }

      private static void corner(
         VertexConsumer consumer, Pose pose, float x, float y, float z, float u, float v, float red, float green, float blue, int light, Vector3f normal
      ) {
         Vector3f point = pose.pose().transformPosition(new Vector3f(x, y, z));
         int color = ARGB.colorFromFloat(1.0F, red, green, blue);
         consumer.addVertex(point.x, point.y, point.z, color, u, v, OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
      }
   }
}
