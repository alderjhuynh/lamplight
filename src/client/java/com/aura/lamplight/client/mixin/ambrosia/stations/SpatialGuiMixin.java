package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.tastytrash.spatialGUI.client.SpatialGUIClient", remap = false)
abstract class SpatialGuiMixin {
   @Inject(method = "shouldHookScreen", at = @At("HEAD"), cancellable = true, require = 0)
   private static void stations$leaveStationFlat(Screen screen, CallbackInfoReturnable<Boolean> cir) {
      if (screen instanceof FocusScreen || FocusController.get().holdsScreen()) {
         cir.setReturnValue(false);
      }
   }
}
