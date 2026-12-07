package com.aura.lamplight.client.mixin.apostasy;

import com.aura.lamplight.apostasy.client.fx.ScreenShake;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraShakeMixin {
	@Shadow
	@Final
	private Quaternionf rotation;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(double x, double y, double z);

	@Shadow
	public abstract Vec3 position();

	@Shadow
	public abstract float xRot();

	@Shadow
	public abstract float yRot();

	@Inject(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V", shift = At.Shift.AFTER))
	private void apostasy$applyShake(DeltaTracker deltaTracker, CallbackInfo ci) {
		ScreenShake.Offset shake = ScreenShake.sample(deltaTracker.getGameTimeDeltaPartialTick(false));
		if (shake == null) {
			return;
		}
		this.setRotation(this.yRot() + shake.yaw(), this.xRot() + shake.pitch());
		this.rotation.rotateZ((float) Math.toRadians(shake.roll()));
		Vec3 pos = this.position();
		this.setPosition(pos.x + shake.x(), pos.y + shake.y(), pos.z + shake.z());
	}
}
