package com.aura.lamplight.apostasy.blight;

import com.aura.lamplight.apostasy.cataclysm.Cataclysm;
import com.aura.lamplight.apostasy.cataclysm.CataclysmSnapshot;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

public final class Blighted {
	public interface Variant {
		Identifier id();
		EntityType<?> replaces();
		int weight();
	}

	private static final java.util.List<Variant> VARIANTS = java.util.List.of();

	private Blighted() {
	}

	public static boolean canSpawnNow(ServerLevel level) {
		CataclysmSnapshot snapshot = Cataclysm.snapshot(level);
		return Cataclysm.affects(level) && snapshot.riftOpen() && Cataclysm.dayFactor(level) < 0.5F;
	}

	public static Optional<Variant> roll(ServerLevel level, Mob mob, RandomSource random) {
		if (VARIANTS.isEmpty() || !canSpawnNow(level)) {
			return Optional.empty();
		}
		// TODO: fuckin, like, 8 billion different textures, modles, animations, sounds ughhh
		return Optional.empty();
	}
}
