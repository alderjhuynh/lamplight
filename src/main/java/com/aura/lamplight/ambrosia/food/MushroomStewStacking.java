package com.aura.lamplight.ambrosia.food;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MushroomStewStacking {
    public static final int STACK_SIZE = 16;
    public static final int POT_STACK_SIZE = 64;

    private MushroomStewStacking() {
    }

    public static void register() {
        DefaultItemComponentEvents.MODIFY.register(context ->
                context.modify(Items.MUSHROOM_STEW, builder ->
                        builder.set(DataComponents.MAX_STACK_SIZE, STACK_SIZE)));
    }

    public static ItemStack potResult() {
        ItemStack stew = new ItemStack(Items.MUSHROOM_STEW);
        stew.set(DataComponents.MAX_STACK_SIZE, POT_STACK_SIZE);
        return stew;
    }
}
