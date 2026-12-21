package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationsParticles;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.cookinganims.FarmersDelightContent;
import com.aura.lamplight.ambrosia.cookinganims.KitchenTags;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

final class KitchenLooks {
   static final int RAW_EGG = -924392744;
   private static final int SHELL = -1386056;

   private KitchenLooks() {
   }

   static boolean isCracked(ItemStack stack) {
      return KitchenTags.is(stack, KitchenTags.CRACKED);
   }

   static boolean isPoured(ItemStack stack) {
      return KitchenTags.is(stack, KitchenTags.POURED);
   }

   static ItemStack opened(ItemStack stack) {
      if (!isCracked(stack)) {
         return stack;
      }

      Item fried = (Item)BuiltInRegistries.ITEM.getValue(FarmersDelightContent.id("fried_egg"));
      return fried == Items.AIR ? stack : new ItemStack(fried);
   }

   static int liquidColor(ItemStack stack) {
      return liquid(stack).map(liquid -> liquid.icon().color(liquid.column(), liquid.row()) | 0xFF000000).orElse(0xFF000000 | FoodColors.main(stack));
   }

   static Optional<KitchenLooks.Liquid> liquid(ItemStack stack) {
      Optional<ItemVoxels.Icon> full = ItemVoxels.icon(stack);
      if (full.isEmpty()) {
         return Optional.empty();
      }

      Item container = RecipeParts.remainder(stack.getItem());
      Optional<ItemVoxels.Icon> empty = container == null ? Optional.empty() : ItemVoxels.icon(new ItemStack(container));
      int[] at = ItemVoxels.contents(full.get(), empty);
      int[] light = ItemVoxels.lightest(full.get(), empty);
      return Optional.of(new KitchenLooks.Liquid(full.get(), at[0], at[1], light[0], light[1]));
   }

   static int fryingTint(ItemStack raw, ItemStack cooked, float up, int seared, float sear) {
      if (up >= 1.0F) {
         return -1;
      }

      float done = Math.max(0.0F, up);
      if (isCracked(raw)) {
         return mix(-924392744, -1, done);
      }

      int from = FoodColors.main(raw);
      int to = FoodColors.main(cooked);
      int target = -16777216;

      for (int shift = 0; shift <= 16; shift += 8) {
         float a = Math.max(1, from >> shift & 0xFF);
         float b = to >> shift & 0xFF;
         target |= Math.round(Math.min(1.0F, b / a) * 255.0F) << shift;
      }

      if (raw.is(ItemTags.MEAT) || raw.is(ItemTags.FISHES)) {
         target = mix(target, seared, 0.4F);
      }

      return mix(-1, target, done * sear);
   }

   static int mix(int from, int to, float amount) {
      int color = 0;

      for (int shift = 0; shift <= 24; shift += 8) {
         float a = from >>> shift & 0xFF;
         float b = to >>> shift & 0xFF;
         color |= Math.round(a + (b - a) * amount) << shift;
      }

      return color;
   }

   static void crack(StationView view, String node, Vector3f at) {
      view.spawnParticles(StationsParticles.DUST, at, new Vector3f(0.0F, 3.0F, 0.0F), 1.0F, 5, -1386056);
      view.playSound(SoundEvents.TURTLE_EGG_CRACK, node, 0.35F, 1.5F);
   }

   record Liquid(ItemVoxels.Icon icon, int column, int row, int lightColumn, int lightRow) {
   }
}
