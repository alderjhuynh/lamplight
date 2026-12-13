package com.aura.lamplight.harbinger.boss;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

public interface HarbingerBoss {
	Identifier bossId();

	default boolean isBossActive() {
		return !(this instanceof Entity entity) || entity.isAlive();
	}
}
