package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.api.client.Perspective;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(AbstractClientPlayer.class)
class AbstractClientPlayerMixin {
   @ModifyVariable(method = "getFieldOfViewModifier", at = @At("HEAD"), index = 1, argsOnly = true)
   private boolean isFirstPerson(boolean isFirstPerson) {
      return isFirstPerson || Perspective.SHOULDER_SURFING == Perspective.current();
   }
}
