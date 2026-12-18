package com.aura.lamplight.folio.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record GroundWaveParticleOptions(float size, int rgb) implements ParticleOptions {

    public static final MapCodec<GroundWaveParticleOptions> CODEC =
        RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.FLOAT.fieldOf("size").forGetter(GroundWaveParticleOptions::size),
            Codec.INT.fieldOf("rgb").forGetter(GroundWaveParticleOptions::rgb)
        ).apply(instance, GroundWaveParticleOptions::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, GroundWaveParticleOptions> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.FLOAT, GroundWaveParticleOptions::size,
            ByteBufCodecs.INT, GroundWaveParticleOptions::rgb,
            GroundWaveParticleOptions::new
        );

    @Override
    public ParticleType<?> getType() {
        return ModParticles.GROUND_WAVE;
    }
}
