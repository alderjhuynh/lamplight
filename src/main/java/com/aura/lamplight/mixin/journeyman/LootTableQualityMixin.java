package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.QualityMastery;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

/**
 * Every loot table path (chests, mob drops, fishing, barter, mob equipment) funnels through
 * getRandomItemsRaw, so wrapping its output gives all found gear a quality. Stamping happens
 * after the table's own functions, and is a no-op on stacks that already have a quality
 * (nested tables wrap more than once).
 */
@Mixin(LootTable.class)
public abstract class LootTableQualityMixin {

	@ModifyVariable(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
		at = @At("HEAD"), argsOnly = true)
	private Consumer<ItemStack> lamplight$stampFoundGear(final Consumer<ItemStack> output, final LootContext context,
		final Consumer<ItemStack> originalOutput) {
		JourneymanConfig config = JourneymanConfig.get();
		if (!config.enabled || !config.qualityOnLoot) {
			return output;
		}
		return stack -> output.accept(QualityMastery.stampFound(stack, context.getRandom()));
	}
}
