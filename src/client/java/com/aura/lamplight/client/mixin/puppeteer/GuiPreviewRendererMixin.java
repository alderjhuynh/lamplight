package com.aura.lamplight.client.mixin.puppeteer;

import com.aura.lamplight.puppeteer.client.AnimationClientState;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class GuiPreviewRendererMixin {

    @Shadow
    @Final
    private GuiRenderState renderState;
    @Shadow
    @Final
    private FeatureRenderDispatcher featureRenderDispatcher;

    @Unique
    private final Map<Integer, GuiEntityRenderer> puppeteer$previewRenderers = new HashMap<>();

    @Inject(method = "preparePictureInPictureState", at = @At("HEAD"), cancellable = true)
    private void puppeteer$preparePreview(
        final PictureInPictureRenderState pictureState, final int guiScale, final CallbackInfo ci
    ) {
        if (!(pictureState instanceof GuiEntityRenderState entity)) {
            return;
        }
        AnimationClientState.Preview preview =
            ((FabricRenderState) entity.renderState()).getData(AnimationClientState.PREVIEW);
        if (preview == null) {
            return;
        }
        puppeteer$previewRenderers
            .computeIfAbsent(preview.cell(), cell -> new GuiEntityRenderer(Minecraft.getInstance().getEntityRenderDispatcher()))
            .prepare(entity, this.renderState, this.featureRenderDispatcher, guiScale);
        ci.cancel();
    }

    @Inject(method = "close", at = @At("TAIL"))
    private void puppeteer$closePreviews(final CallbackInfo ci) {
        puppeteer$previewRenderers.values().forEach(GuiEntityRenderer::close);
        puppeteer$previewRenderers.clear();
    }
}
