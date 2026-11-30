package com.aura.lamplight.cairn;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class BandHealthBars {
	private static final class Tracked {
		final ServerPlayer owner;
		final ServerBossEvent bar;
		Mob mob;
		long expiresAt;

		Tracked(ServerPlayer owner, ServerBossEvent bar) {
			this.owner = owner;
			this.bar = bar;
		}
	}

	private static final Map<UUID, Tracked> TRACKED = new HashMap<>();

	private BandHealthBars() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register(BandHealthBars::afterDamage);
		ServerTickEvents.END_SERVER_TICK.register(BandHealthBars::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> remove(handler.player.getUUID()));
	}

	private static void afterDamage(LivingEntity entity, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
		if (damageTaken <= 0.0F || !(entity instanceof Mob mob) || !Bands.hasBand(mob)) {
			return;
		}
		if (source.getEntity() instanceof ServerPlayer player) {
			show(player, mob);
		}
	}

	private static void show(ServerPlayer player, Mob mob) {
		Tracked tracked = TRACKED.get(player.getUUID());
		if (tracked == null) {
			ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), mob.getDisplayName(),
				BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
			bar.addPlayer(player);
			tracked = new Tracked(player, bar);
			TRACKED.put(player.getUUID(), tracked);
		}
		tracked.mob = mob;
		tracked.expiresAt = player.level().getServer().getTickCount() + CairnConfig.get().healthBarTicks;
		refresh(tracked);
	}

	private static void tick(MinecraftServer server) {
		if (TRACKED.isEmpty()) {
			return;
		}
		long now = server.getTickCount();
		Iterator<Map.Entry<UUID, Tracked>> it = TRACKED.entrySet().iterator();
		while (it.hasNext()) {
			Tracked tracked = it.next().getValue();
			boolean playerGone = server.getPlayerList().getPlayer(tracked.owner.getUUID()) != tracked.owner;
			if (playerGone || now >= tracked.expiresAt || !tracked.mob.isAlive()) {
				tracked.bar.removeAllPlayers();
				it.remove();
			} else {
				refresh(tracked);
			}
		}
	}

	private static void refresh(Tracked tracked) {
		Mob mob = tracked.mob;
		float max = mob.getMaxHealth();
		tracked.bar.setProgress(max <= 0.0F ? 0.0F : Mth.clamp(mob.getHealth() / max, 0.0F, 1.0F));

		Component name = mob.getDisplayName();
		if (CairnConfig.get().healthBarShowBandWhenSneaking && tracked.owner.isShiftKeyDown()) {
			name = Component.empty().append(name)
				.append(Component.literal("  " + Bands.getBand(mob)).withStyle(ChatFormatting.GRAY));
		}
		tracked.bar.setName(name);
	}

	private static void remove(UUID playerId) {
		Tracked tracked = TRACKED.remove(playerId);
		if (tracked != null) {
			tracked.bar.removeAllPlayers();
		}
	}
}
