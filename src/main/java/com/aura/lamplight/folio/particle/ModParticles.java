package com.aura.lamplight.folio.particle;

import com.aura.lamplight.folio.Folio;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModParticles {
    private ModParticles() {}

    public static final ParticleType<FlameChargeParticleOptions> FLAME_CHARGE = Registry.register(
        BuiltInRegistries.PARTICLE_TYPE, Folio.id("flame_charge"),
        FabricParticleTypes.complex(FlameChargeParticleOptions.CODEC, FlameChargeParticleOptions.STREAM_CODEC));

    public static final ParticleType<BlastwaveParticleOptions> BLASTWAVE = Registry.register(
        BuiltInRegistries.PARTICLE_TYPE, Folio.id("blastwave"),
        FabricParticleTypes.complex(BlastwaveParticleOptions.CODEC, BlastwaveParticleOptions.STREAM_CODEC));

    public static final ParticleType<GroundWaveParticleOptions> GROUND_WAVE = Registry.register(
        BuiltInRegistries.PARTICLE_TYPE, Folio.id("ground_wave"),
        FabricParticleTypes.complex(GroundWaveParticleOptions.CODEC, GroundWaveParticleOptions.STREAM_CODEC));

    public static final SimpleParticleType FIERY_SMOKE = Registry.register(
        BuiltInRegistries.PARTICLE_TYPE, Folio.id("fiery_smoke"),
        FabricParticleTypes.simple());

    public static final ParticleType<FlameStrikeParticleOptions> FLAME_STRIKE = Registry.register(
        BuiltInRegistries.PARTICLE_TYPE, Folio.id("flame_strike"),
        FabricParticleTypes.complex(FlameStrikeParticleOptions.CODEC, FlameStrikeParticleOptions.STREAM_CODEC));

    public static final ParticleType<ShieldParticleOptions> SHIELD = Registry.register(
        BuiltInRegistries.PARTICLE_TYPE, Folio.id("shield"),
        FabricParticleTypes.complex(ShieldParticleOptions.CODEC, ShieldParticleOptions.STREAM_CODEC));

    public static final ParticleType<GalefistParticleOptions> GALEFIST = Registry.register(
        BuiltInRegistries.PARTICLE_TYPE, Folio.id("galefist"),
        FabricParticleTypes.complex(GalefistParticleOptions.CODEC, GalefistParticleOptions.STREAM_CODEC));

    public static final ParticleType<FxParticleOptions> FX = Registry.register(
        BuiltInRegistries.PARTICLE_TYPE, Folio.id("fx"),
        FabricParticleTypes.complex(FxParticleOptions.CODEC, FxParticleOptions.STREAM_CODEC));

    public static final ParticleType<ArcaneSlashParticleOptions> ARCANE_SLASH = Registry.register(
        BuiltInRegistries.PARTICLE_TYPE, Folio.id("arcane_slash"),
        FabricParticleTypes.complex(ArcaneSlashParticleOptions.CODEC, ArcaneSlashParticleOptions.STREAM_CODEC));

    public static void register() {
        Folio.LOGGER.info("Registered folio particles");
    }
}
