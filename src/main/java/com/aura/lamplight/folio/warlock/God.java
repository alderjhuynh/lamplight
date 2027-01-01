package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.spell.SpellSchool;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class God {
    private God() {}

    public static int color(final SpellSchool school) {
        return switch (school) {
            case ICE -> 0x7FE0FF;
            case LIGHTNING -> 0x29D3F2;
            case NATURE -> 0x6E9B4B;
            case ARCANE -> 0xA24BD1;
            case FLAME -> 0xF28C1B;
            case BLOOD -> 0xC40D12;
            case WIND -> 0xDCE8EE;
            case HOLY -> 0xF2C94C;
        };
    }

    public static SoundEvent sound(final SpellSchool school) {
        return switch (school) {
            case ICE -> SoundEvents.GLASS_PLACE;
            case LIGHTNING -> SoundEvents.LIGHTNING_BOLT_IMPACT;
            case NATURE -> SoundEvents.ROOTED_DIRT_BREAK;
            case ARCANE -> SoundEvents.AMETHYST_BLOCK_RESONATE;
            case FLAME -> SoundEvents.FIRECHARGE_USE;
            case BLOOD -> SoundEvents.ZOMBIE_INFECT;
            case WIND -> SoundEvents.BREEZE_IDLE_AIR;
            case HOLY -> SoundEvents.BELL_RESONATE;
        };
    }

    public static Component name(final SpellSchool school) {
        return Component.translatable("god.lamplight." + school.id());
    }

    public static Component passive(final SpellSchool school) {
        return Component.translatable("god.lamplight." + school.id() + ".passive");
    }

    public static Component tenet(final SpellSchool school) {
        return Component.translatable("god.lamplight." + school.id() + ".tenet");
    }
}
