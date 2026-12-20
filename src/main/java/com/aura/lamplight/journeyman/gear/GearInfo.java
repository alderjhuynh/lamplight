package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.Journeyman;
import com.aura.lamplight.journeyman.ability.ToolClass;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public final class GearInfo {
	public static final TagKey<Item> HEAVY_WEAPONS = TagKey.create(Registries.ITEM, Journeyman.id("journeyman/heavy_weapons"));
	public static final TagKey<Item> LIGHT_WEAPONS = TagKey.create(Registries.ITEM, Journeyman.id("journeyman/light_weapons"));

	private static final Map<String, Integer> TIER = Map.ofEntries(
		Map.entry("wooden", 0),
		Map.entry("leather", 0),
		Map.entry("stone", 1),
		Map.entry("golden", 1),
		Map.entry("copper", 1),
		Map.entry("turtle", 1),
		Map.entry("chainmail", 2),
		Map.entry("iron", 3),
		Map.entry("diamond", 4),
		Map.entry("netherite", 5),
		Map.entry("rose_gold", 3));
	private static final Map<String, Double> ARMOR_WEIGHT = Map.of(
		"leather", 1.0, "turtle", 1.5, "golden", 1.8, "copper", 2.0, "chainmail", 2.2,
		"diamond", 2.6, "iron", 3.6, "netherite", 5.0, "rose_gold", 2.2);

	private GearInfo() {
	}

	public static GearKind kind(final ItemStack stack) {
		if (stack.isEmpty() || !stack.has(DataComponents.MAX_DAMAGE)) {
			return GearKind.NONE;
		}
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		if (equippable != null && equippable.slot().isArmor() && !stack.has(DataComponents.GLIDER)) {
			return GearKind.ARMOR;
		}
		Item item = stack.getItem();
		if (item instanceof BowItem || item instanceof CrossbowItem) {
			return GearKind.RANGED;
		}
		if (item instanceof FishingRodItem) {
			return GearKind.TOOL;
		}
		if (stack.has(DataComponents.WEAPON)) {
			return GearKind.WEAPON;
		}
		if (stack.has(DataComponents.TOOL)) {
			return GearKind.TOOL;
		}
		if (stack.has(DataComponents.BLOCKS_ATTACKS)) {
			return GearKind.SHIELD;
		}
		return GearKind.NONE;
	}

	public static @Nullable EquipmentSlot armorSlot(final ItemStack stack) {
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		return equippable != null && equippable.slot().isArmor() ? equippable.slot() : null;
	}

	public static WeightClass weightClass(final ItemStack stack) {
		GearKind kind = kind(stack);
		if (kind == GearKind.ARMOR) {
			String material = material(stack);
			if (material != null) {
				return material.equals("iron") || material.equals("netherite") ? WeightClass.HEAVY : WeightClass.LIGHT;
			}
			return armorPieceWeight(stack) >= 3.0 ? WeightClass.HEAVY : WeightClass.LIGHT;
		}
		if (stack.is(HEAVY_WEAPONS)) {
			return WeightClass.HEAVY;
		}
		if (stack.is(LIGHT_WEAPONS) || kind == GearKind.RANGED) {
			return WeightClass.LIGHT;
		}
		return attackSpeed(stack) < 1.3 ? WeightClass.HEAVY : WeightClass.LIGHT;
	}

	public static double armorPieceWeight(final ItemStack stack) {
		EquipmentSlot slot = armorSlot(stack);
		if (slot == null) {
			return 0.0;
		}
		String material = material(stack);
		double base = material != null ? ARMOR_WEIGHT.getOrDefault(material, 2.5) : 1.2 + 0.5 * materialTier(stack);
		double slotFactor = switch (slot) {
			case HEAD -> 1.0;
			case CHEST -> 1.6;
			case LEGS -> 1.4;
			case FEET -> 0.8;
			default -> 0.0;
		};
		return base * slotFactor;
	}

	public static int materialTier(final ItemStack stack) {
		String material = material(stack);
		if (material != null) {
			return TIER.get(material);
		}
		int durability = stack.getOrDefault(DataComponents.MAX_DAMAGE, 0);
		if (durability < 100) return 0;
		if (durability < 200) return 1;
		if (durability < 400) return 2;
		if (durability < 800) return 3;
		if (durability < 1800) return 4;
		return 5;
	}

	public static @Nullable String material(final ItemStack stack) {
		return material(BuiltInRegistries.ITEM.getKey(stack.getItem()));
	}

	public static @Nullable String material(final Identifier id) {
		String path = id.getPath();
		if (path.startsWith("rose_gold_")) {
			return "rose_gold";
		}
		int underscore = path.indexOf('_');
		if (underscore <= 0) {
			return null;
		}
		String prefix = path.substring(0, underscore);
		if (prefix.equals("gold")) {
			return "golden";
		}
		return TIER.containsKey(prefix) ? prefix : null;
	}

	public static double attackSpeed(final ItemStack stack) {
		double speed = Attributes.ATTACK_SPEED.value().getDefaultValue();
		ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
			if (entry.attribute().equals(Attributes.ATTACK_SPEED) && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) {
				speed += entry.modifier().amount();
			}
		}
		return speed;
	}
	
	public static boolean matches(final ItemStack stack, final ToolClass toolClass) {
		if (stack.isEmpty()) {
			return false;
		}
		return switch (toolClass) {
			case PICKAXE -> stack.is(ItemTags.PICKAXES);
			case AXE -> stack.is(ItemTags.AXES);
			case SHOVEL -> stack.is(ItemTags.SHOVELS);
			case LIGHT_WEAPON -> kind(stack) == GearKind.WEAPON && weightClass(stack) == WeightClass.LIGHT;
			case HEAVY_WEAPON -> kind(stack) == GearKind.WEAPON && weightClass(stack) == WeightClass.HEAVY;
			case RANGED -> kind(stack) == GearKind.RANGED;
		};
	}
}
