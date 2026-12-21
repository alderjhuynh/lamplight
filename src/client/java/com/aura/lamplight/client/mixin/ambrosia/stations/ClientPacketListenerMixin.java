package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.menu.MenuSession;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundMountScreenOpenPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
   @Shadow
   private ClientLevel level;

   @Inject(
      method = "handleOpenScreen",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/screens/MenuScreens;create(Lnet/minecraft/world/inventory/MenuType;Lnet/minecraft/client/Minecraft;ILnet/minecraft/network/chat/Component;)V"
      ),
      cancellable = true
   )
   private void stations$takeStationMenu(ClientboundOpenScreenPacket packet, CallbackInfo ci) {
      if (MenuSession.get().onOpenScreen(packet.getType(), packet.getContainerId())) {
         ci.cancel();
      }
   }

   @Inject(
      method = "handleMountScreenOpen",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"),
      cancellable = true,
      require = 0
   )
   private void stations$takeMountMenu(ClientboundMountScreenOpenPacket packet, CallbackInfo ci) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && this.level != null && MenuSession.get().onMountScreen(this.level.getEntity(packet.getEntityId()), player.containerMenu)) {
         ci.cancel();
      }
   }

   @Inject(
      method = "handleBlockEvent",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientLevel;blockEvent(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;II)V"
      ),
      cancellable = true,
      require = 0
   )
   private void stations$holdBlockEvent(ClientboundBlockEventPacket packet, CallbackInfo ci) {
      if (Motions.get().onBlockEvent(this.level, packet.getPos(), packet.getBlock(), packet.getB0(), packet.getB1())) {
         ci.cancel();
      }
   }

   @Inject(method = "handleContainerClose", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;clientSideCloseContainer()V"))
   private void stations$noteServerClose(ClientboundContainerClosePacket packet, CallbackInfo ci) {
      MenuSession.get().onServerClose();
   }

   @Inject(
      method = "handleContainerSetSlot",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;setItem(IILnet/minecraft/world/item/ItemStack;)V"),
      cancellable = true
   )
   private void stations$skipSlotBeyondStationMenu(ClientboundContainerSetSlotPacket packet, CallbackInfo ci) {
      if (MenuSession.get().beyondMenu(packet.getContainerId(), packet.getSlot())) {
         ci.cancel();
      }
   }

   @Inject(
      method = "handleContainerContent",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;initializeContents(ILjava/util/List;Lnet/minecraft/world/item/ItemStack;)V"
      ),
      cancellable = true
   )
   private void stations$fitContentsToStationMenu(ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
      if (MenuSession.get().fitContents(packet.containerId(), packet.stateId(), packet.items(), packet.carriedItem())) {
         ci.cancel();
      }
   }
}
