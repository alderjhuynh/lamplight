package com.aura.lamplight.client.mixin.almanac;

import com.aura.lamplight.almanac.client.tint.SeasonalTint;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(BlockColors.class)
public abstract class BlockColorsMixin {

	@Inject(method = "createDefault", at = @At("RETURN"))
	private static void almanac$seasonalBirch(final CallbackInfoReturnable<BlockColors> cir) {
		cir.getReturnValue().register(List.of(SeasonalTint.birchLeaves()), Blocks.BIRCH_LEAVES);
	}
}
