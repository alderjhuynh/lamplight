package com.aura.lamplight.ambrosia.stations.fabric;

import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.resources.Identifier;

public final class FabricClientPlatform implements ClientPlatform {
   @Override
   public boolean serverHasChannel() {
      return Minecraft.getInstance().getConnection() != null && FabricClientNetwork.serverHasChannel();
   }

   @Override
   public void sendToServer(Packets.ClientPacket packet) {
      if (this.serverHasChannel()) {
         FabricClientNetwork.sendToServer(packet);
      }
   }

   @Override
   public BlockStateModel getModel(Identifier id) {
      ExtraModelKey<BlockStateModel> key = StationsFabricClient.sceneModel(id);
      BlockStateModel model = key != null ? (BlockStateModel)Minecraft.getInstance().getModelManager().getModel(key) : null;
      return model != null ? model : SceneDraw.missingModel();
   }
}
