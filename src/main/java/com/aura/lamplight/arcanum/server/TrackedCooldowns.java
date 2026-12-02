package com.aura.lamplight.arcanum.server;

import net.minecraft.world.item.ItemStack;

public interface TrackedCooldowns {
    int lamplight$remainingTicks(ItemStack stack);
}
