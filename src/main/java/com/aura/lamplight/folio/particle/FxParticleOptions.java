package com.aura.lamplight.folio.particle;

import com.aura.lamplight.folio.fx.FxKind;
import com.aura.lamplight.folio.fx.FxSprite;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

public record FxParticleOptions(
    int kind,
    int sprite,
    boolean additive,
    int argb,
    float size,
    int life,
    Vec3 vec,
    float param
) implements ParticleOptions {

    public static final MapCodec<FxParticleOptions> CODEC =
        RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.fieldOf("kind").forGetter(FxParticleOptions::kind),
            Codec.INT.fieldOf("sprite").forGetter(FxParticleOptions::sprite),
            Codec.BOOL.fieldOf("additive").forGetter(FxParticleOptions::additive),
            Codec.INT.fieldOf("argb").forGetter(FxParticleOptions::argb),
            Codec.FLOAT.fieldOf("size").forGetter(FxParticleOptions::size),
            Codec.INT.fieldOf("life").forGetter(FxParticleOptions::life),
            Vec3.CODEC.fieldOf("vec").forGetter(FxParticleOptions::vec),
            Codec.FLOAT.fieldOf("param").forGetter(FxParticleOptions::param)
        ).apply(instance, FxParticleOptions::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FxParticleOptions> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FxParticleOptions::kind,
            ByteBufCodecs.VAR_INT, FxParticleOptions::sprite,
            ByteBufCodecs.BOOL, FxParticleOptions::additive,
            ByteBufCodecs.INT, FxParticleOptions::argb,
            ByteBufCodecs.FLOAT, FxParticleOptions::size,
            ByteBufCodecs.VAR_INT, FxParticleOptions::life,
            Vec3.STREAM_CODEC, FxParticleOptions::vec,
            ByteBufCodecs.FLOAT, FxParticleOptions::param,
            FxParticleOptions::new
        );

    public FxParticleOptions(
        final FxKind kind,
        final FxSprite sprite,
        final boolean additive,
        final int argb,
        final float size,
        final int life,
        final Vec3 vec,
        final float param
    ) {
        this(kind.ordinal(), sprite.ordinal(), additive, argb, size, life, vec, param);
    }

    @Override
    public ParticleType<?> getType() {
        return ModParticles.FX;
    }
}
