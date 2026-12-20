package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Repairable;
import org.jspecify.annotations.Nullable;

public final class Salvage {
	private Salvage() {
	}

	public static boolean unlocked(final Player player) {
		return Skills.stat(player, Stat.SALVAGE_UNLOCK) > 0.0;
	}

	public static boolean isSalvageable(final Player player, final ItemStack stack) {
		if (stack.isEmpty() || !unlocked(player) || !GearInfo.kind(stack).hasQuality()
			|| EnchantmentHelper.hasAnyEnchantments(stack)) {
			return false;
		}
		return materialOf(stack) != null;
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
		if (kind == GearKind.SHIELD) {
			return 3;
		}
		if (kind == GearKind.RANGED) {
			return 2;
		}
		String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		if (path.endsWith("pickaxe") || path.endsWith("_axe")) return 3;
		if (path.endsWith("shovel")) return 1;
		if (path.endsWith("hoe")) return 2;
		if (path.contains("greatsword")) return 5;
		if (path.contains("scythe")) return 3;
		if (path.endsWith("dagger")) return 1;
		if (path.endsWith("fishing_rod")) return 2;
		if (path.equals("trident") || path.equals("shears")) return 2;
		return 2;
	}

	public static ItemStack result(final Player player, final ItemStack input, final ItemStack other) {
		if (!input.isEmpty() && !other.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack target = input.isEmpty() ? other : input;
		if (!isSalvageable(player, target)) {
			return ItemStack.EMPTY;
		}
		Item material = materialOf(target);
		if (material == null) {
			return ItemStack.EMPTY;
		}
		JourneymanConfig c = JourneymanConfig.get();
		double yield = Math.min(c.salvageMaxYield, c.salvageBaseYield + Skills.stat(player, Stat.SALVAGE_YIELD_PCT));
		GearQuality quality = target.get(JourneymanComponents.QUALITY);
		int tier = quality == null ? Quality.PLAIN.ordinal() : quality.tier().ordinal();
		yield = Math.max(0.0, yield + c.salvageQuality(tier));
		int units = baseUnits(target);
		int max = Math.max(1, target.getMaxDamage());
		double condition = Math.max(0.1, 1.0 - target.getDamageValue() / (double) max);
		int count = (int) Math.round(units * yield * condition);
		count = Math.max(1, Math.min(units, count));
		return new ItemStack(material, count);
	}

	private static @Nullable Item materialOf(final ItemStack stack) {
		Repairable repairable = stack.get(DataComponents.REPAIRABLE);
		if (repairable != null && repairable.items().isBound()) {
			for (Holder<Item> holder : repairable.items()) {
				return holder.value();
			}
		}
		Item item = stack.getItem();
		if (item instanceof BowItem || item instanceof CrossbowItem || item instanceof FishingRodItem) {
			return Items.STICK;
		}
		if (item instanceof ShieldItem) {
			return Items.OAK_PLANKS;
		}
		if (stack.is(Items.SHEARS)) {
			return Items.IRON_INGOT;
		}
		if (stack.is(Items.TRIDENT)) {
			return Items.PRISMARINE_SHARD;
		}
		String material = GearInfo.material(stack);
		if (material == null) {
			return null;
		}
		return switch (material) {
			case "wooden" -> Items.OAK_PLANKS;
			case "stone" -> Items.COBBLESTONE;
			case "copper" -> Items.COPPER_INGOT;
			case "iron" -> Items.IRON_INGOT;
			case "golden" -> Items.GOLD_INGOT;
			case "diamond" -> Items.DIAMOND;
			case "netherite" -> Items.NETHERITE_INGOT;
			case "leather" -> Items.LEATHER;
			case "turtle" -> Items.TURTLE_SCUTE;
			case "chainmail" -> Items.IRON_INGOT;
			default -> null;
		};
	}
}
