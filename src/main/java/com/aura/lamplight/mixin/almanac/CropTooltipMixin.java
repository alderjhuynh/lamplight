package com.aura.lamplight.mixin.almanac;

import com.aura.lamplight.almanac.crop.CropTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(ItemStack.class)
public abstract class CropTooltipMixin {

	@Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
	private void almanac$cropSeasons(final Item.TooltipContext tooltipContext, final Player player,
			final TooltipFlag tooltipFlag, final CallbackInfoReturnable<List<Component>> cir) {
		final List<Component> lines = CropTooltip.linesFor((ItemStack) (Object) this);
		if (lines.isEmpty()) {
			return;
		}
		final List<Component> modified = new ArrayList<>(cir.getReturnValue());
		modified.addAll(Math.min(1, modified.size()), lines);
		cir.setReturnValue(modified);
	}
}
