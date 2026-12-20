package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.gear.GearTooltip;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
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
 * Appends the "Made by ..." line after everything else on the tooltip. Kept in its own
 * mixin with a high priority so it runs after the other getTooltipLines handlers.
 */
@Mixin(value = ItemStack.class, priority = 5000)
public abstract class ItemStackMakerTooltipMixin {

	@ModifyReturnValue(method = "getTooltipLines", at = @At("RETURN"))
	private List<Component> lamplight$makerLine(final List<Component> original, final Item.TooltipContext context,
		final @Nullable Player player, final TooltipFlag flag) {
		if (original.isEmpty()) {
			return original;
		}
		Component maker = GearTooltip.makerLine((ItemStack) (Object) this);
		if (maker == null) {
			return original;
		}
		List<Component> lines = new ArrayList<>(original);
		lines.add(maker);
		return lines;
	}
}
