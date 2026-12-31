package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.fx.EntityFxClient;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.model.Model;
import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.folio.client.BloodhoundClient;
import com.aura.lamplight.folio.client.fx.EntityFxRenderState;
import com.aura.lamplight.folio.client.fx.EntityFxRenderTypes;
import com.aura.lamplight.folio.fx.EntityFx;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
@SuppressWarnings( "rawtypes")
public abstract class EntityFxRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void lamplight$extractEntityFx(final LivingEntity entity, final LivingEntityRenderState state,
                                           final float partialTick, final CallbackInfo ci) {
        FabricRenderState fabric = (FabricRenderState) (Object) state;
        int outline = EntityFxClient.outlineColorFor(entity);
        if (outline != 0) {
            state.outlineColor = outline;
        }
        fabric.setData(EntityFxRenderState.WHITEOUT, EntityFxClient.has(entity.getId(), EntityFx.Kind.WHITEOUT));
        fabric.setData(EntityFxRenderState.QUARRY, BloodhoundClient.isQuarry(entity));
        fabric.setData(EntityFxRenderState.ENTITY_ID, entity.getId());
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Z"))
    private void lamplight$markQuarry(final LivingEntityRenderState state, final PoseStack poseStack,
                                      final SubmitNodeCollector collector, final CameraRenderState camera, final CallbackInfo ci) {
        if (!lamplight$quarry(state) || !(collector.order(0) instanceof SubmitNodeCollection collection)) {
            return;
        }
        LivingEntityRenderer renderer = (LivingEntityRenderer) (Object) this;
        Identifier texture = (Identifier) renderer.getTextureLocation(state);
        collection.alwaysOnTop.submit(new ModelFeatureRenderer.Submit(EntityFxRenderTypes.quarry(texture), poseStack.last().copy(),
            (Model) renderer.getModel(), state, 0xF000F0, OverlayTexture.NO_OVERLAY, -1, null, null));
    }

    @Inject(method = "getRenderType", at = @At("RETURN"), cancellable = true)
    private void lamplight$whiteFlash(final LivingEntityRenderState state, final boolean bodyVisible, final boolean translucent,
                                      final boolean glowing, final CallbackInfoReturnable<RenderType> cir) {
        if (cir.getReturnValue() == null || !lamplight$whiteout(state)) {
            return;
        }
        Identifier texture = (Identifier) ((LivingEntityRenderer) (Object) this).getTextureLocation(state);
        cir.setReturnValue(EntityFxRenderTypes.white(texture));
    }

    @Inject(method = "shouldRenderLayers", at = @At("HEAD"), cancellable = true)
    private void lamplight$noLayersWhileWhite(final LivingEntityRenderState state, final CallbackInfoReturnable<Boolean> cir) {
        if (lamplight$whiteout(state) || lamplight$quarry(state)) {
            cir.setReturnValue(false);
        }
    }

    private static boolean lamplight$whiteout(final LivingEntityRenderState state) {
        Boolean white = ((FabricRenderState) (Object) state).getData(EntityFxRenderState.WHITEOUT);
        return white != null && white;
    }

    private static boolean lamplight$quarry(final LivingEntityRenderState state) {
        Boolean quarry = ((FabricRenderState) (Object) state).getData(EntityFxRenderState.QUARRY);
        return quarry != null && quarry;
    }
}
