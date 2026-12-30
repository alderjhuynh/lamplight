package com.aura.lamplight.puppeteer.particle;

import com.aura.lamplight.puppeteer.Puppeteer;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class EmoteParticles {
    private EmoteParticles() {}

    public static final SimpleParticleType COIN_INDICATOR = register("coin_indicator");
    public static final SimpleParticleType SWEAT_DROP = register("sweat_drop");
    public static final SimpleParticleType BLUSH = register("blush");
    public static final SimpleParticleType EMOTE_HEART = register("emote_heart");
    public static final SimpleParticleType POPPING_HEART = register("popping_heart");
    public static final SimpleParticleType GROUND_DUST = register("ground_dust");

    private static SimpleParticleType register(final String name) {
        return Registry.register(
            BuiltInRegistries.PARTICLE_TYPE, Puppeteer.id(name), FabricParticleTypes.simple());
    }

    public static void register() {
        Puppeteer.LOGGER.info("Registered emote particles");
    }
}
