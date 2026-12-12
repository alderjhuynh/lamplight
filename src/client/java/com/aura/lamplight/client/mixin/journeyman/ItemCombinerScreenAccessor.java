package com.aura.lamplight.client.mixin.journeyman;

import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemCombinerScreen.class)
public interface ItemCombinerScreenAccessor {
	@Accessor("menuResource")
	Identifier lamplight$getMenuResource();

	@Mutable
	@Accessor("menuResource")
	void lamplight$setMenuResource(Identifier id);
}
