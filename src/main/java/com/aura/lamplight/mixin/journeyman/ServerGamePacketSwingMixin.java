package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.ability.AbilityManager;
import com.aura.lamplight.journeyman.combat.CombatState;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketSwingMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "handleAnimate", at = @At("TAIL"))
	private void lamplight$swing(final ServerboundSwingPacket packet, final CallbackInfo ci) {
		CombatState.of(this.player).lastSwingTick = this.player.level().getGameTime();
		AbilityManager.onSwing(this.player);
	}
}
