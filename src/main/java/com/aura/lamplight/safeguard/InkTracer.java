package com.aura.lamplight.safeguard;

import com.aura.lamplight.Lamplight;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;

public final class InkTracer {
	private static final int FIRST_REPORT = 500;
	private static final int REPORT_EVERY = 1000;
	private static final Map<String, Integer> ADDED = new ConcurrentHashMap<>();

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

	private static String key(Entity entity) {
		if (entity instanceof ItemEntity item && !item.getItem().isEmpty()) {
			return "item:" + BuiltInRegistries.ITEM.getKey(item.getItem().getItem());
		}
		return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
	}

	public static void onAdded(String side, Object added) {
		if (!(added instanceof Entity entity)) {
			return;
		}
		String key = key(entity);
		int count = ADDED.merge(side + " " + key, 1, Integer::sum);
		if (count != FIRST_REPORT && count % REPORT_EVERY != 0) {
			return;
		}
		StringBuilder trace = new StringBuilder();
		for (StackTraceElement frame : new Throwable().getStackTrace()) {
			trace.append("\n    at ").append(frame);
		}
		Lamplight.LOGGER.warn("[InkTracer] {} add #{} of {} pos={}{}",
			side, count, key, entity.blockPosition().toShortString(), trace);
	}

	public static String census(Iterable<? extends Entity> entities) {
		int total = 0;
		Map<String, Integer> types = new HashMap<>();
		for (Entity entity : entities) {
			total++;
			types.merge(key(entity), 1, Integer::sum);
		}
		if (total < 1000) {
			return null;
		}
		return "entities=" + total + " top: " + types.entrySet().stream()
			.sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
			.limit(8)
			.map(e -> e.getKey() + "=" + e.getValue())
			.collect(Collectors.joining(", "));
	}
}
