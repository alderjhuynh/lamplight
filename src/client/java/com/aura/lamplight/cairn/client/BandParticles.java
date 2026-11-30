package com.aura.lamplight.cairn.client;

import com.aura.lamplight.cairn.Bands;
import com.aura.lamplight.cairn.CairnConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

public final class BandParticles {
	public static final class State {
		private int nextTick = -1;
		private int[] stamps = new int[0];
		private int cursor;
	}

	private static final SimpleParticleType[] RESOLVED = new SimpleParticleType[5];
	private static final boolean[] RESOLVED_DONE = new boolean[5];
	private static int budget;

	private BandParticles() {
	}

	public static void resetBudget() {
		budget = CairnConfig.get().particleBudgetPerClientTick;
	}

	public static void tick(Mob mob, State state) {
		if (!Bands.hasBand(mob)) {
			return;
		}
		CairnConfig cfg = CairnConfig.get();
		int band = Bands.getBand(mob);
		int min = cfg.atInt(cfg.particleIntervalMin, band);
		int cap = cfg.atInt(cfg.particleMaxAlive, band);
		if (min <= 0 || cap <= 0) {
			return;
		}
		SimpleParticleType type = particleFor(band);
		if (type == null) {
			return;
		}
		int now = mob.tickCount;
		int max = cfg.atInt(cfg.particleIntervalMax, band);
		if (state.nextTick < 0) {
			state.nextTick = now + interval(mob, min, max);
			return;
		}
		if (now < state.nextTick) {
			return;
		}
		state.nextTick = now + interval(mob, min, max);

		Minecraft minecraft = Minecraft.getInstance();
		if (!mob.isAlive() || mob.isInvisible() || minecraft.player == null
				|| minecraft.player.distanceToSqr(mob) > cfg.particleMaxDistance * cfg.particleMaxDistance) {
			return;
		}
		if (state.stamps.length != cap) {
			state.stamps = new int[cap];
			java.util.Arrays.fill(state.stamps, Integer.MIN_VALUE);
			state.cursor = 0;
		}
		int alive = 0;
		for (int stamp : state.stamps) {
			if (stamp != Integer.MIN_VALUE && now - stamp < cfg.particleLifetimeTicks) {
				alive++;
			}
		}
		if (alive >= cap || budget <= 0) {
			return;
		}
		budget--;
		state.stamps[state.cursor] = now;
		state.cursor = (state.cursor + 1) % state.stamps.length;
		mob.level().addParticle(type, mob.getRandomX(0.8), mob.getRandomY(), mob.getRandomZ(0.8), 0.0, 0.02, 0.0);
	}

	private static int interval(Mob mob, int min, int max) {
		return min + (max > min ? mob.getRandom().nextInt(max - min + 1) : 0);
	}

	private static SimpleParticleType particleFor(int band) {
		int index = band - 1;
		if (!RESOLVED_DONE[index]) {
			RESOLVED_DONE[index] = true;
			String id = CairnConfig.get().particle[index];
			Identifier parsed = id.isBlank() ? null : Identifier.tryParse(id);
			ParticleType<?> type = parsed == null ? null : BuiltInRegistries.PARTICLE_TYPE.getOptional(parsed).orElse(null);
			RESOLVED[index] = type instanceof SimpleParticleType simple ? simple : null;
		}
		return RESOLVED[index];
	}
}
