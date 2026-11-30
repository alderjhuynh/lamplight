package com.aura.lamplight.mixin.cairn;

import com.aura.lamplight.cairn.Bands;
import com.aura.lamplight.cairn.BandMath;
import com.aura.lamplight.cairn.BandStats;
import com.aura.lamplight.cairn.CairnConfig;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Inject;

@Mixin(LivingEntity.class)
public abstract class LivingEntityBandMixin {
	@Shadow
	protected abstract SoundEvent getDeathSound();

	@WrapOperation(method = "makeSound", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/LivingEntity;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
	private void cairn$voiceTell(LivingEntity instance, SoundEvent sound, float volume, float pitch, Operation<Void> original) {
		if (sound == this.getDeathSound()) {
			original.call(instance, sound, volume, pitch);
		} else {
			original.call(instance, sound, tellVolume(instance, volume), tellPitch(instance, pitch));
		}
	}

	@WrapOperation(method = "handleDamageEvent", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/LivingEntity;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
	private void cairn$hurtTell(LivingEntity instance, SoundEvent sound, float volume, float pitch, Operation<Void> original) {
		original.call(instance, sound, tellVolume(instance, volume), tellPitch(instance, pitch));
	}

	@Unique
	private static float tellPitch(Entity entity, float pitch) {
		CairnConfig cfg = CairnConfig.get();
		return BandMath.tellPitch(pitch, Bands.getBand(entity), cfg.soundPitchDropPerBand, cfg.soundPitchFloor);
	}

	@Unique
	private static float tellVolume(Entity entity, float volume) {
		CairnConfig cfg = CairnConfig.get();
		return BandMath.tellVolume(volume, Bands.getBand(entity), cfg.soundVolumeRisePerBand, cfg.soundVolumeCap);
	}

	@Inject(method = "getExperienceReward", at = @At("RETURN"), cancellable = true)
	private void cairn$xp(ServerLevel level, Entity killer, CallbackInfoReturnable<Integer> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self instanceof Mob && Bands.hasBand(self)) {
			CairnConfig cfg = CairnConfig.get();
			double multiplier = cfg.at(cfg.xpMultiplier, Bands.getBand(self));
			cir.setReturnValue(BandMath.scaleXp(cir.getReturnValue(), multiplier, self.getRandom().nextDouble()));
		}
	}

	@WrapMethod(method = "hurtServer")
	private boolean cairn$projectileDamage(ServerLevel level, DamageSource source, float damage, Operation<Boolean> original) {
		if (source.is(DamageTypeTags.IS_PROJECTILE) && source.getEntity() instanceof Mob attacker && Bands.hasBand(attacker)) {
			damage *= (float) BandStats.damageMultiplier(Bands.getBand(attacker));
		}
		return original.call(level, source, damage);
	}
}
