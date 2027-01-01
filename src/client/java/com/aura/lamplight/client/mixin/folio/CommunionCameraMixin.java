package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.warlock.WarlockClient;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Camera.class, priority = 1500)
public abstract class CommunionCameraMixin {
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

    @Inject(method = "update", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V", shift = At.Shift.AFTER))
    private void lamplight$frameIdol(final DeltaTracker deltaTracker, final CallbackInfo ci) {
        WarlockClient.Shot shot = WarlockClient.shot();
        Minecraft client = Minecraft.getInstance();
        if (shot == null || client.level == null || client.player == null) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, shot.yaw());
        Vec3 wanted = shot.idol().add(forward.x * 1.5D, 0.2D, forward.z * 1.5D);
        HitResult hit = client.level.clip(new ClipContext(shot.idol(), wanted,
            ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, client.player));
        if (hit.getType() != HitResult.Type.MISS) {
            wanted = shot.idol().lerp(hit.getLocation(), 0.85D);
        }
        float age = client.level.getGameTime() - shot.startedAt() + deltaTracker.getGameTimeDeltaPartialTick(false);
        float t = Mth.clamp(age / 12.0F, 0.0F, 1.0F);
        t = t * t * (3.0F - 2.0F * t);
        Vec3 at = this.position().lerp(wanted, t);
        this.setRotation(Mth.rotLerp(t, this.yRot(), shot.yaw() + 180.0F), Mth.lerp(t, this.xRot(), 12.0F));
        this.setPosition(at.x, at.y, at.z);
    }
}
