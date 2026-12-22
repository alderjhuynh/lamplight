package com.aura.lamplight.folio.spell;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

public record AimRay(Vec3 origin, Vec3 direction) {
    public static final StreamCodec<ByteBuf, AimRay> CODEC = StreamCodec.composite(
        Vec3.STREAM_CODEC, AimRay::origin,
        Vec3.STREAM_CODEC, AimRay::direction,
        AimRay::new);

    public AimRay {
        direction = direction.normalize();
    }
}
