package com.aura.lamplight.ambrosia.cookinganims.station;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

public interface BoardLayers {
   NonNullList<ItemStack> cookinganims$layers();

   void cookinganims$layersChanged();
}
