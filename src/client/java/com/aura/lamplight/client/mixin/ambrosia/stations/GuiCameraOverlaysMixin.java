package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class GuiCameraOverlaysMixin {
   @Shadow
   private void extractCameraOverlays(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
   }

   @Inject(method = "extractRenderState", at = @At("HEAD"))
   private void stations$cameraOverlays(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
      if (FocusController.get().drawsCameraOverlays()) {
         this.extractCameraOverlays(graphics, deltaTracker);
      }
   }
}
