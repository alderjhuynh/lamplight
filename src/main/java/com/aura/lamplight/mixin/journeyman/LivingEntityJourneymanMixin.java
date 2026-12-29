package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.folio.server.SpellPower;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.combat.DamageModifiers;
import com.aura.lamplight.journeyman.stats.PotionDrinkContext;
import com.aura.lamplight.journeyman.stats.StatSheet;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityJourneymanMixin {

	@WrapMethod(method = "hurtServer")
	private boolean lamplight$journeymanHurt(final ServerLevel level, final DamageSource source, final float amount,
		final Operation<Boolean> original) {
		LivingEntity self = (LivingEntity) (Object) this;
		float attack = DamageModifiers.modifyAttack(level, self, source, SpellPower.apply(self, source, amount));
		float adjusted = DamageModifiers.modifyDefense(level, self, source, attack);
		if (adjusted == DamageModifiers.CANCEL) {
			return false;
		}
		boolean result = original.call(level, source, adjusted);
		if (result) {
			DamageModifiers.afterHit(level, self, source, attack);
		}
		return result;
	}

	@ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
	private float lamplight$healingReceived(final float amount) {
		if ((Object) this instanceof ServerPlayer player && JourneymanConfig.get().enabled) {
			return (float) (amount * StatSheet.healingMultiplier(player));
		}
		return amount;
	}

	@ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
		at = @At("HEAD"), argsOnly = true)
	private MobEffectInstance lamplight$scaleEffect(final MobEffectInstance effect) {
		if (!((Object) this instanceof ServerPlayer player) || !JourneymanConfig.get().enabled) {
			return effect;
		}
		MobEffectCategory category = effect.getEffect().value().getCategory();
		double durationScale = 1.0;
		int amplifier = effect.getAmplifier();
		if (category == MobEffectCategory.HARMFUL) {
			durationScale = StatSheet.harmfulEffectScale(player);
		} else if (category == MobEffectCategory.BENEFICIAL && PotionDrinkContext.isDrinking(player)) {
			durationScale = StatSheet.potionDurationScale(player);
			if (player.getRandom().nextDouble() < StatSheet.potionPotencyChance(player)) {
				amplifier++;
			}
		}
		if (durationScale == 1.0 && amplifier == effect.getAmplifier()) {
			return effect;
		}
		int duration = effect.isInfiniteDuration() ? effect.getDuration() : Math.max(1, (int) Math.round(effect.getDuration() * durationScale));
		return new MobEffectInstance(effect.getEffect(), duration, amplifier, effect.isAmbient(), effect.isVisible(), effect.showIcon());
	}
}
