package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.server.PhasewalkState;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectPhaseMixin {
    @Inject(method = "getViewBlockingState", at = @At("HEAD"), cancellable = true)
    private static void lamplight$phaseView(final Player player, final CallbackInfoReturnable<BlockState> cir) {
        if (PhasewalkState.isPhasing(player)) {
            cir.setReturnValue(null);
        }
    }
}
