package com.aura.lamplight.client.mixin.cairn;

import com.aura.lamplight.cairn.client.BandParticles;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 5d. Client-side only; the integrated server's Mob instances share this class, hence the isClientSide guard. */
@Mixin(Mob.class)
public abstract class MobBandParticleMixin {
	@Unique
	private BandParticles.State cairn$particles;

	@Inject(method = "baseTick", at = @At("TAIL"))
	private void cairn$bandParticles(CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (!self.level().isClientSide()) {
			return;
		}
		if (cairn$particles == null) {
			cairn$particles = new BandParticles.State();
		}
		BandParticles.tick(self, cairn$particles);
	}
}
