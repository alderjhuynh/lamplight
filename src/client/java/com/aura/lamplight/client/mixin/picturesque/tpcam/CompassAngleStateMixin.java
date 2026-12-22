package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import net.minecraft.client.renderer.item.properties.numeric.CompassAngleState;
import net.minecraft.world.entity.ItemOwner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CompassAngleState.class)
class CompassAngleStateMixin {
   @Redirect(method = "getWrappedVisualRotationY", at = @At(value = "INVOKE", target = "net/minecraft/world/entity/ItemOwner.getVisualRotationYInDegrees()F"))
   private static float getVisualRotationYInDegrees(ItemOwner itemOwner) {
      ITpcam instance = ITpcam.getInstance();
      return instance.isTpcam() && instance.isCameraDecoupled() ? instance.getCamera().getYRot() : itemOwner.getVisualRotationYInDegrees();
   }
}
