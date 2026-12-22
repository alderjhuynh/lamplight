package com.aura.lamplight.client.mixin.picturesque.tpcam.fabric;

import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import com.aura.lamplight.picturesque.tpcam.client.renderer.CrosshairRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
class HudMixin {
   @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
   private void preRenderCrosshair(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
      CrosshairRenderer crosshairRenderer = Tpcam.getInstance().getCrosshairRenderer();
      if (crosshairRenderer.isCrosshairVisible()) {
         crosshairRenderer.preRenderCrosshair(guiGraphics);
      } else {
         ci.cancel();
      }
   }

   @Inject(method = "extractCrosshair", at = @At("RETURN"))
   private void postRenderCrosshair(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
      Tpcam.getInstance().getCrosshairRenderer().postRenderCrosshair(guiGraphics);
   }
}
