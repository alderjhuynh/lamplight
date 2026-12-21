package com.aura.lamplight.ambrosia.cookinganims.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.client.mixin.ambrosia.cookinganims.SpriteContentsAccessor;
import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import java.awt.Color;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;

final class FoodColors {
   private static final Map<ItemVoxels.Look, Integer> CACHE = new HashMap<>();
   private static final int FALLBACK = 11575408;
   private static final int EGG = 15916186;
   private static final int HUES = 12;
   private static final Map<ItemVoxels.Look, Integer> MAIN = new HashMap<>();
   private static final Map<ItemVoxels.Look, Integer> BROTH = new HashMap<>();
   private static BlockStateModel readWith;
   private static final float BOWL_TOP = 0.6F;
   private static final float GREY = 0.14F;
   private static final float WARM_HUE = 0.1F;
   private static final float MIN_SATURATION = 0.38F;
   private static final float MIN_BRIGHTNESS = 0.72F;

   private FoodColors() {
   }

   static int of(ItemStack stack) {
      forgetOnReload();
      return CACHE.computeIfAbsent(
         ItemVoxels.Look.of(stack),
         look -> KitchenLooks.isPoured(stack) ? KitchenLooks.liquidColor(stack) & 16777215 : (KitchenLooks.isCracked(stack) ? 15916186 : sample(stack))
      );
   }

   private static void forgetOnReload() {
      BlockStateModel missing = SceneDraw.missingModel();
      if (missing != readWith) {
         readWith = missing;
         CACHE.clear();
         MAIN.clear();
         BROTH.clear();
      }
   }

   static int ofTexture(Identifier texture) {
      TextureAtlasSprite sprite = SceneDraw.blockSprite(texture);
      return sprite != null && !sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation()) ? sample(sprite.contents()) : 0;
   }

   private static int sample(ItemStack stack) {
      return sample(contents(stack));
   }

   private static int sample(SpriteContents contents) {
      NativeImage image = ((SpriteContentsAccessor)contents).cookinganims$originalImage();
      long red = 0L;
      long green = 0L;
      long blue = 0L;
      long weight = 0L;

      for (int y = 0; y < contents.height(); y++) {
         for (int x = 0; x < contents.width(); x++) {
            int abgr = ARGB.toABGR(image.getPixel(x, y));
            if (abgr >>> 24 >= 128) {
               int r = abgr & 0xFF;
               int g = abgr >> 8 & 0xFF;
               int b = abgr >> 16 & 0xFF;
               int vivid = 1 + Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
               red += (long)r * vivid;
               green += (long)g * vivid;
               blue += (long)b * vivid;
               weight += vivid;
            }
         }
      }

      return weight == 0L ? 11575408 : (int)(red / weight) << 16 | (int)(green / weight) << 8 | (int)(blue / weight);
   }

   static int main(ItemStack stack) {
      forgetOnReload();
      return MAIN.computeIfAbsent(ItemVoxels.Look.of(stack), look -> sampleMain(stack, 1.0F, Set.of()));
   }

   static int broth(Level level, ItemStack meal) {
      forgetOnReload();
      return BROTH.computeIfAbsent(
         ItemVoxels.Look.of(meal),
         look -> {
            Set<Integer> container = colours(container(level, meal));
            return !container.isEmpty() && drawsAny(meal, container)
               ? sampleMain(meal, 1.0F, container)
               : sampleMain(meal, container.isEmpty() ? 1.0F : 0.6F, Set.of());
         }
      );
   }

   private static ItemStack container(Level level, ItemStack meal) {
      for (RecipeHolder<CookingPotRecipe> holder : Platform.INSTANCE.cookingRecipes(level)) {
         CookingPotRecipe recipe = (CookingPotRecipe)holder.value();
         if (RecipeParts.result(recipe).is(meal.getItem()) && !RecipeParts.container(recipe).isEmpty()) {
            return RecipeParts.container(recipe);
         }
      }

      return RecipeParts.hasRemainder(meal.getItem()) ? new ItemStack(RecipeParts.remainder(meal.getItem())) : ItemStack.EMPTY;
   }

   private static NativeImage image(ItemStack stack) {
      return ((SpriteContentsAccessor)contents(stack)).cookinganims$originalImage();
   }

   private static SpriteContents contents(ItemStack stack) {
      return ItemVoxels.particle(stack).contents();
   }

   private static Set<Integer> colours(ItemStack stack) {
      Set<Integer> colours = new HashSet<>();
      if (!stack.isEmpty()) {
         SpriteContents contents = contents(stack);
         NativeImage image = image(stack);

         for (int y = 0; y < contents.height(); y++) {
            for (int x = 0; x < contents.width(); x++) {
               int abgr = ARGB.toABGR(image.getPixel(x, y));
               if (abgr >>> 24 >= 128) {
                  colours.add(abgr & 16777215);
               }
            }
         }
      }

      return colours;
   }

   private static boolean drawsAny(ItemStack stack, Set<Integer> colours) {
      SpriteContents contents = contents(stack);
      NativeImage image = image(stack);

      for (int y = 0; y < contents.height(); y++) {
         for (int x = 0; x < contents.width(); x++) {
            int abgr = ARGB.toABGR(image.getPixel(x, y));
            if (abgr >>> 24 >= 128 && colours.contains(abgr & 16777215)) {
               return true;
            }
         }
      }

      return false;
   }

   private static int sampleMain(ItemStack stack, float rows, Set<Integer> leftOut) {
      SpriteContents contents = contents(stack);
      NativeImage image = image(stack);
      long[][] hues = new long[12][4];

      for (int y = 0; y < contents.height() * rows; y++) {
         for (int x = 0; x < contents.width(); x++) {
            int abgr = ARGB.toABGR(image.getPixel(x, y));
            if (abgr >>> 24 >= 128 && !leftOut.contains(abgr & 16777215)) {
               int r = abgr & 0xFF;
               int g = abgr >> 8 & 0xFF;
               int b = abgr >> 16 & 0xFF;
               float[] hsb = Color.RGBtoHSB(r, g, b, null);
               if (!(hsb[2] < 0.3F)) {
                  int weight = 1 + Math.round(hsb[1] * 4.0F);
                  int hue = Math.min(11, (int)(hsb[0] * 12.0F));
                  long[] family = hues[hue == 11 ? 0 : hue];
                  family[0] += (long)r * weight;
                  family[1] += (long)g * weight;
                  family[2] += (long)b * weight;
                  family[3] += weight;
               }
            }
         }
      }

      long[] best = hues[0];

      for (long[] family : hues) {
         best = family[3] > best[3] ? family : best;
      }

      if (best[3] == 0L) {
         return 11575408;
      }

      float[] hsb = Color.RGBtoHSB((int)(best[0] / best[3]), (int)(best[1] / best[3]), (int)(best[2] / best[3]), null);
      float hue = hsb[1] < 0.14F ? 0.1F : hsb[0];
      float saturation = Math.max(0.38F, Math.min(1.0F, hsb[1] * 1.3F));
      float brightness = Math.max(0.72F, Math.min(1.0F, hsb[2] * 1.2F));
      return Color.HSBtoRGB(hue, saturation, brightness) & 16777215;
   }

   static boolean isGreen(int rgb) {
      float hue = Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null)[0];
      return hue > 0.2F && hue < 0.47F;
   }

   static int lighter(int rgb, float amount) {
      int result = 0;

      for (int shift = 0; shift < 24; shift += 8) {
         int value = rgb >> shift & 0xFF;
         result |= Math.round(value + (255 - value) * amount) << shift;
      }

      return result;
   }

   static int mix(Iterable<ItemStack> stacks) {
      int red = 0;
      int green = 0;
      int blue = 0;
      int count = 0;

      for (ItemStack stack : stacks) {
         if (!stack.isEmpty()) {
            int color = of(stack);
            red += color >> 16 & 0xFF;
            green += color >> 8 & 0xFF;
            blue += color & 0xFF;
            count++;
         }
      }

      return count == 0 ? 11575408 : red / count << 16 | green / count << 8 | blue / count;
   }
}
