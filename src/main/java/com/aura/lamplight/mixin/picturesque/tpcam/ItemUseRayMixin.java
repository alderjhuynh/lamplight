package com.aura.lamplight.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.TpcamServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemUseRayMixin {
	@Inject(method = "getPlayerPOVHitResult", at = @At("HEAD"), cancellable = true)
	private static void tpcam$useRay(Level level, Player player, ClipContext.Fluid fluid,
			CallbackInfoReturnable<BlockHitResult> cir) {
		if (player instanceof ServerPlayer serverPlayer) {
			BlockHitResult hit = TpcamServer.clipUseRay(serverPlayer, fluid);
			if (hit != null) {
				cir.setReturnValue(hit);
			}
		}
	}
}
