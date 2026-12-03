package com.aura.lamplight.folio.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record GalefistParticleOptions(float yaw, float pitch) implements ParticleOptions {

    public static final MapCodec<GalefistParticleOptions> CODEC =
        RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.FLOAT.fieldOf("yaw").forGetter(GalefistParticleOptions::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(GalefistParticleOptions::pitch)
        ).apply(instance, GalefistParticleOptions::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, GalefistParticleOptions> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.FLOAT, GalefistParticleOptions::yaw,
            ByteBufCodecs.FLOAT, GalefistParticleOptions::pitch,
            GalefistParticleOptions::new
        );

    @Override
    public ParticleType<?> getType() {
        return ModParticles.GALEFIST;
    }
}
