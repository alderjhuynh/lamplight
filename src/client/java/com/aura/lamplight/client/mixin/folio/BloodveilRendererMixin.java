package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.fx.EntityFxRenderState;
import com.aura.lamplight.folio.client.fx.EntityFxRenderTypes;
import com.aura.lamplight.folio.server.BloodveilState;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the local player's veiled model with the ripple shader and without layers (armor, held items, cape), which
 * would otherwise sit solid on top of it. Hooks the call sites in {@code submit}, not the methods themselves, because
 * {@code AvatarRenderer} overrides {@code shouldRenderLayers}.
 */
@Mixin(LivingEntityRenderer.class)
@SuppressWarnings("rawtypes")
public abstract class BloodveilRendererMixin {
    private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void lamplight$extractVeil(final LivingEntity entity, final LivingEntityRenderState state,
                                       final float partialTick, final CallbackInfo ci) {
        ((FabricRenderState) (Object) state).setData(EntityFxRenderState.SELF_VEILED,
            entity == Minecraft.getInstance().player && BloodveilState.isVeiled(entity));
    }

    @ModifyExpressionValue(method = SUBMIT, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getRenderType(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;ZZZ)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType lamplight$veilBody(final RenderType original, final LivingEntityRenderState state) {
        if (!lamplight$veiled(state)) {
            return original;
        }
        Identifier texture = (Identifier) ((LivingEntityRenderer) (Object) this).getTextureLocation(state);
        return EntityFxRenderTypes.veil(texture);
    }

    @ModifyExpressionValue(method = SUBMIT, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Z"))
    private boolean lamplight$veilLayers(final boolean original, final LivingEntityRenderState state) {
        return original && !lamplight$veiled(state);
    }

    private static boolean lamplight$veiled(final LivingEntityRenderState state) {
        return Boolean.TRUE.equals(((FabricRenderState) (Object) state).getData(EntityFxRenderState.SELF_VEILED));
    }
}
