package com.aura.lamplight.folio.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

public record ArcaneSlashParticleOptions(Vec3 direction, float size, boolean flat) implements ParticleOptions {

    public static final MapCodec<ArcaneSlashParticleOptions> CODEC =
        RecordCodecBuilder.mapCodec(instance -> instance.group(
            Vec3.CODEC.fieldOf("direction").forGetter(ArcaneSlashParticleOptions::direction),
            Codec.FLOAT.fieldOf("size").forGetter(ArcaneSlashParticleOptions::size),
            Codec.BOOL.fieldOf("flat").forGetter(ArcaneSlashParticleOptions::flat)
        ).apply(instance, ArcaneSlashParticleOptions::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ArcaneSlashParticleOptions> STREAM_CODEC =
        StreamCodec.composite(
            Vec3.STREAM_CODEC, ArcaneSlashParticleOptions::direction,
            ByteBufCodecs.FLOAT, ArcaneSlashParticleOptions::size,
            ByteBufCodecs.BOOL, ArcaneSlashParticleOptions::flat,
            ArcaneSlashParticleOptions::new
        );

    @Override
    public ParticleType<?> getType() {
        return ModParticles.ARCANE_SLASH;
    }
}
