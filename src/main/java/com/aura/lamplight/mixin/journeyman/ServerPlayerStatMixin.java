package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.xp.XpHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerStatMixin {
	@Inject(method = "awardStat", at = @At("HEAD"))
	private void lamplight$statToXp(final Stat<?> stat, final int count, final CallbackInfo ci) {
		XpHooks.onStat((ServerPlayer) (Object) this, stat, count);
	}
}
