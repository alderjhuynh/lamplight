package com.aura.lamplight.mixin.ambrosia.cookinganims;

import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RecipeManager.class)
public interface RecipeManagerAccessor {
   @Accessor("recipes")
   RecipeMap cookinganims$recipes();

   @Mutable
   @Accessor("recipes")
   void cookinganims$setRecipes(RecipeMap var1);
}
