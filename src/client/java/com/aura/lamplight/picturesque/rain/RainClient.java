package com.aura.lamplight.picturesque.rain;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Fabric client bootstrap for the weather particle port.
 * Ported from Particle Rain by PigCart (MIT).
 */
public class RainClient implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      ParticleRain.onInitializeClient();
      ClientTickEvents.END_CLIENT_TICK.register(ParticleRain::onTick);
      ClientCommandRegistrationCallback.EVENT
         .register((dispatcher, registryAccess) -> dispatcher.register(ParticleRain.getCommands()));
      ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
         @Override
         public void onResourceManagerReload(ResourceManager resourceManager) {
            ParticleLoader.onResourceManagerReload(resourceManager);
         }

         @Override
         public Identifier getFabricId() {
            return VersionUtil.getId("reload");
         }
      });
   }
}
