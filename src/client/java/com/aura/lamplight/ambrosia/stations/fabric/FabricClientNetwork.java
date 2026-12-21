package com.aura.lamplight.ambrosia.stations.fabric;

import com.aura.lamplight.ambrosia.stations.impl.network.StationsNetwork;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

final class FabricClientNetwork {
   private FabricClientNetwork() {
   }

   static void register() {
      ClientPlayNetworking.registerGlobalReceiver(StationsNetwork.ToClient.TYPE, (payload, context) -> {
         if (payload.packet() != null) {
            StationsNetwork.receiveOnClient(payload.packet());
         }
      });
   }

   static boolean serverHasChannel() {
      return ClientPlayNetworking.canSend(StationsNetwork.ToServer.TYPE);
   }

   static void sendToServer(Packets.ClientPacket packet) {
      ClientPlayNetworking.send(new StationsNetwork.ToServer(packet));
   }
}
