package com.aura.lamplight.ambrosia.cookinganims.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;

final class UsableCache {
   private final Map<Object, Boolean> known = new HashMap<>();

   boolean test(ItemStack stack, Predicate<ItemStack> usable) {
      Object key = stack.getComponentsPatch().isEmpty() ? stack.getItem() : List.of(stack.getItem(), stack.getComponentsPatch());
      Boolean found = this.known.get(key);
      if (found == null) {
         found = usable.test(stack);
         this.known.put(key, found);
      }

      return found;
   }

   void clear() {
      this.known.clear();
   }
}
