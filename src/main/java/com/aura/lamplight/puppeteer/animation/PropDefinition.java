package com.aura.lamplight.puppeteer.animation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

public record PropDefinition(
    String name,
    String parent,
    BodyPart anchor,
    Vector3 pivot,
    Identifier texture,
    Optional<Identifier> emissiveTexture,
    Vector3 textureSize,
    List<PropCube> cubes,
    List<Keyframe> keyframes,
    List<Keyframe> scaleKeyframes
) {

    public static final Codec<PropDefinition> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(PropDefinition::name),
            Codec.STRING.optionalFieldOf("parent", "").forGetter(PropDefinition::parent),
            BodyPart.CODEC.fieldOf("anchor").forGetter(PropDefinition::anchor),
            Vector3.CODEC.fieldOf("pivot").forGetter(PropDefinition::pivot),
            Identifier.CODEC.fieldOf("texture").forGetter(PropDefinition::texture),
            Identifier.CODEC.optionalFieldOf("emissive_texture").forGetter(PropDefinition::emissiveTexture),
            Vector3.CODEC.fieldOf("texture_size").forGetter(PropDefinition::textureSize),
            PropCube.CODEC.listOf().fieldOf("cubes").forGetter(PropDefinition::cubes),
            Keyframe.CODEC.listOf().fieldOf("keyframes").forGetter(PropDefinition::keyframes),
            Keyframe.CODEC.listOf().optionalFieldOf("scale_keyframes", List.of()).forGetter(PropDefinition::scaleKeyframes)
        ).apply(instance, PropDefinition::new)
    );
}
