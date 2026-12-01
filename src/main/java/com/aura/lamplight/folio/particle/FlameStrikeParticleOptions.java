package com.aura.lamplight.folio.particle;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

public record FlameStrikeParticleOptions(Vec3 direction) implements ParticleOptions {

    public static final MapCodec<FlameStrikeParticleOptions> CODEC =
        RecordCodecBuilder.mapCodec(instance -> instance.group(
            Vec3.CODEC.fieldOf("direction").forGetter(FlameStrikeParticleOptions::direction)
        ).apply(instance, FlameStrikeParticleOptions::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FlameStrikeParticleOptions> STREAM_CODEC =
        StreamCodec.composite(
            Vec3.STREAM_CODEC, FlameStrikeParticleOptions::direction,
            FlameStrikeParticleOptions::new
        );

    @Override
    public ParticleType<?> getType() {
        return ModParticles.FLAME_STRIKE;
    }
}
