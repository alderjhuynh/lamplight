package com.aura.lamplight.client.mixin.cairn;

import com.aura.lamplight.cairn.client.StructureVoidOverlay;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
public abstract class LevelExtractorVoidMixin {
	@Inject(method = "extractGizmos", at = @At("HEAD"))
	private void lamplight$drawStructureVoids(CallbackInfo ci) {
		StructureVoidOverlay.emitGizmos();
	}
}
