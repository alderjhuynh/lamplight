package com.aura.lamplight.ambrosia.cookinganims.station;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface KitchenStump extends KitchenBoard {
   boolean cookinganims$isDirty();

   int cookinganims$foodCuts();

   boolean cookinganims$split(ItemStack var1, Player var2);

   void cookinganims$tellDirty(Player var1);

   default boolean cookinganims$refuses(ItemStack stack) {
      return stack.has(DataComponents.FOOD) && this.cookinganims$isDirty();
   }

   static KitchenStump of(Object entity) {
      return entity instanceof KitchenStump stump ? stump : null;
   }
}
