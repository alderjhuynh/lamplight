package com.aura.lamplight.cairn;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.LevelData;

public final class BandResolver {
	private BandResolver() {
	}

	public static int resolve(ServerLevel level, Mob mob) {
		CairnConfig cfg = CairnConfig.get();
		double distance = ringDistance(level, mob.getX(), mob.getZ());
		boolean inBubble = inSpawnBubble(level, mob.getX(), mob.getZ());
		int hits = BandModifiers.countHits(level, mob, cfg.modifierCap);
		return BandMath.finalBand(distance, cfg.ringEdges, inBubble, hits, cfg.modifierCap);
	}

	public static double ringDistance(ServerLevel level, double x, double z) {
		CairnConfig cfg = CairnConfig.get();
		BlockPos spawn = level.getRespawnData().pos();
		double scale = cfg.scaleRingsByDimension ? level.dimensionType().coordinateScale() : 1.0;
		double dx = x * scale - (spawn.getX() + 0.5);
		double dz = z * scale - (spawn.getZ() + 0.5);
		return Math.sqrt(dx * dx + dz * dz);
	}

	public static boolean inSpawnBubble(ServerLevel level, double x, double z) {
		double radius = CairnConfig.get().spawnBubbleRadius;
		if (radius <= 0.0) {
			return false;
		}
		double nearestSq = Double.POSITIVE_INFINITY;
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
			BlockPos spawn = spawnpointIn(level, player);
			if (spawn == null) {
				continue;
			}
			double dx = x - (spawn.getX() + 0.5);
			double dz = z - (spawn.getZ() + 0.5);
			nearestSq = Math.min(nearestSq, dx * dx + dz * dz);
		}
		return nearestSq <= radius * radius;
	}

	private static BlockPos spawnpointIn(ServerLevel level, ServerPlayer player) {
		ServerPlayer.RespawnConfig respawn = player.getRespawnConfig();
		LevelData.RespawnData data = respawn != null ? respawn.respawnData() : level.getRespawnData();
		return data.dimension().equals(level.dimension()) ? data.pos() : null;
	}
}
