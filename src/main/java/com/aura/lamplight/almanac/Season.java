package com.aura.lamplight.almanac;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public enum Season {
    SPRING("spring", ChatFormatting.GREEN),
    SUMMER("summer", ChatFormatting.YELLOW),
    AUTUMN("autumn", ChatFormatting.GOLD),
    WINTER("winter", ChatFormatting.AQUA);

    public static final Season[] VALUES = values();

    private final String id;
    private final ChatFormatting color;

    Season(final String id, final ChatFormatting color) {
        this.id = id;
        this.color = color;
    }

    public String id() {
        return id;
    }

    public ChatFormatting color() {
        return color;
    }

    public Season next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    public Season previous() {
        return VALUES[(ordinal() + VALUES.length - 1) % VALUES.length];
    }

    public MutableComponent displayName() {
        return Component.translatable("almanac.lamplight.season." + id).withStyle(color);
    }
}
