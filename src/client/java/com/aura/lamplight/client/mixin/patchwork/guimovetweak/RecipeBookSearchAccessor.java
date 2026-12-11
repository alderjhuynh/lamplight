package com.aura.lamplight.client.mixin.patchwork.guimovetweak;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RecipeBookComponent.class)
public interface RecipeBookSearchAccessor {
    @Accessor("searchBox")
    @Nullable EditBox patchwork$getSearchBox();
}
