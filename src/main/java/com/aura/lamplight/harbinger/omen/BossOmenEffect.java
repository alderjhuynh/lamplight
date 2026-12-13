package com.aura.lamplight.harbinger.omen;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public class BossOmenEffect extends MobEffect {
	private static final int RUMBLE_INTERVAL = 40;

	public BossOmenEffect(MobEffectCategory category, int color, ParticleOptions particle) {
		super(category, color, particle);
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int remainingDuration, int amplification) {
		return remainingDuration == 1 || remainingDuration % RUMBLE_INTERVAL == 0;
	}

	@Override
	public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplification) {
		if (!(entity instanceof ServerPlayer player) || player.isSpectator()) {
			return true;
		}
		MobEffectInstance instance = player.getEffect(HarbingerEffects.BOSS_OMEN);
		if (instance != null && instance.getDuration() == 1) {
			BossOmenHandler.completeOmen(level, player, amplification);
			return false;
		}
		BossOmenHandler.rumble(level, player);
		return true;
	}
}
