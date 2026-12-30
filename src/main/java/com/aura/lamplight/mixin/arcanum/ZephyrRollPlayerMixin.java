package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.ZephyrState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class ZephyrRollPlayerMixin {

    @Inject(method = "isInvulnerableTo", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollInvulnerability(ServerLevel level, DamageSource source,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (ZephyrState.isActive((ServerPlayer) (Object) this)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            cir.setReturnValue(true);
        }
    }
}
