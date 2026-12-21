package com.aura.lamplight.ambrosia.stations.fabric;

import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.platform.Platform;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class FabricPlatform implements Platform {
   @Override
   public boolean isModLoaded(String modId) {
      return FabricLoader.getInstance().isModLoaded(modId);
   }

   @Override
   public boolean hasChannel(ServerPlayer player) {
      return FabricNetwork.canSend(player);
   }

   @Override
   public void send(ServerPlayer player, Packets.ServerPacket packet) {
      if (this.hasChannel(player)) {
         FabricNetwork.send(player, packet);
      }
   }

   @Override
   public <T> T encodeFor(ServerPlayer player, Supplier<T> encoder) {
      return (T)PacketContext.supplyWithContext(player, encoder);
   }

   @Override
   public boolean mayUseBlock(ServerPlayer player, BlockPos pos) {
      BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
      return ((UseBlockCallback)UseBlockCallback.EVENT.invoker()).interact(player, player.level(), InteractionHand.MAIN_HAND, hit) != InteractionResult.FAIL;
   }

   @Override
   public boolean mayUseEntity(ServerPlayer player, Entity entity) {
      return ((UseEntityCallback)UseEntityCallback.EVENT.invoker()).interact(player, player.level(), InteractionHand.MAIN_HAND, entity, null)
         != InteractionResult.FAIL;
   }
}
