package com.aura.lamplight.client.mixin.picturesque.tpcam.fabric;

import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import net.minecraft.client.Minecraft;
import net.minecraft.client.main.GameConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
class MinecraftMixin {
   @Inject(method = "<init>", at = @At("TAIL"))
   private void init(GameConfig gameConfig, CallbackInfo ci) {
      Tpcam.getInstance().init();
   }

   @Inject(at = @At("HEAD"), method = "tick")
   private void onStartTick(CallbackInfo info) {
      if (Minecraft.getInstance().level != null && !Minecraft.getInstance().isPaused()) {
         Tpcam.getInstance().tick();
      }
   }
}
