package com.aura.lamplight.ambrosia.cookinganims;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class KitchenTags {
   public static final TagKey<Item> SLICED_STRAIGHT = tag("sliced_straight");
   public static final TagKey<Item> CUT_IN_WEDGES = tag("cut_in_wedges");
   public static final TagKey<Item> CUT_IN_STRIPS = tag("cut_in_strips");
   public static final TagKey<Item> POURED = tag("poured");
   public static final TagKey<Item> CRACKED = tag("cracked");
   public static final TagKey<Item> DISSOLVES = tag("dissolves");
   public static final TagKey<Item> STRAINED = tag("strained");
   public static final TagKey<Item> GRAINS = tag("grains");
   public static final TagKey<Item> NOT_ON_GRILL = tag("not_on_grill");
   public static final TagKey<Item> ONE_SIDED = tag("one_sided");
   public static final TagKey<Item> FROZEN = tag("frozen");
   public static final TagKey<Item> WRAPPED = tag("wrapped");
   public static final TagKey<Item> TOSSED = tag("tossed");
   public static final TagKey<Item> ARRANGED = tag("arranged");

   private KitchenTags() {
   }

   public static boolean is(ItemStack stack, TagKey<Item> tag) {
      return !stack.isEmpty() && stack.is(tag);
   }

   private static TagKey<Item> tag(String name) {
      return TagKey.create(Registries.ITEM, CookingAnims.id(name));
   }
}
