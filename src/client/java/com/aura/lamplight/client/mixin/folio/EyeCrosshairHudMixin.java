package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.EyeCrosshairClient;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Hud.class)
public abstract class EyeCrosshairHudMixin {

    private static final Identifier lamplight$vanillaCrosshair = Identifier.withDefaultNamespace("hud/crosshair");

    @Redirect(
        method = "extractCrosshair",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"
        )
    )
    private void lamplight$eyeCrosshair(
        final GuiGraphicsExtractor graphics,
        final RenderPipeline pipeline,
        final Identifier sprite,
        final int x,
        final int y,
        final int width,
        final int height
    ) {
        Identifier replacement = lamplight$vanillaCrosshair.equals(sprite) ? EyeCrosshairClient.replacementSprite() : null;
        if (replacement != null) {
            if (EyeCrosshairClient.SPRITE.equals(replacement)) {
                int inset = (width - EyeCrosshairClient.SIZE) / 2;
                graphics.blitSprite(pipeline, replacement, x + inset, y + inset, EyeCrosshairClient.SIZE, EyeCrosshairClient.SIZE);
            } else {
                graphics.blitSprite(pipeline, replacement, x, y, width, height);
            }
        } else {
            graphics.blitSprite(pipeline, sprite, x, y, width, height);
        }
    }
}
