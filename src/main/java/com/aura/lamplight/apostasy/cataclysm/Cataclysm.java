package com.aura.lamplight.apostasy.cataclysm;

import com.aura.lamplight.apostasy.Apostasy;
import com.aura.lamplight.apostasy.GodsBargain;
import com.aura.lamplight.apostasy.fx.ScreenShakePayload;
import com.aura.lamplight.apostasy.fx.ScreenShakes;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class Cataclysm {
	private static volatile CataclysmSnapshot serverSnapshot = CataclysmSnapshot.NONE;
	private static volatile CataclysmSnapshot clientSnapshot = CataclysmSnapshot.NONE;
	private static final Map<UUID, Integer> GRACE = new HashMap<>();

	private Cataclysm() {
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(CataclysmSyncPayload.TYPE, CataclysmSyncPayload.CODEC);
		ScreenShakes.initialize();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> serverSnapshot = CataclysmState.get(server).snapshot());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			serverSnapshot = CataclysmSnapshot.NONE;
			GRACE.clear();
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
			ServerPlayNetworking.send(handler.getPlayer(), new CataclysmSyncPayload(serverSnapshot)));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> GRACE.remove(handler.getPlayer().getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(Cataclysm::tick);
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> CataclysmCommand.register(dispatcher));
	}

	public static CataclysmSnapshot snapshot(Level level) {
		return level.isClientSide() ? clientSnapshot : serverSnapshot;
	}

	public static CataclysmSnapshot serverSnapshot() {
		return serverSnapshot;
	}

	public static void setClientSnapshot(CataclysmSnapshot snapshot) {
		clientSnapshot = snapshot;
	}

	public static boolean affects(Level level) {
		return level.dimension() == Level.OVERWORLD;
	}

	public static float sunDeath(Level level) {
		return affects(level) ? snapshot(level).sunDeathAmount(level.getGameTime()) : 0.0F;
	}

	public static boolean isSunDead(Level level) {
		return sunDeath(level) > 0.5F;
	}

	public static float dayFactor(Level level) {
		long t = Math.floorMod(level.getOverworldClockTime(), 24000L);
		if (t < 133L) {
			t += 24000L;
		}
		if (t <= 11867L) {
			return 1.0F;
		}
		if (t < 13670L) {
			return 1.0F - (t - 11867L) / 1803.0F;
		}
		if (t <= 22330L) {
			return 0.0F;
		}
		return (t - 22330L) / 1803.0F;
	}

	public static boolean halvesMonsterSpawns(ServerLevel level) {
		return isSunDead(level) && dayFactor(level) > 0.0F;
	}

	public static boolean explodeSun(MinecraftServer server) {
		if (serverSnapshot.sunExploded()) {
			return false;
		}
		ServerLevel overworld = server.overworld();
		commit(server, new CataclysmSnapshot(overworld.getGameTime(), CataclysmSnapshot.NEVER, 0.0F, 0.0F));
		ScreenShakes.broadcast(overworld, 1.6F, CataclysmTiming.SUN_BLAST_TICKS + 80, 11.0F, ScreenShakePayload.ENVELOPE_DECAY);
		Apostasy.LOGGER.info("The sun has exploded (game time {})", overworld.getGameTime());
		return true;
	}

	public static boolean openRift(MinecraftServer server) {
		if (serverSnapshot.riftOpen()) {
			return false;
		}
		ServerLevel overworld = server.overworld();
		long now = overworld.getGameTime();
		CataclysmSnapshot current = serverSnapshot;
		long sunAt = current.sunExploded() ? current.sunExplodedAt() : now - CataclysmTiming.SUN_BLAST_TICKS - CataclysmTiming.SUN_FADE_TICKS;
		float yaw = overworld.getRandom().nextFloat() * 360.0F;
		float pitch = 28.0F + overworld.getRandom().nextFloat() * 22.0F;
		commit(server, new CataclysmSnapshot(sunAt, now, yaw, pitch));
		ScreenShakes.broadcast(overworld, 1.3F, CataclysmTiming.RIFT_OPEN_TICKS + 60, 7.0F, ScreenShakePayload.ENVELOPE_SWELL);
		Apostasy.LOGGER.info("A rift has opened at yaw {} pitch {} (game time {})", yaw, pitch, now);
		return true;
	}

	public static void reset(MinecraftServer server) {
		GRACE.clear();
		commit(server, CataclysmSnapshot.NONE);
	}

	public static void setSunAge(MinecraftServer server, long ageTicks) {
		CataclysmSnapshot current = serverSnapshot;
		commit(server, new CataclysmSnapshot(server.overworld().getGameTime() - ageTicks, current.riftOpenedAt(), current.riftYaw(), current.riftPitch()));
	}

	public static void setRiftAge(MinecraftServer server, long ageTicks) {
		openRift(server);
		CataclysmSnapshot current = serverSnapshot;
		commit(server, new CataclysmSnapshot(current.sunExplodedAt(), server.overworld().getGameTime() - ageTicks, current.riftYaw(), current.riftPitch()));
	}

	private static void commit(MinecraftServer server, CataclysmSnapshot snapshot) {
		serverSnapshot = snapshot;
		CataclysmState.get(server).set(snapshot);
		CataclysmSyncPayload payload = new CataclysmSyncPayload(snapshot);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	private static void tick(MinecraftServer server) {
		CataclysmSnapshot snapshot = serverSnapshot;
		ServerLevel overworld = server.overworld();
		if (!snapshot.sunExploded()) {
			pollTrigger(server);
			return;
		}
		long now = overworld.getGameTime();
		if (!snapshot.riftOpen()) {
			if (now - snapshot.sunExplodedAt() >= CataclysmTiming.RIFT_DELAY_AFTER_SUN_TICKS) {
				openRift(server);
			}
			return;
		}
		if (overworld.getRandom().nextInt(CataclysmTiming.RIFT_TREMOR_INTERVAL_TICKS) == 0) {
			float growth = snapshot.riftGrowth(now);
			ScreenShakes.broadcast(overworld, 0.15F + 0.45F * growth, 60 + (int) (growth * 60.0F), 5.0F, ScreenShakePayload.ENVELOPE_SUSTAIN);
		}
	}

	private static void pollTrigger(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			boolean ready = player.isAlive() && player.level().dimension() == Level.OVERWORLD && GodsBargain.hasAccepted(player);
			if (!ready) {
				GRACE.remove(player.getUUID());
				continue;
			}
			if (GRACE.merge(player.getUUID(), 1, Integer::sum) >= CataclysmTiming.TRIGGER_GRACE_TICKS) {
				GRACE.clear();
				explodeSun(server);
				return;
			}
		}
	}
}
