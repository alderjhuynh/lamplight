package com.aura.lamplight.folio.sound;

import com.aura.lamplight.folio.Folio;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public final class FolioSounds {
    private FolioSounds() {}

    public static final SoundEvent  FIREBALL_PREPARE = register("spell.fireball.prepare");
    public static final SoundEvent FIREBALL_INITIAL_CAST = register("spell.fireball.initial_cast");
    public static final SoundEvent FIREBALL_CAST = register("spell.fireball.cast");
    public static final SoundEvent FIREBALL_IMPACT = register("spell.fireball.impact");
    public static final SoundEvent FIREBALL_IMPACT_HEAVY = register("spell.fireball.impact_heavy");

    public static final SoundEvent SHIELD_CAST = register("spell.shield.cast");
    public static final SoundEvent SHIELD_HIT = register("spell.shield.hit");

    public static final SoundEvent FLAME_STRIKE_CAST = register("spell.flame_strike.cast");
    public static final SoundEvent FLAME_STRIKE_HIT = register("spell.flame_strike.hit");

    public static final SoundEvent GALEFIST_INITIAL_CAST = register("spell.galefist.initial_cast");
    public static final SoundEvent GALEFIST_RELEASE = register("spell.galefist.release");
    public static final SoundEvent GALEFIST_IMPACT = register("spell.galefist.impact");

    public static final SoundEvent SEVERING_STEP_CAST = register("spell.severing_step.cast");
    public static final SoundEvent SEVERING_STEP_HIT = register("spell.severing_step.hit");
    public static final SoundEvent SEVERING_STEP_MISS = register("spell.severing_step.miss");

    private static SoundEvent register(final String path) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, Folio.id(path),
            SoundEvent.createVariableRangeEvent(Folio.id(path)));
    }

    public static void initialize() {
        Folio.LOGGER.info("Registered folio sounds");
    }
}
