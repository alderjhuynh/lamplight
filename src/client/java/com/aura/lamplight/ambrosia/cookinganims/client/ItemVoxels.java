package com.aura.lamplight.ambrosia.cookinganims.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.aura.lamplight.ambrosia.stations.api.client.MeshShape;
import com.aura.lamplight.ambrosia.stations.api.client.MeshShape.Builder;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.client.mixin.ambrosia.cookinganims.SpriteContentsAccessor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

final class ItemVoxels {
   private static final Map<ItemVoxels.Look, Optional<ItemVoxels.Icon>> ICONS = new HashMap<>();
   private static BlockStateModel readWith;
   private static final int DRIZZLE_EVERY = 5;
   private static final float DRIZZLE_SWING = 1.5F;
   private static final int DRIZZLE_TURN = 4;

   private ItemVoxels() {
   }

   static TrackingItemStackRenderState look(ItemStack stack) {
      Minecraft minecraft = Minecraft.getInstance();
      TrackingItemStackRenderState look = new TrackingItemStackRenderState();
      minecraft.getItemModelResolver().updateForTopItem(look, stack, ItemDisplayContext.GUI, minecraft.level, minecraft.player, 0);
      return look;
   }

   static TextureAtlasSprite particle(ItemStack stack) {
      Baked material = look(stack).pickParticleMaterial(RandomSource.create(0L));
      return material != null ? material.sprite() : Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS).missingSprite();
   }

   static Optional<ItemVoxels.Icon> icon(ItemStack stack) {
      BlockStateModel missing = SceneDraw.missingModel();
      if (missing != readWith) {
         readWith = missing;
         ICONS.clear();
      }

      return ICONS.computeIfAbsent(ItemVoxels.Look.of(stack), look -> read(stack));
   }

   private static Optional<ItemVoxels.Icon> read(ItemStack stack) {
      TextureAtlasSprite sprite = particle(stack);
      if (look(stack).usesBlockLight()) {
         sprite = stack.getItem() instanceof BlockItem ? null : flatTexture(stack.getItem());
         if (sprite == null) {
            return Optional.empty();
         }
      }

      SpriteContents contents = sprite.contents();
      NativeImage image = ((SpriteContentsAccessor)contents).cookinganims$originalImage();
      int width = contents.width();
      int height = contents.height();
      boolean[] solid = new boolean[width * height];
      int[] colors = new int[width * height];

      for (int row = 0; row < height; row++) {
         for (int column = 0; column < width; column++) {
            int abgr = ARGB.toABGR(image.getPixel(column, row));
            solid[row * width + column] = abgr >>> 24 >= 128;
            colors[row * width + column] = abgr & -16711936 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF;
         }
      }

      return Optional.of(new ItemVoxels.Icon(contents.name(), width, height, solid, colors));
   }

   private static TextureAtlasSprite flatTexture(Item item) {
      Identifier id = BuiltInRegistries.ITEM.getKey(item);
      TextureAtlasSprite sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS).getSprite(id.withPrefix("item/"));
      return sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation()) ? null : sprite;
   }

   static MeshShape build(ItemVoxels.Icon icon, float size, List<ItemVoxels.Cut> cuts, float gap) {
      int width = icon.width();
      int height = icon.height();
      float pixel = size / Math.max(width, height);
      int[] piece = new int[width * height];
      float[] shiftX = new float[width * height];
      float[] shiftZ = new float[width * height];

      for (int row = 0; row < height; row++) {
         for (int column = 0; column < width; column++) {
            int index = row * width + column;
            float middleX = (width / 2.0F - column - 0.5F) * pixel;
            float middleZ = (height / 2.0F - row - 0.5F) * pixel;

            for (int i = 0; i < cuts.size(); i++) {
               ItemVoxels.Cut cut = cuts.get(i);
               boolean beyond = cut.distance(middleX, middleZ) > 0.0F;
               float half = (beyond ? gap : -gap) / 2.0F;
               piece[index] |= beyond ? 1 << i : 0;
               shiftX[index] += cut.normalX() * half;
               shiftZ[index] += cut.normalZ() * half;
            }
         }
      }

      Builder shape = MeshShape.builder();

      for (int row = 0; row < height; row++) {
         int start = -1;

         for (int column = 0; column <= width; column++) {
            boolean solid = icon.solid(column, row);
            int index = row * width + column;
            if (start >= 0 && (!solid || piece[index] != piece[row * width + start])) {
               int first = row * width + start;
               top(shape, icon, pixel, start, column, row, shiftX[first], shiftZ[first]);
               start = -1;
            }

            if (solid) {
               if (start < 0) {
                  start = column;
               }

               int own = piece[index];
               float left = (width / 2.0F - column) * pixel + shiftX[index];
               float right = left - pixel;
               float far = (height / 2.0F - row) * pixel + shiftZ[index];
               float near = far - pixel;
               float u = (column + 0.5F) / width;
               float v = (row + 0.5F) / height;
               if (!joined(icon, piece, column - 1, row, own)) {
                  side(
                     shape,
                     new Vector3f(left, 0.0F, near),
                     new Vector3f(left, pixel, near),
                     new Vector3f(left, pixel, far),
                     new Vector3f(left, 0.0F, far),
                     1.0F,
                     0.0F,
                     0.0F,
                     u,
                     v
                  );
               }

               if (!joined(icon, piece, column + 1, row, own)) {
                  side(
                     shape,
                     new Vector3f(right, 0.0F, near),
                     new Vector3f(right, pixel, near),
                     new Vector3f(right, pixel, far),
                     new Vector3f(right, 0.0F, far),
                     -1.0F,
                     0.0F,
                     0.0F,
                     u,
                     v
                  );
               }

               if (!joined(icon, piece, column, row - 1, own)) {
                  side(
                     shape,
                     new Vector3f(left, 0.0F, far),
                     new Vector3f(left, pixel, far),
                     new Vector3f(right, pixel, far),
                     new Vector3f(right, 0.0F, far),
                     0.0F,
                     0.0F,
                     1.0F,
                     u,
                     v
                  );
               }

               if (!joined(icon, piece, column, row + 1, own)) {
                  side(
                     shape,
                     new Vector3f(left, 0.0F, near),
                     new Vector3f(left, pixel, near),
                     new Vector3f(right, pixel, near),
                     new Vector3f(right, 0.0F, near),
                     0.0F,
                     0.0F,
                     -1.0F,
                     u,
                     v
                  );
               }
            }
         }
      }

      return shape.build();
   }

   static MeshShape film(ItemVoxels.Icon shape, float size, float thick, ItemVoxels.Icon colour, int column, int row, int lightColumn, int lightRow) {
      float pixel = shape.pixel(size);
      float u = (column + 0.5F) / colour.width();
      float v = (row + 0.5F) / colour.height();
      float lightU = (lightColumn + 0.5F) / colour.width();
      float lightV = (lightRow + 0.5F) / colour.height();
      Builder mesh = MeshShape.builder();

      for (int r = 0; r < shape.height(); r++) {
         for (int c = 0; c < shape.width(); c++) {
            int line = drizzle(c, r);
            if (shape.solid(c, r) && line >= 0) {
               boolean lit = line == 0;
               float cu = lit ? lightU : u;
               float cv = lit ? lightV : v;
               float left = (shape.width() / 2.0F - c) * pixel;
               float right = left - pixel;
               float far = (shape.height() / 2.0F - r) * pixel;
               float near = far - pixel;
               mesh.corner(right, thick, near, cu, cv, 0.0F, 1.0F, 0.0F)
                  .corner(right, thick, far, cu, cv, 0.0F, 1.0F, 0.0F)
                  .corner(left, thick, far, cu, cv, 0.0F, 1.0F, 0.0F)
                  .corner(left, thick, near, cu, cv, 0.0F, 1.0F, 0.0F);
               if (!shape.solid(c, r + 1) || drizzle(c, r + 1) < 0) {
                  side(
                     mesh,
                     new Vector3f(left, 0.0F, near),
                     new Vector3f(left, thick, near),
                     new Vector3f(right, thick, near),
                     new Vector3f(right, 0.0F, near),
                     0.0F,
                     0.0F,
                     -1.0F,
                     u,
                     v
                  );
               }
            }
         }
      }

      return mesh.build();
   }

   static MeshShape specks(ItemVoxels.Icon shape, float size, float thick, ItemVoxels.Icon colour, int column, int row, long seed, float share, int margin) {
      float pixel = shape.pixel(size);
      float u = (column + 0.5F) / colour.width();
      float v = (row + 0.5F) / colour.height();
      int[] bounds = shape.bounds();
      Random pick = new Random(seed);
      Builder mesh = MeshShape.builder();

      for (int r = 0; r < shape.height(); r++) {
         for (int c = 0; c < shape.width(); c++) {
            boolean inside = c >= bounds[0] + margin && c <= bounds[1] - margin && r >= bounds[2] + margin && r <= bounds[3] - margin;
            if (!(pick.nextFloat() >= share) && inside && shape.solid(c, r)) {
               float left = (shape.width() / 2.0F - c) * pixel;
               float right = left - pixel;
               float far = (shape.height() / 2.0F - r) * pixel;
               float near = far - pixel;
               mesh.corner(right, thick, near, u, v, 0.0F, 1.0F, 0.0F)
                  .corner(right, thick, far, u, v, 0.0F, 1.0F, 0.0F)
                  .corner(left, thick, far, u, v, 0.0F, 1.0F, 0.0F)
                  .corner(left, thick, near, u, v, 0.0F, 1.0F, 0.0F);
               side(
                  mesh,
                  new Vector3f(left, 0.0F, near),
                  new Vector3f(left, thick, near),
                  new Vector3f(right, thick, near),
                  new Vector3f(right, 0.0F, near),
                  0.0F,
                  0.0F,
                  -1.0F,
                  u,
                  v
               );
            }
         }
      }

      return mesh.build();
   }

   private static int drizzle(int c, int r) {
      float phase = c % 8 / 4.0F;
      float swing = (phase < 1.0F ? phase : 2.0F - phase) * 2.0F - 1.0F;
      int at = Math.floorMod(Math.round(r + swing * 1.5F + c / 8 * 2), 5);
      return at < 2 ? at : -1;
   }

   static int[] lightest(ItemVoxels.Icon full, Optional<ItemVoxels.Icon> empty) {
      int[] best = contents(full, empty);
      float brightest = -1.0F;

      for (int row = 0; row < full.height(); row++) {
         for (int column = 0; column < full.width(); column++) {
            if (full.solid(column, row)) {
               int color = full.color(column, row);
               boolean same = empty.isPresent()
                  && empty.get().width() == full.width()
                  && empty.get().height() == full.height()
                  && empty.get().solid(column, row)
                  && empty.get().color(column, row) == color;
               float light = 0.3F * (color >> 16 & 0xFF) + 0.59F * (color >> 8 & 0xFF) + 0.11F * (color & 0xFF);
               if (!same && light > brightest) {
                  brightest = light;
                  best = new int[]{column, row};
               }
            }
         }
      }

      return best;
   }

   static int[] contents(ItemVoxels.Icon full, Optional<ItemVoxels.Icon> empty) {
      Map<Integer, Integer> counts = new HashMap<>();
      Map<Integer, int[]> where = new HashMap<>();

      for (int row = 0; row < full.height(); row++) {
         for (int column = 0; column < full.width(); column++) {
            if (full.solid(column, row)) {
               int color = full.color(column, row);
               boolean same = empty.isPresent()
                  && empty.get().width() == full.width()
                  && empty.get().height() == full.height()
                  && empty.get().solid(column, row)
                  && empty.get().color(column, row) == color;
               if (!same) {
                  counts.merge(color, 1, Integer::sum);
                  where.putIfAbsent(color, new int[]{column, row});
               }
            }
         }
      }

      return counts.entrySet()
         .stream()
         .max(Entry.comparingByValue())
         .map(entry -> where.get(entry.getKey()))
         .orElse(new int[]{full.width() / 2, full.height() / 2});
   }

   private static boolean joined(ItemVoxels.Icon icon, int[] piece, int column, int row, int with) {
      return icon.solid(column, row) && piece[row * icon.width() + column] == with;
   }

   private static void top(Builder shape, ItemVoxels.Icon icon, float pixel, int from, int to, int row, float shiftX, float shiftZ) {
      float west = (icon.width() / 2.0F - to) * pixel + shiftX;
      float east = (icon.width() / 2.0F - from) * pixel + shiftX;
      float far = (icon.height() / 2.0F - row) * pixel + shiftZ;
      float near = far - pixel;
      float u0 = (float)from / icon.width();
      float u1 = (float)to / icon.width();
      float vFar = (float)row / icon.height();
      float vNear = (float)(row + 1) / icon.height();
      shape.corner(west, pixel, near, u1, vNear, 0.0F, 1.0F, 0.0F)
         .corner(west, pixel, far, u1, vFar, 0.0F, 1.0F, 0.0F)
         .corner(east, pixel, far, u0, vFar, 0.0F, 1.0F, 0.0F)
         .corner(east, pixel, near, u0, vNear, 0.0F, 1.0F, 0.0F);
   }

   private static void side(Builder shape, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float nx, float ny, float nz, float u, float v) {
      Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(b));
      Vector3f[] corners = normal.dot(nx, ny, nz) >= 0.0F ? new Vector3f[]{a, b, c, d} : new Vector3f[]{d, c, b, a};

      for (Vector3f corner : corners) {
         shape.corner(corner.x, corner.y, corner.z, u, v, nx, ny, nz);
      }
   }

   record Axis(float x, float z, float dirX, float dirZ, float from, float to, float elongation) {
      static ItemVoxels.Axis square(float half) {
         return new ItemVoxels.Axis(0.0F, 0.0F, 0.0F, 1.0F, -half, half, 1.0F);
      }

      float[] at(float spot) {
         float along = this.to - (this.to - this.from) * spot;
         return new float[]{this.x + this.dirX * along, this.z + this.dirZ * along};
      }

      float across() {
         return normalized((float)Math.atan2(this.dirX, -this.dirZ));
      }

      float along() {
         return (float)Math.atan2(this.dirZ, this.dirX);
      }

      static float normalized(float angle) {
         while (angle > (float) (Math.PI / 2)) {
            angle -= (float) Math.PI;
         }

         while (angle <= (float) (-Math.PI / 2)) {
            angle += (float) Math.PI;
         }

         return angle;
      }
   }

   record Cut(float x, float z, float angle) {
      float normalX() {
         return -Mth.sin(this.angle);
      }

      float normalZ() {
         return Mth.cos(this.angle);
      }

      float distance(float px, float pz) {
         return this.normalX() * (px - this.x) + this.normalZ() * (pz - this.z);
      }
   }

   record Icon(Identifier sprite, int width, int height, boolean[] solid, int[] colors) {
      int color(int column, int row) {
         return this.colors[row * this.width + column];
      }

      boolean solid(int column, int row) {
         return column >= 0 && row >= 0 && column < this.width && row < this.height && this.solid[row * this.width + column];
      }

      int[] bounds() {
         int[] bounds = new int[]{this.width, -1, this.height, -1};

         for (int row = 0; row < this.height; row++) {
            for (int column = 0; column < this.width; column++) {
               if (this.solid(column, row)) {
                  bounds[0] = Math.min(bounds[0], column);
                  bounds[1] = Math.max(bounds[1], column);
                  bounds[2] = Math.min(bounds[2], row);
                  bounds[3] = Math.max(bounds[3], row);
               }
            }
         }

         return bounds;
      }

      float pixel(float size) {
         return size / Math.max(this.width, this.height);
      }

      ItemVoxels.Axis axis(float size) {
         float pixel = this.pixel(size);
         double sumX = 0.0;
         double sumZ = 0.0;
         int count = 0;

         for (int row = 0; row < this.height; row++) {
            for (int column = 0; column < this.width; column++) {
               if (this.solid(column, row)) {
                  sumX += this.middleX(column);
                  sumZ += this.middleZ(row);
                  count++;
               }
            }
         }

         if (count == 0) {
            return ItemVoxels.Axis.square(size / 2.0F);
         }

         double cx = sumX / count;
         double cz = sumZ / count;
         double xx = 0.0;
         double zz = 0.0;
         double xz = 0.0;

         for (int row = 0; row < this.height; row++) {
            for (int column = 0; column < this.width; column++) {
               if (this.solid(column, row)) {
                  double dx = this.middleX(column) - cx;
                  double dz = this.middleZ(row) - cz;
                  xx += dx * dx;
                  zz += dz * dz;
                  xz += dx * dz;
               }
            }
         }

         double angle = 0.5 * Math.atan2(2.0 * xz, xx - zz);
         float dirX = (float)Math.cos(angle);
         float dirZ = (float)Math.sin(angle);
         if (dirZ < -0.001F || Math.abs(dirZ) <= 0.001F && dirX < 0.0F) {
            dirX = -dirX;
            dirZ = -dirZ;
         }

         double spread = Math.sqrt((xx - zz) / 2.0 * ((xx - zz) / 2.0) + xz * xz);
         double big = (xx + zz) / 2.0 + spread;
         double small = Math.max(1.0E-6, (xx + zz) / 2.0 - spread);
         float from = Float.MAX_VALUE;
         float to = -Float.MAX_VALUE;

         for (int row = 0; row < this.height; row++) {
            for (int column = 0; column < this.width; column++) {
               if (this.solid(column, row)) {
                  float along = (float)((this.middleX(column) - cx) * dirX + (this.middleZ(row) - cz) * dirZ);
                  from = Math.min(from, along - 0.5F);
                  to = Math.max(to, along + 0.5F);
               }
            }
         }

         return new ItemVoxels.Axis((float)cx * pixel, (float)cz * pixel, dirX, dirZ, from * pixel, to * pixel, (float)Math.sqrt(big / small));
      }

      float[] solidSpan(float x, float z, float angle, float size) {
         float pixel = this.pixel(size);
         float alongX = Mth.cos(angle);
         float alongZ = Mth.sin(angle);
         float from = Float.MAX_VALUE;
         float to = -Float.MAX_VALUE;

         for (float t = -size; t <= size; t += pixel / 4.0F) {
            float px = (x + alongX * t) / pixel;
            float pz = (z + alongZ * t) / pixel;
            int column = Mth.floor(this.width / 2.0F - px);
            int row = Mth.floor(this.height / 2.0F - pz);
            if (this.solid(column, row)) {
               from = Math.min(from, t);
               to = Math.max(to, t);
            }
         }

         return new float[]{from, to};
      }

      ItemVoxels.Icon half(boolean far) {
         ItemVoxels.Axis axis = this.axis(Math.max(this.width, this.height));
         boolean[] kept = new boolean[this.solid.length];

         for (int row = 0; row < this.height; row++) {
            for (int column = 0; column < this.width; column++) {
               if (this.solid(column, row)) {
                  float side = (this.middleX(column) - axis.x()) * -axis.dirZ() + (this.middleZ(row) - axis.z()) * axis.dirX();
                  float towardsFar = -axis.dirZ() * 0.0F + axis.dirX();
                  kept[row * this.width + column] = side * (towardsFar >= 0.0F ? 1.0F : -1.0F) >= 0.0F == far;
               }
            }
         }

         return new ItemVoxels.Icon(this.sprite, this.width, this.height, kept, this.colors);
      }

      private float middleX(int column) {
         return this.width / 2.0F - column - 0.5F;
      }

      private float middleZ(int row) {
         return this.height / 2.0F - row - 0.5F;
      }
   }

   record Look(Item item, Object models) {
      static ItemVoxels.Look of(ItemStack stack) {
         return new ItemVoxels.Look(stack.getItem(), new ArrayList((List)ItemVoxels.look(stack).getModelIdentity()));
      }
   }
}
