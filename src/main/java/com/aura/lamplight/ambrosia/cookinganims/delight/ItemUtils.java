package com.aura.lamplight.ambrosia.cookinganims.delight;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class ItemUtils {
    private ItemUtils() {}

    public static void spawnItemEntity(Level level, ItemStack stack, double x, double y, double z, double dx, double dy, double dz) {
        ItemEntity entity = new ItemEntity(level, x, y, z, stack);
        entity.setDeltaMovement(dx, dy, dz);
        level.addFreshEntity(entity);
    }
}
