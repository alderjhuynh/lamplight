package com.aura.lamplight.ambrosia.stations.platform;

import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public interface Platform {
   Platform INSTANCE = new com.aura.lamplight.ambrosia.stations.fabric.FabricPlatform();

   boolean isModLoaded(String var1);

   boolean hasChannel(ServerPlayer var1);

   void send(ServerPlayer var1, Packets.ServerPacket var2);

   default <T> T encodeFor(ServerPlayer player, Supplier<T> encoder) {
      return encoder.get();
   }

   boolean mayUseBlock(ServerPlayer var1, BlockPos var2);

   default boolean mayUseEntity(ServerPlayer player, Entity entity) {
      return true;
   }

}
