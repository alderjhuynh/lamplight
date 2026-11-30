package com.aura.lamplight.cairn.ability;

import com.aura.lamplight.cairn.Bands;
import com.aura.lamplight.cairn.CairnConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.phys.Vec3;

public final class ZombieLunge {
	private ZombieLunge() {
	}

	public static int tryLunge(Zombie zombie) {
		LivingEntity target = zombie.getTarget();
		if (target == null || !target.isAlive() || !Bands.hasBand(zombie)) {
			return 0;
		}
		int band = Bands.getBand(zombie);
		if (!BandAbilities.active(band)) {
			return 0;
		}
		CairnConfig cfg = CairnConfig.get();
		if (!zombie.onGround() || zombie.isBaby() || zombie.isInWater() || zombie.isPassenger()) {
			return 0;
		}
		double dx = target.getX() - zombie.getX();
		double dz = target.getZ() - zombie.getZ();
		double distance = Math.sqrt(dx * dx + dz * dz);
		if (distance < cfg.zombieLungeMinRange || distance > cfg.zombieLungeMaxRange
				|| Math.abs(target.getY() - zombie.getY()) > cfg.zombieLungeMaxHeightDiff
				|| !zombie.hasLineOfSight(target)) {
			return 0;
		}
		double speed = cfg.at(cfg.zombieLungeSpeed, band);
		Vec3 motion = zombie.getDeltaMovement();
		zombie.setDeltaMovement(dx / distance * speed, Math.max(motion.y, cfg.zombieLungeHop), dz / distance * speed);
		zombie.playAmbientSound();
		return cfg.atInt(cfg.zombieLungeCooldownTicks, band);
	}
}
