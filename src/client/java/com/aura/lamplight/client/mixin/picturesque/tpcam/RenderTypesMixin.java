package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.client.renderer.rendertype.TpcamRenderTypes;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import com.aura.lamplight.picturesque.tpcam.util.Util;
import java.util.function.Function;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderTypes.class)
class RenderTypesMixin {
   @Shadow
   @Final
   private static Function<Identifier, RenderType> ARMOR_TRANSLUCENT;

   @Inject(at = @At("HEAD"), method = "armorCutoutNoCull", cancellable = true)
   private static void armorCutoutNoCull(Identifier texture, CallbackInfoReturnable<RenderType> cir) {
      if (Config.CLIENT.getPlayerConfig().isPlayerTransparencyEnabled()) {
         if (Util.isImprovedTransparencyEnabled() && !Util.isCameraEntityRidingBoat()) {
            cir.setReturnValue(TpcamRenderTypes.armorTranslucentItemTarget(texture));
         } else {
            cir.setReturnValue(ARMOR_TRANSLUCENT.apply(texture));
         }
      }
   }

   @Inject(at = @At("HEAD"), method = "armorEntityGlint", cancellable = true)
   private static void armorEntityGlint(CallbackInfoReturnable<RenderType> cir) {
      if (Config.CLIENT.getPlayerConfig().isPlayerTransparencyEnabled() && Util.isImprovedTransparencyEnabled() && !Util.isCameraEntityRidingBoat()) {
         cir.setReturnValue(TpcamRenderTypes.armorEntityGlintItemTarget());
      }
   }
}
