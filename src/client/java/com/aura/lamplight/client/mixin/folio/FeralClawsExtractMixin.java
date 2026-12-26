package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.claws.ClawVisual;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class FeralClawsExtractMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
        at = @At("TAIL"))
    private void lamplight$extractClaws(final Avatar entity, final AvatarRenderState state, final float partialTick,
                                        final CallbackInfo ci) {
        ((FabricRenderState) state).setData(ClawVisual.KEY,
            entity instanceof AbstractClientPlayer player ? ClawVisual.of(player, partialTick) : null);
    }
}
