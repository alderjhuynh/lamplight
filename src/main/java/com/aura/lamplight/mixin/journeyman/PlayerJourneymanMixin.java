package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.stats.StatSheet;
import com.aura.lamplight.journeyman.tree.Stat;
import com.aura.lamplight.journeyman.xp.XpGovernor;
import com.aura.lamplight.journeyman.xp.XpSource;
import com.aura.lamplight.journeyman.xp.XpTable;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerJourneymanMixin {
	@ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
	private float lamplight$hungerUsage(final float amount) {
		if ((Object) this instanceof ServerPlayer player && JourneymanConfig.get().enabled) {
			return (float) (amount * StatSheet.hungerScale(player));
		}
		return amount;
	}

	@ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
	private float lamplight$gatherSpeed(final float speed, final BlockState state) {
		Player self = (Player) (Object) this;
		if (!JourneymanConfig.get().enabled || speed <= 1.0F) {
			return speed;
		}
		double bonus;
		if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
			bonus = Skills.stat(self, Stat.MINING_SPEED_PCT);
		} else if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
			bonus = Skills.stat(self, Stat.CHOPPING_SPEED_PCT);
		} else if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
			bonus = Skills.stat(self, Stat.DIGGING_SPEED_PCT);
		} else {
			return speed;
		}
		return (float) (speed * (1.0 + StatSheet.gatherSpeedBase(self) + bonus));
	}

	@Inject(method = "onEnchantmentPerformed", at = @At("HEAD"))
	private void lamplight$enchantXp(final ItemStack stack, final int cost, final CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player && JourneymanConfig.get().enabled) {
			SkillManager.award(player, XpSource.ENCHANTING, XpGovernor.Kind.ACTION, "enchant", null, XpTable.enchant(cost), 1.0);
		}
	}

	@ModifyVariable(method = "onEnchantmentPerformed", at = @At("HEAD"), argsOnly = true)
	private int lamplight$enchantCost(final int cost) {
		if ((Object) this instanceof ServerPlayer player && JourneymanConfig.get().enabled) {
			return Math.max(0, (int) Math.round(cost * StatSheet.enchantCostScale(player)));
		}
		return cost;
	}
}
