package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FishingHook.class)
public abstract class FishingHookSpeedMixin {
	@Shadow
	private int timeUntilLured;
	@Shadow
	private int timeUntilHooked;
	@Shadow
	public abstract Player getPlayerOwner();

	@Inject(method = "catchingFish", at = @At("HEAD"))
	private void lamplight$fasterBites(final BlockPos pos, final CallbackInfo ci) {
		Player owner = this.getPlayerOwner();
		if (owner == null || !JourneymanConfig.get().enabled) {
			return;
		}
		double speed = Skills.stat(owner, Stat.FISHING_SPEED_PCT);
		if (speed <= 0.0 || owner.getRandom().nextDouble() >= Math.min(1.0, speed)) {
			return;
		}
		if (this.timeUntilHooked > 1) {
			this.timeUntilHooked--;
		} else if (this.timeUntilLured > 1) {
			this.timeUntilLured--;
		}
	}
}
