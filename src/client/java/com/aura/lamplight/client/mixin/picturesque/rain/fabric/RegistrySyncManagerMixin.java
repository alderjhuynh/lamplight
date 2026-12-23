package com.aura.lamplight.client.mixin.picturesque.rain.fabric;

import net.fabricmc.fabric.impl.registry.sync.RegistrySyncManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.aura.lamplight.picturesque.rain.config.ConfigManager;

@Mixin(RegistrySyncManager.class)
public abstract class RegistrySyncManagerMixin {
   @Inject(method = "configureClient", at = @At("HEAD"), cancellable = true)
   private static void configureClient(ServerConfigurationPacketListenerImpl handler, MinecraftServer server, CallbackInfo ci) {
      if (!ConfigManager.getConfig().compat.syncRegistries) {
         ci.cancel();
      }
   }
}
