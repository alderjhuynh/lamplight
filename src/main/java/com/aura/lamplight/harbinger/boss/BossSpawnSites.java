package com.aura.lamplight.harbinger.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BossSpawnSites {
	private static final int ATTEMPTS = 40;

	private BossSpawnSites() {
	}

	public static Vec3 findSurfaceSite(ServerLevel level, BlockPos center, EntityDimensions dimensions, int minDistance, int maxDistance) {
		RandomSource random = level.getRandom();
		for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double distance = Mth.lerp(random.nextDouble(), minDistance, maxDistance);
			int x = center.getX() + Mth.floor(Math.cos(angle) * distance);
			int z = center.getZ() + Mth.floor(Math.sin(angle) * distance);
			Vec3 site = surfaceAt(level, x, z);
			if (site != null && hasRoom(level, site, dimensions)) {
				return site;
			}
		}
		Vec3 fallback = surfaceAt(level, center.getX(), center.getZ());
		return fallback != null ? fallback : Vec3.atBottomCenterOf(center);
	}

	private static Vec3 surfaceAt(ServerLevel level, int x, int z) {
		if (!level.hasChunkAt(new BlockPos(x, level.getMinY(), z))) {
			return null;
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		BlockPos ground = new BlockPos(x, y - 1, z);
		BlockState state = level.getBlockState(ground);
		if (!state.isFaceSturdy(level, ground, Direction.UP) || !level.getFluidState(ground).isEmpty()) {
			return null;
		}
		return new Vec3(x + 0.5, y, z + 0.5);
	}

	private static boolean hasRoom(ServerLevel level, Vec3 site, EntityDimensions dimensions) {
		AABB box = dimensions.makeBoundingBox(site).deflate(0.25, 0.0, 0.25).move(0.0, 1.0, 0.0);
		return level.noCollision(box) && !level.containsAnyLiquid(box);
	}
}
