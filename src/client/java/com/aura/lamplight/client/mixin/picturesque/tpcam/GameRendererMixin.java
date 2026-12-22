package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.ViewBobbingMode;
import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.OptionsRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
   @Shadow
   @Final
   private GameRenderState gameRenderState;

   @Inject(method = "render", at = @At("TAIL"))
   private void render(CallbackInfo ci) {
      Tpcam.getInstance().getCameraEntityRenderer().setCameraEntityRenderState(null);
   }

   @Redirect(
      method = "renderLevel",
      at = @At(value = "INVOKE", target = "net/minecraft/client/CameraType.isFirstPerson()Z"),
      slice = @Slice(
         from = @At(
            value = "FIELD",
            target = "net/minecraft/client/gui/components/debug/DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR:Lnet/minecraft/resources/Identifier;",
            opcode = 178
         )
      )
   )
   private boolean doRenderCrosshair(CameraType cameraType) {
      return ITpcam.getInstance().getCrosshairRenderer().isCrosshairVisible();
   }

   @Inject(method = "extractOptions", at = @At("TAIL"))
   private void extractOptions(CallbackInfo ci) {
      if (ITpcam.getInstance().isTpcam()) {
         OptionsRenderState optionsRenderState = this.gameRenderState.optionsRenderState;

         optionsRenderState.bobView = switch (Config.CLIENT.getCameraConfig().getViewBobbingMode()) {
            case INHERIT -> optionsRenderState.bobView;
            case ON -> true;
            case OFF -> false;
         };
      }
   }

   @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
   private void bobView(CallbackInfo ci) {
      if (ITpcam.getInstance().isTpcam() && Config.CLIENT.getCameraConfig().getViewBobbingMode() == ViewBobbingMode.OFF) {
         ci.cancel();
      }
   }
}
