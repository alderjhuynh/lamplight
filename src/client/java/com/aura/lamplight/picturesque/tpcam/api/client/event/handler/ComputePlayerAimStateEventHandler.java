package com.aura.lamplight.picturesque.tpcam.api.client.event.handler;

import com.aura.lamplight.picturesque.tpcam.api.client.event.ComputePlayerAimStateEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

public interface ComputePlayerAimStateEventHandler {
   void handle(ComputePlayerAimStateEvent var1);

   static ComputePlayerAimStateEventHandler mainHandMatches(ItemLike... items) {
      return event -> {
         if (!event.getResult()) {
            event.setResult(containsItem(event.getEntity().getMainHandItem().getItem(), items));
         }
      };
   }

   static ComputePlayerAimStateEventHandler offHandMatches(ItemLike... items) {
      return event -> {
         if (!event.getResult()) {
            event.setResult(event.getResult() || containsItem(event.getEntity().getOffhandItem().getItem(), items));
         }
      };
   }

   static ComputePlayerAimStateEventHandler anyHandMatches(ItemLike... items) {
      return event -> {
         if (!event.getResult()) {
            event.setResult(
               containsItem(event.getEntity().getMainHandItem().getItem(), items) || containsItem(event.getEntity().getOffhandItem().getItem(), items)
            );
         }
      };
   }

   private static boolean containsItem(Item itemToFind, ItemLike... items) {
      for (ItemLike item : items) {
         if (itemToFind.equals(item.asItem())) {
            return true;
         }
      }

      return false;
   }
}
