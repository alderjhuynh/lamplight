package com.aura.lamplight.harbinger.omen;

import com.aura.lamplight.harbinger.Harbinger;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class HarbingerEffects {
	public static final Holder<MobEffect> BOSS_OMEN = register("boss_omen",
			new BossOmenEffect(MobEffectCategory.NEUTRAL, 0xC9A24B, ParticleTypes.TRIAL_OMEN)
					.withSoundOnAdded(SoundEvents.APPLY_EFFECT_TRIAL_OMEN));

	private HarbingerEffects() {
	}

	private static Holder<MobEffect> register(String path, MobEffect effect) {
		return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Harbinger.id(path), effect);
	}

	public static void init() {
	}
}
