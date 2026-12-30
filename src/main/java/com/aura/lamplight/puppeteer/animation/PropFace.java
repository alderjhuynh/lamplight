package com.aura.lamplight.puppeteer.animation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;

public record PropFace(Direction direction, float u, float v, float w, float h) {

    public static final Codec<PropFace> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            Direction.CODEC.fieldOf("direction").forGetter(PropFace::direction),
            Codec.FLOAT.fieldOf("u").forGetter(PropFace::u),
            Codec.FLOAT.fieldOf("v").forGetter(PropFace::v),
            Codec.FLOAT.fieldOf("w").forGetter(PropFace::w),
            Codec.FLOAT.fieldOf("h").forGetter(PropFace::h)
        ).apply(instance, PropFace::new)
    );
}
