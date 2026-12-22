package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SubmitNodeCollection.class)
class SubmitNodeCollectionMixin {
   @ModifyVariable(at = @At("HEAD"), method = "submitModel", index = 7, argsOnly = true)
   private int submitModel(int tintedColor) {
      return Tpcam.getInstance().getCameraEntityRenderer().applyCameraEntityAlphaContextAware(tintedColor);
   }
}
