package com.aura.lamplight.client.mixin.cairn;

import com.aura.lamplight.cairn.Bands;
import com.aura.lamplight.cairn.CairnConfig;
import com.aura.lamplight.cairn.client.CairnRenderState;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererBandMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
		at = @At("TAIL"))
	private void cairn$extractBand(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
		int band = Bands.hasBand(entity) ? Bands.getBand(entity) : 0;
		((FabricRenderState) (Object) state).setData(CairnRenderState.BAND, band);
		if (band > 1) {
			CairnConfig cfg = CairnConfig.get();
			state.scale *= (float) cfg.at(cfg.renderScale, band);
		}
	}

	@WrapOperation(method = "submit", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getModelTint(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)I"))
	private int cairn$bandTint(LivingEntityRenderer<?, ?, ?> instance, LivingEntityRenderState state, Operation<Integer> original) {
		int tint = original.call(instance, state);
		Integer band = ((FabricRenderState) (Object) state).getData(CairnRenderState.BAND);
		if (band != null && band > 1) {
			CairnConfig cfg = CairnConfig.get();
			if (cfg.hasTint(band)) {
				return ARGB.multiply(tint, cfg.tintArgb(band));
			}
		}
		return tint;
	}
}
