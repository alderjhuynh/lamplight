package com.aura.lamplight.mixin.almanac;

import com.aura.lamplight.almanac.crop.CropTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import java.util.ArrayList;
import java.util.List;

@Mixin(ItemStack.class)
public abstract class CropTooltipMixin {

	@ModifyReturnValue(method = "getTooltipLines", at = @At("RETURN"))
	private List<Component> almanac$cropSeasons(final List<Component> original, final Item.TooltipContext tooltipContext,
			final Player player, final TooltipFlag tooltipFlag) {
		final List<Component> lines = CropTooltip.linesFor((ItemStack) (Object) this);
		if (lines.isEmpty()) {
			return original;
		}
		final List<Component> modified = new ArrayList<>(original);
		modified.addAll(Math.min(1, modified.size()), lines);
		return modified;
	}
}
