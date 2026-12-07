package com.aura.lamplight.apostasy.cataclysm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record CataclysmSnapshot(long sunExplodedAt, long riftOpenedAt, float riftYaw, float riftPitch) {
	public static final long NEVER = -1L;
	public static final CataclysmSnapshot NONE = new CataclysmSnapshot(NEVER, NEVER, 0.0F, 0.0F);

	public static final Codec<CataclysmSnapshot> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.LONG.optionalFieldOf("sun_exploded_at", NEVER).forGetter(CataclysmSnapshot::sunExplodedAt),
		Codec.LONG.optionalFieldOf("rift_opened_at", NEVER).forGetter(CataclysmSnapshot::riftOpenedAt),
		Codec.FLOAT.optionalFieldOf("rift_yaw", 0.0F).forGetter(CataclysmSnapshot::riftYaw),
		Codec.FLOAT.optionalFieldOf("rift_pitch", 0.0F).forGetter(CataclysmSnapshot::riftPitch)
	).apply(i, CataclysmSnapshot::new));

	public static final StreamCodec<ByteBuf, CataclysmSnapshot> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_LONG, CataclysmSnapshot::sunExplodedAt,
		ByteBufCodecs.VAR_LONG, CataclysmSnapshot::riftOpenedAt,
		ByteBufCodecs.FLOAT, CataclysmSnapshot::riftYaw,
		ByteBufCodecs.FLOAT, CataclysmSnapshot::riftPitch,
		CataclysmSnapshot::new
	);

	public boolean sunExploded() {
		return this.sunExplodedAt != NEVER;
	}

	public boolean riftOpen() {
		return this.riftOpenedAt != NEVER;
	}

	public float sunAge(double gameTime) {
		return this.sunExploded() ? (float) (gameTime - this.sunExplodedAt) : -1.0F;
	}

	public float riftAge(double gameTime) {
		return this.riftOpen() ? (float) (gameTime - this.riftOpenedAt) : -1.0F;
	}

	public float sunDeathAmount(long gameTime) {
		if (!this.sunExploded()) {
			return 0.0F;
		}
		float t = (gameTime - this.sunExplodedAt - CataclysmTiming.SUN_FADE_DELAY_TICKS) / (float) CataclysmTiming.SUN_FADE_TICKS;
		return smoothstep(t);
	}

	public float riftOpenness(double gameTime) {
		if (!this.riftOpen()) {
			return 0.0F;
		}
		return smoothstep((float) ((gameTime - this.riftOpenedAt) / CataclysmTiming.RIFT_OPEN_TICKS));
	}

	public float riftGrowth(double gameTime) {
		if (!this.riftOpen()) {
			return 0.0F;
		}
		float t = clamp01((float) ((gameTime - this.riftOpenedAt) / (double) CataclysmTiming.RIFT_GROWTH_TICKS));
		float inv = 1.0F - t;
		return 1.0F - inv * inv;
	}

	public float riftHalfAngleDeg(double gameTime) {
		float size = CataclysmTiming.RIFT_MIN_HALF_ANGLE_DEG
			+ (CataclysmTiming.RIFT_MAX_HALF_ANGLE_DEG - CataclysmTiming.RIFT_MIN_HALF_ANGLE_DEG) * this.riftGrowth(gameTime);
		return size * this.riftOpenness(gameTime);
	}

	public static float clamp01(float v) {
		return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
	}

	public static float smoothstep(float t) {
		t = clamp01(t);
		return t * t * (3.0F - 2.0F * t);
	}
}
