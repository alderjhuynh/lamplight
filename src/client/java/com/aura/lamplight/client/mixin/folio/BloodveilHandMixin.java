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

/** First person arms get the same ripple as the body. */
@Mixin(AvatarRenderer.class)
public abstract class BloodveilHandMixin {
    @ModifyExpressionValue(method = "renderHand", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;entityTranslucent(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType lamplight$veilArm(final RenderType original, @Local(argsOnly = true) final Identifier skinTexture) {
        return BloodveilState.isVeiled(Minecraft.getInstance().player) ? EntityFxRenderTypes.veil(skinTexture) : original;
    }
}
