package com.aura.lamplight.folio.fx;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class SpellOutline {
    private SpellOutline() {}

    public static final int SHOCK_BLUE = 0x50B3D8;
    public static final int RETRIBUTION_RED = 0xD0121B;

    public static void apply(final LivingEntity entity, final Identifier source, final int rgb, final int ticks) {
        EntityFx.set(entity, EntityFx.Kind.OUTLINE, source, 0xFF000000 | (rgb & 0xFFFFFF), ticks);
    }

    public static void remove(final Entity entity, final Identifier source) {
        EntityFx.clear(entity, EntityFx.Kind.OUTLINE, source);
    }

    public static boolean has(final Entity entity, final Identifier source) {
        return EntityFx.has(entity, EntityFx.Kind.OUTLINE, source);
    }
}
