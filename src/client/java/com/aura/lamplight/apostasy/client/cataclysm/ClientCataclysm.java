package com.aura.lamplight.apostasy.client.cataclysm;

import com.aura.lamplight.apostasy.ApostasySounds;
import com.aura.lamplight.apostasy.cataclysm.Cataclysm;
import com.aura.lamplight.apostasy.cataclysm.CataclysmSnapshot;
import com.aura.lamplight.apostasy.cataclysm.CataclysmSyncPayload;
import com.aura.lamplight.apostasy.cataclysm.CataclysmTiming;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

public final class ClientCataclysm {
	private static final float FLASH_TICKS = 70.0F;

	private static CataclysmSnapshot last = CataclysmSnapshot.NONE;
	private static @Nullable ClientLevel lastLevel;

	private ClientCataclysm() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(CataclysmSyncPayload.TYPE, (payload, context) ->
			context.client().execute(() -> onSync(context.client(), payload.snapshot())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			last = CataclysmSnapshot.NONE;
			lastLevel = null;
			Cataclysm.setClientSnapshot(CataclysmSnapshot.NONE);
		});
		RiftAmbience.init();
	}

	private static void onSync(Minecraft client, CataclysmSnapshot next) {
		CataclysmSnapshot previous = last;
		ClientLevel level = client.level;
		boolean initialSync = level == null || level != lastLevel;
		last = next;
		lastLevel = level;
		Cataclysm.setClientSnapshot(next);
		if (level == null || client.player == null || initialSync || !Cataclysm.affects(level)) {
			return;
		}
		if (next.sunExploded() && !previous.sunExploded()) {
			play(client, ApostasySounds.SUN_EXPLODED, 1.0F, 1.0F);
		}
		if (next.riftOpen() && !previous.riftOpen()) {
			play(client, SoundEvents.ENDER_DRAGON_GROWL, 2.0F, 0.5F);
			play(client, SoundEvents.WITHER_SPAWN, 1.5F, 0.4F);
		}
	}

	private static void play(Minecraft client, SoundEvent event, float volume, float pitch) {
		client.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(event, pitch, volume));
	}

	public static @Nullable ClientLevel level() {
		ClientLevel level = Minecraft.getInstance().level;
		return level != null && level.dimension() == Level.OVERWORLD ? level : null;
	}

	public static CataclysmSnapshot snapshot(ClientLevel level) {
		return Cataclysm.snapshot(level);
	}

	public static double time(ClientLevel level, float partialTick) {
		return level.getGameTime() + (double) partialTick;
	}

	public static float partialTick() {
		Minecraft client = Minecraft.getInstance();
		return client.isPaused() ? 0.0F : client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
	}

	public static float blastProgress(CataclysmSnapshot snapshot, double time) {
		if (!snapshot.sunExploded()) {
			return -1.0F;
		}
		return Math.max(0.0F, snapshot.sunAge(time)) / CataclysmTiming.SUN_BLAST_TICKS;
	}

	public static float flash(CataclysmSnapshot snapshot, double time) {
		if (!snapshot.sunExploded()) {
			return 0.0F;
		}
		float age = snapshot.sunAge(time);
		if (age < 0.0F || age > FLASH_TICKS) {
			return 0.0F;
		}
		return (float) Math.exp(-age / 12.0F) * Math.min(1.0F, (age + 1.0F) / 3.0F);
	}

	public static float[] riftDirection(CataclysmSnapshot snapshot) {
		double yaw = Math.toRadians(snapshot.riftYaw());
		double pitch = Math.toRadians(snapshot.riftPitch());
		double cp = Math.cos(pitch);
		return new float[] {(float) (-Math.sin(yaw) * cp), (float) Math.sin(pitch), (float) (Math.cos(yaw) * cp)};
	}

	public static boolean cozyWorldEnded() {
		ClientLevel level = level();
		return level != null && Cataclysm.sunDeath(level) >= 1.0F;
	}
}
