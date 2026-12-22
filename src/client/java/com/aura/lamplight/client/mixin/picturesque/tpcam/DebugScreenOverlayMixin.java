package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.client.renderer.DebugScreenOverlayHandler;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
class DebugScreenOverlayMixin {
   @Inject(method = "extractLines", at = @At("HEAD"))
   private void render(GuiGraphicsExtractor graphics, List<String> lines, boolean alignLeft, CallbackInfo ci) {
      DebugScreenOverlayHandler.appendDebugText(lines);
   }
}
