package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import com.aura.lamplight.journeyman.xp.XpGovernor;
import com.aura.lamplight.journeyman.xp.XpSource;
import com.aura.lamplight.journeyman.xp.XpTable;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
public abstract class GrindstoneResultSlotMixin {
	@Unique
	private static final ThreadLocal<Player> LAMPLIGHT$TAKER = new ThreadLocal<>();

	@Inject(method = "onTake", at = @At("HEAD"))
	private void lamplight$beginTake(final Player player, final ItemStack carried, final CallbackInfo ci) {
		LAMPLIGHT$TAKER.set(player);
		if (player instanceof ServerPlayer sp && JourneymanConfig.get().enabled) {
			SkillManager.award(sp, XpSource.GRINDSTONE, XpGovernor.Kind.ACTION, "grind", null, XpTable.GRINDSTONE, 1.0);
		}
	}

	@Inject(method = "onTake", at = @At("RETURN"))
	private void lamplight$endTake(final Player player, final ItemStack carried, final CallbackInfo ci) {
		LAMPLIGHT$TAKER.remove();
	}

	@ModifyReturnValue(method = "getExperienceAmount", at = @At("RETURN"))
	private int lamplight$refund(final int amount) {
		Player taker = LAMPLIGHT$TAKER.get();
		if (taker == null || amount <= 0 || !JourneymanConfig.get().enabled) {
			return amount;
		}
		return (int) Math.round(amount * (1.0 + Skills.stat(taker, Stat.DISENCHANT_REFUND_PCT)));
	}
}
