package com.aura.lamplight.ambrosia.stations.api.state;

import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;

public record SlotRules(int maxStack, Predicate<ItemStack> accepts, boolean returnOnClose, boolean handPlaced) {
   public static final SlotRules DEFAULT = new SlotRules(64, stack -> true, true, false);

   public SlotRules(int maxStack, Predicate<ItemStack> accepts, boolean returnOnClose, boolean handPlaced) {
      if (maxStack >= 1 && maxStack <= 64) {
         this.maxStack = maxStack;
         this.accepts = accepts;
         this.returnOnClose = returnOnClose;
         this.handPlaced = handPlaced;
      } else {
         throw new IllegalArgumentException("maxStack must be 1..64, got " + maxStack);
      }
   }

   public SlotRules maxStack(int value) {
      return new SlotRules(value, this.accepts, this.returnOnClose, this.handPlaced);
   }

   public SlotRules accepts(Predicate<ItemStack> value) {
      return new SlotRules(this.maxStack, value, this.returnOnClose, this.handPlaced);
   }

   public SlotRules kept() {
      return new SlotRules(this.maxStack, this.accepts, false, this.handPlaced);
   }

   public SlotRules placed() {
      return new SlotRules(this.maxStack, this.accepts, this.returnOnClose, true);
   }

   public int limitFor(ItemStack stack) {
      return Math.min(this.maxStack, stack.getMaxStackSize());
   }
}
