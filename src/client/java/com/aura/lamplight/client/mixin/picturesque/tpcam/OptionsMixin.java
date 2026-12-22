package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import com.aura.lamplight.picturesque.tpcam.mixinduck.OptionsDuck;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
abstract class OptionsMixin implements OptionsDuck {
   @Shadow
   private CameraType cameraType;

   @Inject(at = @At("HEAD"), method = "setCameraType", cancellable = true)
   private void setCameraType(CameraType cameraType, CallbackInfo ci) {
      if (cameraType != this.cameraType) {
         boolean isTpcam = Config.CLIENT.getPerspectiveConfig().isThirdPersonReplaced() && cameraType == CameraType.THIRD_PERSON_BACK;
         Perspective newPerspective = Perspective.of(cameraType, isTpcam);
         ITpcam.getInstance().changePerspective(newPerspective);
         ci.cancel();
      }
   }

   @Unique
   @Override
   public void tpcam$setCameraTypeDirect(CameraType cameraType) {
      this.cameraType = cameraType;
   }
}
