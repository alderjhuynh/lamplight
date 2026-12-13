package com.aura.lamplight.harbinger.boss;

import com.aura.lamplight.harbinger.omen.BossOmenData;
import com.aura.lamplight.harbinger.omen.HarbingerEffects;
import com.aura.lamplight.harbinger.registry.HarbingerTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class BossGate {
	public static final double GATE_RADIUS = 128.0;

	private BossGate() {
	}

	public static boolean isActiveBoss(Entity entity) {
		if (!entity.isAlive()) {
			return false;
		}
		if (entity instanceof HarbingerBoss boss) {
			return boss.isBossActive();
		}
		return entity.getType().builtInRegistryHolder().is(HarbingerTags.BOSSES);
	}

	public static @Nullable Entity findNearbyBoss(ServerLevel level, Vec3 center) {
		AABB area = new AABB(center, center).inflate(GATE_RADIUS);
		List<Entity> candidates = level.getEntities((Entity) null, area, BossGate::isActiveBoss);
		Entity nearest = null;
		double nearestDistance = GATE_RADIUS * GATE_RADIUS;
		for (Entity candidate : candidates) {
			double distance = candidate.position().distanceToSqr(center);
			if (distance <= nearestDistance) {
				nearest = candidate;
				nearestDistance = distance;
			}
		}
		return nearest;
	}

	public static boolean hasPendingOmenNearby(ServerLevel level, Vec3 center, @Nullable ServerPlayer except) {
		BlockPos centerPos = BlockPos.containing(center);
		for (ServerPlayer other : level.players()) {
			if (other == except || !other.hasEffect(HarbingerEffects.BOSS_OMEN)) {
				continue;
			}
			BossOmenData data = other.getAttached(BossOmenData.ATTACHMENT);
			if (data != null && data.pos().closerThan(centerPos, GATE_RADIUS)) {
				return true;
			}
		}
		return false;
	}

	public static boolean isBlocked(ServerLevel level, Vec3 center, @Nullable ServerPlayer asker) {
		return findNearbyBoss(level, center) != null || hasPendingOmenNearby(level, center, asker);
	}
}
