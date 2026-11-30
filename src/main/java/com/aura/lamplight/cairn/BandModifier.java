package com.aura.lamplight.cairn;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

@FunctionalInterface
public interface BandModifier {
	boolean applies(ServerLevel level, Mob mob);
}
