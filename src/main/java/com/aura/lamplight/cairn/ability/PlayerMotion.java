package com.aura.lamplight.cairn.ability;

import com.aura.lamplight.cairn.CairnConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerMotion {
	private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
	private static final Map<UUID, Vec3> VELOCITY = new HashMap<>();

	private PlayerMotion() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			CairnConfig cfg = CairnConfig.get();
			double maxSq = cfg.playerMotionMaxSpeed * cfg.playerMotionMaxSpeed;
			double blend = cfg.playerMotionSmoothing;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Vec3 pos = player.position();
				Vec3 last = LAST_POS.put(player.getUUID(), pos);
				if (last == null) {
					continue;
				}
				Vec3 delta = pos.subtract(last);
				if (delta.lengthSqr() > maxSq) {
					delta = Vec3.ZERO;
				}
				Vec3 previous = VELOCITY.getOrDefault(player.getUUID(), Vec3.ZERO);
				VELOCITY.put(player.getUUID(), previous.scale(1.0 - blend).add(delta.scale(blend)));
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			LAST_POS.remove(handler.player.getUUID());
			VELOCITY.remove(handler.player.getUUID());
		});
	}

	public static Vec3 velocity(LivingEntity entity) {
		if (entity instanceof ServerPlayer player) {
			return VELOCITY.getOrDefault(player.getUUID(), Vec3.ZERO);
		}
		return entity.getDeltaMovement();
	}
}
