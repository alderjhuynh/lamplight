package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.api.client.ITpcam;
import com.aura.lamplight.picturesque.tpcam.api.client.ITpcamCamera;
import com.aura.lamplight.picturesque.tpcam.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.world.entity.Relative;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin extends ClientCommonPacketListenerImpl {
   private ClientPacketListenerMixin(Minecraft minecraft, Connection connection, CommonListenerCookie commonListenerCookie) {
      super(minecraft, connection, commonListenerCookie);
   }

   @Inject(at = @At("TAIL"), method = "handleLogin")
   private void handleLogin(CallbackInfo ci) {
      ITpcam.getInstance().resetState();
   }

   @Inject(at = @At("HEAD"), method = "handleRespawn")
   private void handleRespawn(ClientboundRespawnPacket packet, CallbackInfo ci) {
      if (!packet.shouldKeep((byte)3)) {
         ITpcam.getInstance().resetState();
      }
   }

   @Inject(
      method = "handleMovePlayer",
      at = @At(
         value = "INVOKE",
         target = "net/minecraft/network/protocol/PacketUtils.ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
         shift = Shift.AFTER
      )
   )
   private void handleMovePlayer(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
      ITpcam instance = ITpcam.getInstance();
      if (instance.isTpcam() && Config.CLIENT.getCameraConfig().isCameraOrientedOnTeleport()) {
         LocalPlayer player = this.minecraft.player;
         boolean isRelativeXRot = packet.relatives().contains(Relative.X_ROT);
         boolean isRelativeYRot = packet.relatives().contains(Relative.Y_ROT);
         if (isRelativeXRot && packet.change().xRot() != 0.0F || !isRelativeXRot && player.getXRot() != packet.change().xRot()) {
            ITpcamCamera camera = instance.getCamera();
            camera.setXRot(isRelativeXRot ? camera.getXRot() + packet.change().xRot() : packet.change().xRot());
         }

         if (isRelativeYRot && packet.change().yRot() != 0.0F || !isRelativeYRot && player.getYRot() != packet.change().yRot()) {
            ITpcamCamera camera = instance.getCamera();
            camera.setYRot(isRelativeYRot ? camera.getYRot() + packet.change().yRot() : packet.change().yRot());
         }
      }
   }
}
