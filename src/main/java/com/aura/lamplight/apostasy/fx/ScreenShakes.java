package com.aura.lamplight.apostasy.fx;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class ScreenShakes {
	public static final float DEFAULT_FREQUENCY = 9.0F;

	private ScreenShakes() {
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(ScreenShakePayload.TYPE, ScreenShakePayload.CODEC);
	}

	public static void send(ServerPlayer player, float intensity, int durationTicks) {
		send(player, intensity, durationTicks, DEFAULT_FREQUENCY, ScreenShakePayload.ENVELOPE_DECAY);
	}

	public static void send(ServerPlayer player, float intensity, int durationTicks, float frequency, int envelope) {
		if (intensity <= 0.0F || durationTicks <= 0) {
			return;
		}
		ServerPlayNetworking.send(player, new ScreenShakePayload(intensity, durationTicks, frequency, envelope));
	}

	public static void broadcast(ServerLevel level, float intensity, int durationTicks) {
		broadcast(level, intensity, durationTicks, DEFAULT_FREQUENCY, ScreenShakePayload.ENVELOPE_DECAY);
	}

	public static void broadcast(ServerLevel level, float intensity, int durationTicks, float frequency, int envelope) {
		for (ServerPlayer player : level.players()) {
			send(player, intensity, durationTicks, frequency, envelope);
		}
	}

	public static void near(ServerLevel level, Vec3 origin, double radius, float intensity, int durationTicks) {
		for (ServerPlayer player : level.players()) {
			double distance = player.position().distanceTo(origin);
			if (distance < radius) {
				send(player, intensity * (float) (1.0 - distance / radius), durationTicks);
			}
		}
	}
}
