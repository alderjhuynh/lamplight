package com.aura.lamplight.ambrosia.stations.platform;

import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.resources.Identifier;

public interface ClientPlatform {
   ClientPlatform INSTANCE = new com.aura.lamplight.ambrosia.stations.fabric.FabricClientPlatform();

   boolean serverHasChannel();

   void sendToServer(Packets.ClientPacket var1);

   BlockStateModel getModel(Identifier var1);
}
