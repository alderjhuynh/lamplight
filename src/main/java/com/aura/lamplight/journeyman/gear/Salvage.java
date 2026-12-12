package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jspecify.annotations.Nullable;

public final class Salvage {
	private Salvage() {
	}

	public static boolean unlocked(final Player player) {
		return Skills.stat(player, Stat.SALVAGE_UNLOCK) > 0.0;
	}

	static int baseUnits(final ItemStack stack) {
		GearKind kind = GearInfo.kind(stack);
		if (kind == GearKind.ARMOR) {
			EquipmentSlot slot = GearInfo.armorSlot(stack);
			return slot == null ? 4 : switch (slot) {
				case HEAD -> 5;
				case CHEST -> 8;
				case LEGS -> 7;
				default -> 4;
			};
		}
		String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		if (path.endsWith("pickaxe") || path.endsWith("_axe")) return 3;
		if (path.endsWith("shovel")) return 1;
		if (path.endsWith("hoe")) return 2;
		if (path.contains("greatsword")) return 5;
		if (path.contains("scythe")) return 3;
		if (path.endsWith("dagger")) return 1;
		return kind == GearKind.WEAPON ? 2 : 2;
	}

	public static ItemStack result(final Player player, final ItemStack input, final ItemStack other) {
		if (!other.isEmpty() || input.isEmpty() || !unlocked(player) || !GearInfo.kind(input).hasQuality()
			|| EnchantmentHelper.hasAnyEnchantments(input)) {
			return ItemStack.EMPTY;
		}
		Item material = materialOf(input);
		if (material == null) {
			return ItemStack.EMPTY;
		}
		JourneymanConfig c = JourneymanConfig.get();
		double yield = Math.min(c.salvageMaxYield, c.salvageBaseYield + Skills.stat(player, Stat.SALVAGE_YIELD_PCT));
		int max = Math.max(1, input.getMaxDamage());
		double condition = Math.max(0.1, 1.0 - input.getDamageValue() / (double) max);
		int count = (int) Math.floor(baseUnits(input) * yield * condition);
		return count <= 0 ? ItemStack.EMPTY : new ItemStack(material, count);
	}

	private static @Nullable Item materialOf(final ItemStack stack) {
		Repairable repairable = stack.get(DataComponents.REPAIRABLE);
		if (repairable == null) {
			return null;
		}
		for (Holder<Item> holder : repairable.items()) {
			return holder.value();
		}
		return null;
	}
}
