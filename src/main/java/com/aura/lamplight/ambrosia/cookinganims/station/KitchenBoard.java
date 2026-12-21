package com.aura.lamplight.ambrosia.cookinganims.station;

import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public interface KitchenBoard extends BoardLayers {
   ItemStack cookinganims$stored();

   void cookinganims$store(ItemStack var1);

   boolean cookinganims$isCarving();

   void cookinganims$setCarving(boolean var1);

   int cookinganims$maxStack();

   boolean cookinganims$carve(ItemStack var1);

   boolean cookinganims$cut(ItemStack var1, Player var2);

   BlockEntity cookinganims$blockEntity();

   default boolean cookinganims$rendersBoard() {
      return false;
   }

   default Map<Identifier, Identifier> cookinganims$cuts() {
      return null;
   }

   default void cookinganims$cutsChanged() {
   }

   default void cookinganims$cutWith(Identifier recipe) {
   }

   static KitchenBoard of(BlockEntity entity) {
      return entity instanceof KitchenBoard board ? board : null;
   }
}
