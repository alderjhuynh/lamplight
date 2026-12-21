package com.aura.lamplight.ambrosia.handson;

import com.aura.lamplight.ambrosia.Ambrosia;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class HandsOn {
    private HandsOn() {}

    public static final TagKey<Item> SPOONS = TagKey.create(Registries.ITEM, Ambrosia.id("cooking_spoons"));

    private static volatile HandsOnFx fx = new DefaultHandsOnFx();

    public static HandsOnFx fx() {
        return fx;
    }

    public static void setFx(HandsOnFx replacement) {
        fx = replacement == null ? new DefaultHandsOnFx() : replacement;
    }

    public static boolean isSpoon(ItemStack stack) {
        return !stack.isEmpty() && stack.is(SPOONS);
    }

    public static Identifier id(String path) {
        return Ambrosia.id(path);
    }
}
