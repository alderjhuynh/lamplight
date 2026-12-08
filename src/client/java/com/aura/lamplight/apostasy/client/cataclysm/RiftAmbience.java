package com.aura.lamplight.apostasy.client.cataclysm;

import com.aura.lamplight.apostasy.ApostasySounds;
import com.aura.lamplight.apostasy.cataclysm.CataclysmSnapshot;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

final class RiftAmbience {
	private static final float MIN_LOOP_VOLUME = 0.011F;
	private static final float MAX_LOOP_VOLUME = 0.081F;

	private static final int QUAKE_MIN_TICKS = 20 * 45;
	private static final int QUAKE_JITTER_TICKS = 20 * 31;

	private static final Random RANDOM = new Random();

	private static Loop loop;
	private static int quakeTicks = -1;

	private RiftAmbience() {
	}

	static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(RiftAmbience::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> stop(client));
	}

	private static void tick(Minecraft client) {
		ClientLevel level = ClientCataclysm.level();
		if (level == null || client.player == null) {
			stop(client);
			return;
		}
		CataclysmSnapshot snapshot = ClientCataclysm.snapshot(level);
		if (!snapshot.riftOpen()) {
			stop(client);
			return;
		}

		double time = ClientCataclysm.time(level, ClientCataclysm.partialTick());
		float openness = snapshot.riftOpenness(time);
		float growth = snapshot.riftGrowth(time);
		float target = openness * (MIN_LOOP_VOLUME + (MAX_LOOP_VOLUME - MIN_LOOP_VOLUME) * growth);
		if (loop == null || !client.getSoundManager().isActive(loop)) {
			if (loop != null) {
				client.getSoundManager().stop(loop);
			}
			loop = new Loop();
			client.getSoundManager().play(loop);
		}
		loop.setTarget(target);

		if (quakeTicks < 0) {
			quakeTicks = nextQuakeDelay();
		} else if (quakeTicks == 0) {
			playQuake(client);
			quakeTicks = nextQuakeDelay();
		} else {
			quakeTicks--;
		}
	}

	private static void playQuake(Minecraft client) {
		client.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(ApostasySounds.ABYSS_QUAKE, 1.0F, 0.7F));
	}

	private static int nextQuakeDelay() {
		return QUAKE_MIN_TICKS + RANDOM.nextInt(QUAKE_JITTER_TICKS);
	}

	private static void stop(Minecraft client) {
		if (loop != null) {
			client.getSoundManager().stop(loop);
			loop = null;
		}
		quakeTicks = -1;
	}

	private static final class Loop extends AbstractTickableSoundInstance {
		private float target;

		private Loop() {
			super(ApostasySounds.RIFT_AMBIENT2, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
			this.looping = true;
			this.delay = 0;
			this.volume = 0.0F;
			this.relative = true;
			this.attenuation = SoundInstance.Attenuation.NONE;
		}

		private void setTarget(float target) {
			this.target = target;
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}

		@Override
		public void tick() {
			this.volume = this.target;
		}
	}
}
