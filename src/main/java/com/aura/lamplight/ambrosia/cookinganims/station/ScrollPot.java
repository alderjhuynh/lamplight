package com.aura.lamplight.ambrosia.cookinganims.station;

import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;

public interface ScrollPot {
   Identifier FIRE = Identifier.fromNamespaceAndPath("irons_spellbooks", "fire");
   Identifier ICE = Identifier.fromNamespaceAndPath("irons_spellbooks", "ice");
   Identifier LIGHTNING = Identifier.fromNamespaceAndPath("irons_spellbooks", "lightning");
   Identifier HOLY = Identifier.fromNamespaceAndPath("irons_spellbooks", "holy");
   Identifier GLUTTONY = Identifier.fromNamespaceAndPath("farmers_spell", "gluttony");

   ItemStack cookinganims$scroll();

   void cookinganims$setScroll(ItemStack var1);

   boolean cookinganims$isScroll(ItemStack var1);

   Identifier cookinganims$schoolOf(ItemStack var1);

   Identifier cookinganims$schoolFor(CookingPotRecipe var1);

   List<ItemStack> cookinganims$scrollsOf(Identifier var1);

   Ingredient cookinganims$scrollIngredient(Identifier var1);

   int cookinganims$colorOf(Identifier var1);

   boolean cookinganims$isOwnRecipe(CookingPotRecipe var1);

   default Identifier cookinganims$school() {
      ItemStack scroll = this.cookinganims$scroll();
      return scroll.isEmpty() ? null : this.cookinganims$schoolOf(scroll);
   }

   Optional<RecipeHolder<CookingPotRecipe>> cookinganims$waiting(Level var1, List<ItemStack> var2);

   default int scrollSlot(Inventory inventory, Identifier school) {
      if (school == null) {
         return -1;
      }

      if (this.cookinganims$isScroll(inventory.getSelectedItem()) && school.equals(this.cookinganims$schoolOf(inventory.getSelectedItem()))) {
         return inventory.getSelectedSlot();
      }

      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = inventory.getItem(slot);
         if (this.cookinganims$isScroll(stack) && school.equals(this.cookinganims$schoolOf(stack))) {
            return slot;
         }
      }

      return -1;
   }

   static ScrollPot of(BlockEntity entity) {
      return entity instanceof ScrollPot pot ? pot : null;
   }
}
