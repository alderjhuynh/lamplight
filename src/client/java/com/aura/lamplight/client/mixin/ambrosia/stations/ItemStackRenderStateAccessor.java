package com.aura.lamplight.client.mixin.ambrosia.stations;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
   @Accessor("activeLayerCount")
   int stations$layerCount();

   @Accessor("layers")
   LayerRenderState[] stations$layers();
}
