package com.aura.lamplight.mixin.ambrosia.cookinganims;

import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ShapedRecipe.class)
public interface ShapedRecipeAccessor {
   @Accessor("result")
   ItemStackTemplate cookinganims$result();
}
