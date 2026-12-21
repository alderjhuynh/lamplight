package com.aura.lamplight.ambrosia.stations;

import com.mojang.logging.LogUtils;
import com.aura.lamplight.ambrosia.stations.impl.server.StationManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

public final class StationsMod {
   public static final Logger LOGGER = LogUtils.getLogger();

   private StationsMod() {
   }

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("lamplight", path);
   }

   public static void init() {
      LOGGER.debug("Stations ready");
   }

   public static void onServerTick(MinecraftServer server) {
      StationManager.get(server).tick();
   }

   public static void onChannelReady(ServerPlayer player) {
      StationManager.get(player.level().getServer()).sendStationTypes(player);
   }

   public static void onPlayerLogout(ServerPlayer player) {
      StationManager.get(player.level().getServer()).onLogout(player);
   }

   public static void onServerStopped(MinecraftServer server) {
      StationManager.onServerStopped(server);
   }
}
