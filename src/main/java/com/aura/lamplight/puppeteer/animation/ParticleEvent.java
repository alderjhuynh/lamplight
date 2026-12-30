package com.aura.lamplight.puppeteer.animation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

public record ParticleEvent(
    float tick,
    BodyPart part,
    Identifier particle,
    int count,
    Vector3 offset,
    Vector3 direction,
    float speed,
    Vector3 spread
) {

    public static final Codec<ParticleEvent> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            Codec.FLOAT.fieldOf("tick").forGetter(ParticleEvent::tick),
            BodyPart.CODEC.fieldOf("part").forGetter(ParticleEvent::part),
            Identifier.CODEC.fieldOf("particle").forGetter(ParticleEvent::particle),
            Codec.INT.fieldOf("count").forGetter(ParticleEvent::count),
            Vector3.CODEC.fieldOf("offset").forGetter(ParticleEvent::offset),
            Vector3.CODEC.fieldOf("direction").forGetter(ParticleEvent::direction),
            Codec.FLOAT.fieldOf("speed").forGetter(ParticleEvent::speed),
            Vector3.CODEC.fieldOf("spread").forGetter(ParticleEvent::spread)
        ).apply(instance, ParticleEvent::new)
    );
}
