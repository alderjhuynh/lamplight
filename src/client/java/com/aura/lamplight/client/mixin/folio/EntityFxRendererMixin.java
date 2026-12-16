package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.fx.EntityFxClient;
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

/**
 * Applies the per-entity visual layers to every living entity:
 * the white stun flash (shader swap) and the spell outline (drawn through the vanilla entity outline target).
 */
@Mixin(LivingEntityRenderer.class)
@SuppressWarnings({"unchecked", "rawtypes"})
public abstract class EntityFxRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void lamplight$extractEntityFx(final LivingEntity entity, final LivingEntityRenderState state,
                                           final float partialTick, final CallbackInfo ci) {
        FabricRenderState fabric = (FabricRenderState) (Object) state;
        int outline = EntityFxClient.outlineColorFor(entity);
        if (outline != 0) {
            // armor and held-item layers read this too, so they end up inside the same silhouette
            state.outlineColor = outline;
        }
        fabric.setData(EntityFxRenderState.WHITEOUT, EntityFxClient.has(entity.getId(), EntityFx.Kind.WHITEOUT));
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

    /** While flashing white the entity is a clean silhouette: armor, items and capes would stay coloured. */
    @Inject(method = "shouldRenderLayers", at = @At("HEAD"), cancellable = true)
    private void lamplight$noLayersWhileWhite(final LivingEntityRenderState state, final CallbackInfoReturnable<Boolean> cir) {
        if (lamplight$whiteout(state)) {
            cir.setReturnValue(false);
        }
    }

    private static boolean lamplight$whiteout(final LivingEntityRenderState state) {
        Boolean white = ((FabricRenderState) (Object) state).getData(EntityFxRenderState.WHITEOUT);
        return white != null && white;
    }
}
