package com.aura.lamplight.ambrosia.stations.fabric;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.ClientboundPlayChannelEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ClientboundPlayChannelEvents.Register;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

public final class StationsFabric implements ModInitializer {
   private static final Set<ServerGamePacketListenerImpl> READY = ConcurrentHashMap.newKeySet();

   public void onInitialize() {
      StationsMod.init();
      FabricNetwork.register();
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         if (!READY.isEmpty()) {
            List<ServerGamePacketListenerImpl> ready = new ArrayList<>(READY);
            READY.removeAll(ready);

            for (ServerGamePacketListenerImpl handler : ready) {
               if (handler.getPlayer().connection == handler && !handler.getPlayer().hasDisconnected()) {
                  StationsMod.onChannelReady(handler.getPlayer());
               }
            }
         }

         StationsMod.onServerTick(server);
      });
      ClientboundPlayChannelEvents.REGISTER.register((Register)(handler, sender, server, channels) -> {
         if (channels.contains(FabricNetwork.channel())) {
            READY.add(handler);
         }
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> {
         READY.remove(handler);
         StationsMod.onPlayerLogout(handler.getPlayer());
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> {
         READY.clear();
         StationsMod.onServerStopped(server);
      });
   }
}
