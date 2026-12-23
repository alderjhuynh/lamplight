package com.aura.lamplight.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.TpcamServer;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class UseRayLifetimeMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "handleUseItem", at = @At("RETURN"))
	private void tpcam$afterUseItem(ServerboundUseItemPacket packet, CallbackInfo ci) {
		TpcamServer.clearUseRay(this.player);
	}

	@Inject(method = "handleUseItemOn", at = @At("RETURN"))
	private void tpcam$afterUseItemOn(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
		TpcamServer.clearUseRay(this.player);
	}
}
