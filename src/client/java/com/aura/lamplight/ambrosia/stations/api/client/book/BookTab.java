package com.aura.lamplight.ambrosia.stations.api.client.book;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public record BookTab(String kind, ItemStack icon, Component name) {
   public static final String RECENT = "#recent";

   public static BookTab all(ItemStack icon, Component name) {
      return new BookTab(null, icon, name);
   }

   public static BookTab recent(ItemStack icon, Component name) {
      return new BookTab("#recent", icon, name);
   }
}
