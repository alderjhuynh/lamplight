package com.aura.lamplight.mixin.safeguard;

import com.aura.lamplight.safeguard.GlowInkGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.squid.GlowSquid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class GlowSquidDropGateMixin {
	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
	private void safeguard$gateGlowSquidLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
		if ((Object) this instanceof GlowSquid squid && !GlowInkGuard.allowSquidDeathLoot(squid, level, source)) {
			ci.cancel();
		}
	}
}
