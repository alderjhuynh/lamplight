package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.arcanum.synergy.SynergyTooltip;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.GearTooltip;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Gear stat block + the "Hold Alt for details" hint. Priority 3000 so it runs after arcanum's tooltip
 * handler (which writes the synergy block and its own hint) and before the maker line (5000).
 * Stats are hidden unless Alt is held; the hint is skipped when arcanum already shows one.
 */
@Mixin(value = ItemStack.class, priority = 3000)
public abstract class ItemStackGearTooltipMixin {

	@ModifyReturnValue(method = "getTooltipLines", at = @At("RETURN"))
	private List<Component> lamplight$gearStats(final List<Component> original, final Item.TooltipContext context,
		final @Nullable Player player, final TooltipFlag flag) {
		if (original.isEmpty() || !JourneymanConfig.get().enabled) {
			return original;
		}
		ItemStack self = (ItemStack) (Object) this;
		List<Component> stats = GearTooltip.statLines(self, player);
		if (stats.isEmpty()) {
			return original;
		}
		boolean alt = GearTooltip.isAltDown();
		if (!alt && SynergyTooltip.rendersHint(self, player)) {
			return original;
		}
		List<Component> lines = new ArrayList<>(original);
		lines.add(CommonComponents.EMPTY);
		if (alt) {
			lines.addAll(stats);
		} else {
			lines.add(GearTooltip.altHint());
		}
		return lines;
	}
}
