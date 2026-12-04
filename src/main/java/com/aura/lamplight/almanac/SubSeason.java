package com.aura.lamplight.almanac;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public enum SubSeason {
    EARLY("early"),
    MID("mid"),
    LATE("late");

    public static final SubSeason[] VALUES = values();

    private final String id;

    SubSeason(final String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public MutableComponent displayName(final Season season) {
        return Component.translatable("almanac.lamplight.subseason." + id, season.displayName())
                .withStyle(season.color());
    }
}
