package com.aura.lamplight.safeguard;

import com.aura.lamplight.Lamplight;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;

// temp diagnostic for the FUCKING THOUSANDS OF GLOW INK SACS THAT CAUSE THE ONLY SOURCE OF LAG IN THE GAME
public final class InkTracer {
	private static final Map<String, Integer> ORIGINS = new HashMap<>();
	private static int added;

	private InkTracer() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 != 0) {
				return;
			}
			for (ServerLevel level : server.getAllLevels()) {
				String census = census(level.getAllEntities());
				if (census != null) {
					Lamplight.LOGGER.warn("[InkTracer] SERVER {} {}", level.dimension().identifier(), census);
				}
			}
		});
	}

	public static void onAdded(Object entity, boolean loaded) {
		if (!(entity instanceof ItemEntity item) || !item.getItem().is(Items.GLOW_INK_SAC)) {
			return;
		}
		added++;
		StringBuilder trace = new StringBuilder();
		for (StackTraceElement frame : new Throwable().getStackTrace()) {
			trace.append("\n    at ").append(frame);
		}
		String origin = (loaded ? "LOADED FROM SAVE" : "NEWLY ADDED") + trace;
		int fromHere = ORIGINS.merge(origin, 1, Integer::sum);
		if (fromHere == 1) {
			Lamplight.LOGGER.warn("[InkTracer] new origin, sac #{} pos={} count={} age={} components={} {}",
				added, item.blockPosition().toShortString(), item.getItem().getCount(), item.getAge(),
				item.getItem().getComponentsPatch(), origin);
		}
		if (added % 100 == 0) {
			Lamplight.LOGGER.warn("[InkTracer] {} sac entities added so far; latest pos={}; this origin={} : {}",
				added, item.blockPosition().toShortString(), fromHere, origin);
		}
	}

	public static String census(Iterable<? extends Entity> entities) {
		int total = 0;
		int items = 0;
		int sacs = 0;
		Map<ChunkPos, Integer> perChunk = new HashMap<>();
		for (Entity entity : entities) {
			total++;
			if (entity instanceof ItemEntity item) {
				items++;
				if (item.getItem().is(Items.GLOW_INK_SAC)) {
					sacs++;
					perChunk.merge(item.chunkPosition(), 1, Integer::sum);
				}
			}
		}
		if (sacs == 0 && total < 1000) {
			return null;
		}
		int worst = perChunk.values().stream().mapToInt(Integer::intValue).max().orElse(0);
		return "entities=" + total + " items=" + items + " glowSacEntities=" + sacs
			+ " sacChunks=" + perChunk.size() + " maxSacsInOneChunk=" + worst;
	}
}
