package com.aura.lamplight.apostasy.client.fx;

import com.aura.lamplight.apostasy.fx.ScreenShakePayload;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public final class ScreenShake {
	private static final float MAX_YAW = 2.2F;
	private static final float MAX_PITCH = 1.8F;
	private static final float MAX_ROLL = 1.5F;
	private static final double MAX_SHIFT = 0.06;
	private static final float MAX_TOTAL_INTENSITY = 2.5F;

	public record Offset(float yaw, float pitch, float roll, double x, double y, double z) {
	}

	private static final class Active {
		final float intensity;
		final int duration;
		final float frequency;
		final int envelope;
		final float[] phase = new float[6];
		int age;

		Active(float intensity, int duration, float frequency, int envelope, Random random) {
			this.intensity = intensity;
			this.duration = duration;
			this.frequency = frequency;
			this.envelope = envelope;
			for (int i = 0; i < this.phase.length; i++) {
				this.phase[i] = random.nextFloat() * Mth.TWO_PI;
			}
		}
	}

	private static final List<Active> ACTIVE = new ArrayList<>();
	private static final Random RANDOM = new Random();

	private ScreenShake() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(ScreenShakePayload.TYPE, (payload, context) ->
			context.client().execute(() -> add(payload.intensity(), payload.durationTicks(), payload.frequency(), payload.envelope())));
		ClientTickEvents.END_CLIENT_TICK.register(ScreenShake::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ACTIVE.clear());
	}

	public static void add(float intensity, int durationTicks) {
		add(intensity, durationTicks, 9.0F, ScreenShakePayload.ENVELOPE_DECAY);
	}

	public static void add(float intensity, int durationTicks, float frequency, int envelope) {
		if (intensity > 0.0F && durationTicks > 0) {
			ACTIVE.add(new Active(intensity, durationTicks, frequency, envelope, RANDOM));
		}
	}

	public static void clear() {
		ACTIVE.clear();
	}

	private static void tick(Minecraft client) {
		if (client.isPaused()) {
			return;
		}
		Iterator<Active> it = ACTIVE.iterator();
		while (it.hasNext()) {
			Active shake = it.next();
			if (++shake.age >= shake.duration) {
				it.remove();
			}
		}
	}

	public static @Nullable Offset sample(float partialTick) {
		if (ACTIVE.isEmpty()) {
			return null;
		}
		Minecraft client = Minecraft.getInstance();
		float partial = client.isPaused() ? 0.0F : partialTick;
		float yaw = 0.0F;
		float pitch = 0.0F;
		float roll = 0.0F;
		double x = 0.0;
		double y = 0.0;
		double z = 0.0;
		float total = 0.0F;
		for (Active shake : ACTIVE) {
			float t = Mth.clamp((shake.age + partial) / shake.duration, 0.0F, 1.0F);
			float amount = shake.intensity * envelope(shake.envelope, t);
			total += amount;
			float seconds = (shake.age + partial) / 20.0F;
			float w = Mth.TWO_PI * shake.frequency * seconds;
			yaw += amount * MAX_YAW * wave(w, shake.phase[0], shake.phase[1]);
			pitch += amount * MAX_PITCH * wave(w, shake.phase[2], shake.phase[3]);
			roll += amount * MAX_ROLL * wave(w, shake.phase[4], shake.phase[5]);
			x += amount * MAX_SHIFT * wave(w * 1.3F, shake.phase[1], shake.phase[4]);
			y += amount * MAX_SHIFT * wave(w * 1.1F, shake.phase[3], shake.phase[0]);
			z += amount * MAX_SHIFT * wave(w * 0.9F, shake.phase[5], shake.phase[2]);
		}
		float scale = (float) Mth.clamp(client.options.screenEffectScale().get(), 0.0, 1.0);
		if (total > MAX_TOTAL_INTENSITY) {
			scale *= MAX_TOTAL_INTENSITY / total;
		}
		if (scale <= 0.0F) {
			return null;
		}
		return new Offset(yaw * scale, pitch * scale, roll * scale, x * scale, y * scale, z * scale);
	}

	private static float wave(float w, float phaseA, float phaseB) {
		return 0.6F * Mth.sin(w + phaseA) + 0.4F * Mth.sin(w * 1.7F + phaseB);
	}

	private static float envelope(int kind, float t) {
		return switch (kind) {
			case ScreenShakePayload.ENVELOPE_SWELL -> t < 0.33F ? t / 0.33F : (float) Math.pow((1.0F - t) / 0.67F, 1.5);
			case ScreenShakePayload.ENVELOPE_SUSTAIN -> Math.min(1.0F, Math.min(t / 0.1F, (1.0F - t) / 0.2F));
			default -> (1.0F - t) * (1.0F - t);
		};
	}
}
