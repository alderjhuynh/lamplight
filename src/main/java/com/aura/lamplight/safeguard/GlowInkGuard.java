package com.aura.lamplight.safeguard;

import com.aura.lamplight.Lamplight;
import com.aura.lamplight.nullbloom.NullbloomDimension;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.squid.GlowSquid;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;

@SuppressWarnings ("all")
public final class GlowInkGuard {
	private static final int SWEEP_INTERVAL_TICKS = 20;

	private static final int NATURAL_SPAWN_NEARBY_MAX = 16;
	private static final double NATURAL_SPAWN_RADIUS_XZ = 48.0;
	private static final double NATURAL_SPAWN_RADIUS_Y = 32.0;

	private static final int MAX_SQUIDS_PER_CHUNK = 24;

	private static final int SAC_ENTITIES_SOFT_LIMIT = 16;
	private static final int SAC_ENTITIES_HARD_LIMIT = 32;

	private static final int DEATHS_PER_WINDOW = 16;
	private static final int DEATH_WINDOW_TICKS = 200;

	private static final int LOG_COOLDOWN_TICKS = 1200;

	private record ChunkKey(ResourceKey<Level> dimension, ChunkPos pos) {
	}

	private static final class DeathWindow {
		long startTick;
		int deaths;
		int suppressed;
		final Map<String, Integer> byDamageType = new HashMap<>();
	}

	private static final Map<ChunkKey, DeathWindow> DEATHS = new HashMap<>();
	private static final Map<ChunkKey, Long> LAST_LOG = new HashMap<>();

	private GlowInkGuard() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(GlowInkGuard::tick);
	}

	public static boolean allowNaturalSpawn(ServerLevelAccessor accessor, BlockPos pos) {
		ServerLevel level = accessor.getLevel();
		AABB box = new AABB(pos).inflate(NATURAL_SPAWN_RADIUS_XZ, NATURAL_SPAWN_RADIUS_Y, NATURAL_SPAWN_RADIUS_XZ);
		int nearby = level.getEntitiesOfClass(GlowSquid.class, box).size();
		if (nearby >= NATURAL_SPAWN_NEARBY_MAX) {
			logRateLimited(level, ChunkPos.containing(pos), () -> "refused natural glow squid spawn at " + pos.toShortString()
				+ ": " + nearby + " glow squids already within " + (int) NATURAL_SPAWN_RADIUS_XZ + " blocks");
			return false;
		}
		return true;
	}

	public static boolean allowSquidDeathLoot(GlowSquid squid, ServerLevel level, DamageSource source) {
		if (source.getEntity() instanceof Player || source.getDirectEntity() instanceof Player) {
			return true;
		}
		ChunkKey key = new ChunkKey(level.dimension(), squid.chunkPosition());
		long now = level.getGameTime();
		DeathWindow window = DEATHS.get(key);
		if (window == null || now < window.startTick || now - window.startTick >= DEATH_WINDOW_TICKS) {
			window = new DeathWindow();
			window.startTick = now;
			DEATHS.put(key, window);
		}
		window.deaths++;
		window.byDamageType.merge(source.type().msgId(), 1, Integer::sum);
		if (window.deaths <= DEATHS_PER_WINDOW) {
			return true;
		}
		window.suppressed++;
		DeathWindow snapshot = window;
		logRateLimited(level, key.pos(), () -> "glow squid deaths over budget in chunk " + key.pos()
			+ "; loot suppressed. deaths=" + snapshot.deaths + " in <=" + DEATH_WINDOW_TICKS + " ticks, byDamageType="
			+ snapshot.byDamageType + ", sample squid: pos=" + squid.blockPosition().toShortString()
			+ " tickCount=" + squid.tickCount + " inWater=" + squid.isInWater() + " air=" + squid.getAirSupply()
			+ " biome=" + biomeName(level, squid.blockPosition()));
		return false;
	}

	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % SWEEP_INTERVAL_TICKS != 0) {
			return;
		}
		for (ServerLevel level : server.getAllLevels()) {
			try {
				sweep(level);
			} catch (RuntimeException e) {
				Lamplight.LOGGER.error("GlowInkGuard sweep failed in {}", level.dimension().identifier(), e);
			}
		}
	}

	private static void sweep(ServerLevel level) {
		Map<ChunkPos, List<GlowSquid>> squidsByChunk = null;
		Map<ChunkPos, List<ItemEntity>> sacsByChunk = null;
		ItemStack plainSac = null;

		for (Entity entity : level.getAllEntities()) {
			if (entity.isRemoved()) {
				continue;
			}
			if (entity instanceof GlowSquid squid) {
				if (squidsByChunk == null) {
					squidsByChunk = new HashMap<>();
				}
				squidsByChunk.computeIfAbsent(squid.chunkPosition(), k -> new ArrayList<>()).add(squid);
			} else if (entity instanceof ItemEntity item && item.getItem().is(Items.GLOW_INK_SAC)) {
				if (plainSac == null) {
					plainSac = new ItemStack(Items.GLOW_INK_SAC);
				}
				if (!ItemStack.isSameItemSameComponents(item.getItem(), plainSac) || NullbloomDimension.privateOwner(item) != null) {
					continue;
				}
				if (sacsByChunk == null) {
					sacsByChunk = new HashMap<>();
				}
				sacsByChunk.computeIfAbsent(item.chunkPosition(), k -> new ArrayList<>()).add(item);
			}
		}

		if (squidsByChunk != null) {
			for (Map.Entry<ChunkPos, List<GlowSquid>> e : squidsByChunk.entrySet()) {
				cullSquids(level, e.getKey(), e.getValue());
			}
		}
		if (sacsByChunk != null) {
			for (Map.Entry<ChunkPos, List<ItemEntity>> e : sacsByChunk.entrySet()) {
				governSacs(level, e.getKey(), e.getValue());
			}
		}
		prune(level);
	}

	private static boolean isProtected(GlowSquid squid) {
		return squid.hasCustomName() || squid.isLeashed() || squid.isPassenger() || squid.isVehicle()
			|| ((Mob) squid).isPersistenceRequired();
	}

	private static void cullSquids(ServerLevel level, ChunkPos chunk, List<GlowSquid> squids) {
		int excess = squids.size() - MAX_SQUIDS_PER_CHUNK;
		if (excess <= 0) {
			return;
		}
		List<GlowSquid> candidates = new ArrayList<>();
		for (GlowSquid squid : squids) {
			if (!isProtected(squid)) {
				candidates.add(squid);
			}
		}
		candidates.sort(Comparator.comparingInt((GlowSquid s) -> s.tickCount));
		int removed = 0;
		for (GlowSquid squid : candidates) {
			if (removed >= excess) {
				break;
			}
			squid.discard();
			removed++;
		}
		if (removed > 0) {
			int total = squids.size();
			int culled = removed;
			ChunkKey key = new ChunkKey(level.dimension(), chunk);
			logRateLimited(level, key.pos(), () -> "culled " + culled + " glow squids in chunk " + chunk + " (had " + total
				+ ", limit " + MAX_SQUIDS_PER_CHUNK + ") biome=" + biomeName(level, squids.get(0).blockPosition()));
		}
	}

	private static void governSacs(ServerLevel level, ChunkPos chunk, List<ItemEntity> sacs) {
		if (sacs.size() <= SAC_ENTITIES_SOFT_LIMIT) {
			return;
		}
		int entitiesBefore = sacs.size();
		long sum = 0;
		int youngest = Integer.MAX_VALUE;
		for (ItemEntity sac : sacs) {
			sum += sac.getItem().getCount();
			youngest = Math.min(youngest, sac.getAge());
		}
		final long total = sum;
		final int minAge = youngest;
		int maxStack = new ItemStack(Items.GLOW_INK_SAC).getMaxStackSize();

		sacs.sort(Comparator.comparingInt(ItemEntity::getAge));
		long stacksNeeded = (total + maxStack - 1) / maxStack;
		long keep = Math.min(stacksNeeded, SAC_ENTITIES_HARD_LIMIT);

		long remaining = total;
		for (int i = 0; i < sacs.size(); i++) {
			ItemEntity sac = sacs.get(i);
			if (i < keep) {
				int count = (int) Math.min(maxStack, remaining);
				sac.setItem(sac.getItem().copyWithCount(count));
				remaining -= count;
			} else {
				sac.discard();
			}
		}
		final long lost = remaining;
		final int kept = (int) keep;

		ChunkKey key = new ChunkKey(level.dimension(), chunk);
		Entity first = sacs.get(0);
		logRateLimited(level, key.pos(), () -> "glow ink sac pile in chunk " + chunk + ": " + entitiesBefore
			+ " entities / " + total + " sacs -> " + kept + " entities" + (lost > 0 ? ", DELETED " + lost + " sacs (hard limit)" : "")
			+ ". youngestAge=" + (minAge) + " ticks, sample pos=" + first.blockPosition().toShortString()
			+ " biome=" + biomeName(level, first.blockPosition()));
	}

	private static void prune(ServerLevel level) {
		long now = level.getGameTime();
		ResourceKey<Level> dim = level.dimension();
		for (Iterator<Map.Entry<ChunkKey, DeathWindow>> it = DEATHS.entrySet().iterator(); it.hasNext();) {
			Map.Entry<ChunkKey, DeathWindow> e = it.next();
			if (e.getKey().dimension().equals(dim) && (now < e.getValue().startTick || now - e.getValue().startTick >= DEATH_WINDOW_TICKS * 2L)) {
				it.remove();
			}
		}
		LAST_LOG.entrySet().removeIf(e -> e.getKey().dimension().equals(dim) && (now < e.getValue() || now - e.getValue() >= LOG_COOLDOWN_TICKS * 4L));
	}

	private static String biomeName(ServerLevel level, BlockPos pos) {
		return level.getBiome(pos).unwrapKey().map(k -> k.identifier().toString()).orElse("unknown");
	}

	private static void logRateLimited(ServerLevel level, ChunkPos chunk, java.util.function.Supplier<String> message) {
		ChunkKey key = new ChunkKey(level.dimension(), chunk);
		long now = level.getGameTime();
		Long last = LAST_LOG.get(key);
		if (last != null && now >= last && now - last < LOG_COOLDOWN_TICKS) {
			return;
		}
		LAST_LOG.put(key, now);
		Lamplight.LOGGER.warn("[GlowInkGuard] {} {}", level.dimension().identifier(), message.get());
	}
}
