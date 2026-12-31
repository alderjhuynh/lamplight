package com.aura.lamplight.mixin.journeyman;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class HealthRestoreMixin {
	@Unique
	private static final int LAMPLIGHT$RESTORE_TICKS = 200;

	@Unique
	private float lamplight$pending;
	@Unique
	private float lamplight$lastMax;
	@Unique
	private int lamplight$ticksLeft;

	@Unique
	private void lamplight$expect(final float wanted) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		this.lamplight$pending = Math.max(0.0F, wanted - self.getHealth());
		this.lamplight$lastMax = self.getMaxHealth();
		this.lamplight$ticksLeft = LAMPLIGHT$RESTORE_TICKS;
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void lamplight$rememberHealth(final ValueInput input, final CallbackInfo ci) {
		this.lamplight$expect(input.getFloatOr("Health", 0.0F));
	}

	@Inject(method = "restoreFrom", at = @At("TAIL"))
	private void lamplight$carryHealth(final ServerPlayer oldPlayer, final boolean restoreAll, final CallbackInfo ci) {
		if (restoreAll) {
			this.lamplight$expect(oldPlayer.getHealth());
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void lamplight$keepPendingHealth(final ValueOutput output, final CallbackInfo ci) {
		if (this.lamplight$pending > 0.0F) {
			ServerPlayer self = (ServerPlayer) (Object) this;
			output.putFloat("Health", self.getHealth() + this.lamplight$pending);
		}
	}

	@Inject(method = "doTick", at = @At("TAIL"))
	private void lamplight$restoreHealth(final CallbackInfo ci) {
		if (this.lamplight$pending <= 0.0F) {
			return;
		}
		ServerPlayer self = (ServerPlayer) (Object) this;
		if (!self.isAlive()) {
			this.lamplight$pending = 0.0F;
			return;
		}
		float max = self.getMaxHealth();
		if (max > this.lamplight$lastMax) {
			float give = Math.min(this.lamplight$pending, max - this.lamplight$lastMax);
			self.setHealth(self.getHealth() + give);
			this.lamplight$pending -= give;
		}
		this.lamplight$lastMax = max;
		if (--this.lamplight$ticksLeft <= 0) {
			this.lamplight$pending = 0.0F;
		}
	}
}
