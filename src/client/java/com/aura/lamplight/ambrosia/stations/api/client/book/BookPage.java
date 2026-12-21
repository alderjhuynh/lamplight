package com.aura.lamplight.ambrosia.stations.api.client.book;

import java.util.List;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public record BookPage(Object key, ItemStack result, List<Ingredient> ingredients, List<ItemStack> foot, Component note, String kind, String group) {
   public BookPage {
      Objects.requireNonNull(key, "key");
      Objects.requireNonNull(result, "result");
      ingredients = List.copyOf(ingredients);
      foot = foot == null ? List.of() : List.copyOf(foot);
   }

   public BookPage(Object key, ItemStack result, List<Ingredient> ingredients) {
      this(key, result, ingredients, List.of(), null, null, null);
   }

   public BookPage(Object key, ItemStack result, List<Ingredient> ingredients, String kind) {
      this(key, result, ingredients, List.of(), null, kind, null);
   }

   public Object place() {
      return this.group != null && !this.group.isEmpty() ? this.kind + "/" + this.group : this.key;
   }
}
