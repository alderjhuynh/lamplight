package com.aura.lamplight.puppeteer.animation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

public record PropCube(Vector3 min, Vector3 size, float inflate, boolean mirror, List<PropFace> faces) {

    public static final Codec<PropCube> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            Vector3.CODEC.fieldOf("min").forGetter(PropCube::min),
            Vector3.CODEC.fieldOf("size").forGetter(PropCube::size),
            Codec.FLOAT.fieldOf("inflate").forGetter(PropCube::inflate),
            Codec.BOOL.fieldOf("mirror").forGetter(PropCube::mirror),
            PropFace.CODEC.listOf().fieldOf("faces").forGetter(PropCube::faces)
        ).apply(instance, PropCube::new)
    );
}
