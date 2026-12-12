package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.stats.StatSheet;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantQualityMixin {
	@Shadow
	private net.minecraft.world.Container enchantSlots;

	@Inject(method = "clickMenuButton", at = @At("RETURN"))
	private void lamplight$qualityRoll(final Player player, final int buttonId, final CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValue() || !(player instanceof ServerPlayer serverPlayer) || !JourneymanConfig.get().enabled) {
			return;
		}
		double chance = StatSheet.enchantQualityChance(serverPlayer);
		if (chance <= 0.0 || serverPlayer.getRandom().nextDouble() >= chance) {
			return;
		}
		ItemStack stack = this.enchantSlots.getItem(0);
		if (stack.isEmpty() || stack.is(Items.ENCHANTED_BOOK)) {
			return;
		}
		ItemEnchantments current = EnchantmentHelper.getEnchantmentsForCrafting(stack);
		List<Holder<Enchantment>> upgradeable = new ArrayList<>();
		for (Holder<Enchantment> holder : current.keySet()) {
			if (current.getLevel(holder) < holder.value().getMaxLevel()) {
				upgradeable.add(holder);
			}
		}
		if (upgradeable.isEmpty()) {
			return;
		}
		Holder<Enchantment> pick = upgradeable.get(serverPlayer.getRandom().nextInt(upgradeable.size()));
		int level = current.getLevel(pick) + 1;
		EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(pick, level));
		serverPlayer.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("journeyman.message.enchant_quality"));
	}
}
