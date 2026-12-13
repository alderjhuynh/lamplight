package com.aura.lamplight.harbinger.omen;

import com.aura.lamplight.harbinger.Harbinger;
import com.aura.lamplight.harbinger.boss.BossDefinition;
import com.aura.lamplight.harbinger.boss.BossGate;
import com.aura.lamplight.harbinger.boss.BossScaling;
import com.aura.lamplight.harbinger.boss.BossSpawnSites;
import com.aura.lamplight.harbinger.boss.HarbingerBossEntity;
import com.aura.lamplight.harbinger.boss.HarbingerBosses;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class BossOmenHandler {
	private static final int CHECK_INTERVAL = 10;
	private static final int GATE_MESSAGE_INTERVAL = 100;
	private static final double MAX_SUMMON_DISTANCE = 64.0;

	private BossOmenHandler() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(BossOmenHandler::tick);
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.tickCount % CHECK_INTERVAL == 0) {
				tryConvert(player);
			}
		}
	}

	private static void tryConvert(ServerPlayer player) {
		MobEffectInstance badOmen = player.getEffect(MobEffects.BAD_OMEN);
		if (badOmen == null || !player.isAlive() || player.isSpectator() || player.hasEffect(HarbingerEffects.BOSS_OMEN)) {
			return;
		}
		ServerLevel level = player.level();
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		BossDefinition definition = HarbingerBosses.findSummonable(level, player);
		if (definition == null) {
			return;
		}
		if (BossGate.isBlocked(level, player.position(), player)) {
			if (player.tickCount % GATE_MESSAGE_INTERVAL == 0) {
				player.sendOverlayMessage(Component.translatable("message.lamplight.boss_omen.gated"));
			}
			return;
		}

		int amplifier = badOmen.getAmplifier();
		player.removeEffect(MobEffects.BAD_OMEN);
		player.addEffect(new MobEffectInstance(HarbingerEffects.BOSS_OMEN, definition.omenDurationTicks(), amplifier));
		player.setAttached(BossOmenData.ATTACHMENT, new BossOmenData(definition.id(), player.blockPosition()));
	}

	static void rumble(ServerLevel level, ServerPlayer player) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 1.5F, 0.5F + level.getRandom().nextFloat() * 0.2F);
	}

	static void completeOmen(ServerLevel level, ServerPlayer player, int amplifier) {
		BossOmenData data = player.getAttached(BossOmenData.ATTACHMENT);
		player.removeAttached(BossOmenData.ATTACHMENT);
		if (data == null) {
			return;
		}
		BossDefinition definition = HarbingerBosses.get(data.bossId());
		if (definition == null) {
			Harbinger.LOGGER.warn("Boss Omen ended for unknown boss {}", data.bossId());
			return;
		}

		Vec3 origin = Vec3.atBottomCenterOf(data.pos());
		boolean tooFar = player.position().distanceToSqr(origin) > MAX_SUMMON_DISTANCE * MAX_SUMMON_DISTANCE;
		if (level.getDifficulty() == Difficulty.PEACEFUL || tooFar || BossGate.isBlocked(level, origin, player)) {
			player.sendOverlayMessage(Component.translatable("message.lamplight.boss_omen.faded"));
			return;
		}

		spawnBoss(level, player, definition, data.pos(), amplifier + 1);
	}

	public static @Nullable HarbingerBossEntity spawnBoss(
			ServerLevel level, @Nullable ServerPlayer summoner, BossDefinition definition, BlockPos origin, int omenLevel) {
		HarbingerBossEntity boss = definition.type().create(level, EntitySpawnReason.EVENT);
		if (boss == null) {
			return null;
		}

		Vec3 site = BossSpawnSites.findSurfaceSite(
				level, origin, boss.getType().getDimensions(), definition.spawnMinDistance(), definition.spawnMaxDistance());
		float yaw = 0.0F;
		if (summoner != null) {
			yaw = (float) (Mth.atan2(summoner.getZ() - site.z, summoner.getX() - site.x) * (180.0 / Math.PI)) - 90.0F;
		}
		boss.snapTo(site.x, site.y, site.z, yaw, 0.0F);

		boss.setSpawnScaling(omenLevel, BossScaling.countNearbyPlayers(level, site));
		boss.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(site)), EntitySpawnReason.EVENT, null);
		level.addFreshEntityWithPassengers(boss);
		return boss;
	}
}
