package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.fx.EntityFxRenderTypes;
import com.aura.lamplight.folio.server.BloodveilState;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AvatarRenderer.class)
public abstract class BloodveilHandMixin {
    @ModifyExpressionValue(method = "renderHand", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;entityTranslucent(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType lamplight$veilArm(final RenderType original, @Local(argsOnly = true) final Identifier skinTexture) {
        var player = Minecraft.getInstance().player;
        boolean rippling = BloodveilState.isVeiled(player)
            || (player != null && com.aura.lamplight.folio.client.CrimsonStepClient.isStepping(player));
        return rippling ? EntityFxRenderTypes.veil(skinTexture) : original;
    }
}
