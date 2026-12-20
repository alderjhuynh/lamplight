package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.server.PhasewalkState;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerPhasePoseMixin {
    @Inject(method = "canPlayerFitWithinBlocksAndEntitiesWhen", at = @At("HEAD"), cancellable = true)
    private void lamplight$phaseFits(final Pose pose, final CallbackInfoReturnable<Boolean> cir) {
        if (PhasewalkState.isPhasing((Player) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
