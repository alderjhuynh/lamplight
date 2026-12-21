package com.aura.lamplight.ambrosia.stations.fabric;

import com.aura.lamplight.ambrosia.stations.impl.network.StationsNetwork;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

final class FabricNetwork {
   private FabricNetwork() {
   }

   static void register() {
      PayloadTypeRegistry.serverboundPlay().register(StationsNetwork.ToServer.TYPE, StationsNetwork.ToServer.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(StationsNetwork.ToClient.TYPE, StationsNetwork.ToClient.STREAM_CODEC);
      ServerPlayNetworking.registerGlobalReceiver(StationsNetwork.ToServer.TYPE, (payload, context) -> {
         if (payload.packet() != null) {
            StationsNetwork.receiveOnServer(context.player(), payload.packet());
         }
      });
   }

   static Identifier channel() {
      return StationsNetwork.ToClient.TYPE.id();
   }

   static boolean canSend(ServerPlayer player) {
      return ServerPlayNetworking.canSend(player, StationsNetwork.ToClient.TYPE);
   }

   static void send(ServerPlayer player, Packets.ServerPacket packet) {
      ServerPlayNetworking.send(player, new StationsNetwork.ToClient(packet));
   }
}
