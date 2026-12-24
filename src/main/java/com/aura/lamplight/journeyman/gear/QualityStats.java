package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.Journeyman;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

public final class QualityStats {
	public static final double GAP_FRACTION = 0.92;

	private record Baseline(double attack, double armor, double toughness, double toolSpeed) {
	}

	private static final Map<Item, Optional<Baseline>> NEXT_CACHE = new ConcurrentHashMap<>();
	private static final Map<String, String> NEXT_MATERIAL = Map.of(
		"rose_gold", "diamond",
		"wooden", "stone", "stone", "iron", "golden", "iron", "copper", "iron",
		"leather", "chainmail", "chainmail", "iron", "iron", "diamond", "diamond", "netherite");

	private QualityStats() {
	}

	public static double statBand(final ItemStack stack) {
		GearQuality quality = stack.get(JourneymanComponents.QUALITY);
		return quality == null ? 0.0 : JourneymanConfig.get().quality(quality.tier().ordinal());
	}

	public static void collect(final ItemStack stack, final EquipmentSlotGroup group, final BiConsumer<Holder<Attribute>, AttributeModifier> out) {
		GearQuality quality = stack.get(JourneymanComponents.QUALITY);
		if (quality == null) {
			return;
		}
		JourneymanConfig config = JourneymanConfig.get();
		double band = config.quality(quality.tier().ordinal());
		GearKind kind = GearInfo.kind(stack);
		EquipmentSlot natural = naturalSlot(stack, kind);
		if (natural == null || EquipmentSlotGroup.bySlot(natural) != group) {
			return;
		}
		String slotName = group.getSerializedName();

		double handling = Handling.amount(stack);
		Handling.Type type = Handling.type(stack);
		if (type == Handling.Type.ATTACK_SPEED) {
			emit(out, Attributes.ATTACK_SPEED, "attack_speed", slotName, handling, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		} else if (type == Handling.Type.BLOCK_REACH) {
			emit(out, Attributes.BLOCK_INTERACTION_RANGE, "block_reach", slotName, handling, AttributeModifier.Operation.ADD_VALUE);
		}
		if (kind == GearKind.ARMOR && quality.hardened()) {
			emit(out, Attributes.ARMOR_TOUGHNESS, "hardened", slotName, config.hardenedToughness, AttributeModifier.Operation.ADD_VALUE);
		}

		if (band == 0.0) {
			return;
		}
		Baseline own = baseline(stack);
		Baseline next = next(stack.getItem());

		if (kind == GearKind.WEAPON || kind == GearKind.TOOL) {
			emit(out, Attributes.ATTACK_DAMAGE, "attack_damage", slotName, bonus(own.attack, next == null ? -1 : next.attack, band));
		}
		if (kind == GearKind.ARMOR) {
			emit(out, Attributes.ARMOR, "armor", slotName, bonus(own.armor, next == null ? -1 : next.armor, band));
			emit(out, Attributes.ARMOR_TOUGHNESS, "toughness", slotName, bonus(own.toughness, next == null ? -1 : next.toughness, band));
		}
		if ((kind == GearKind.TOOL || kind == GearKind.WEAPON) && own.toolSpeed > 0) {
			emit(out, Attributes.MINING_EFFICIENCY, "mining_efficiency", slotName, bonus(own.toolSpeed, next == null ? -1 : next.toolSpeed, band));
		}
	}

	private static void emit(final BiConsumer<Holder<Attribute>, AttributeModifier> out, final Holder<Attribute> attribute,
		final String name, final String slot, final double amount) {
		emit(out, attribute, name, slot, amount, AttributeModifier.Operation.ADD_VALUE);
	}

	private static void emit(final BiConsumer<Holder<Attribute>, AttributeModifier> out, final Holder<Attribute> attribute,
		final String name, final String slot, final double amount, final AttributeModifier.Operation operation) {
		if (Math.abs(amount) < 1.0E-4) {
			return;
		}
		out.accept(attribute, new AttributeModifier(
			Journeyman.id("quality/" + name + "/" + slot), amount, operation));
	}

	private static @Nullable EquipmentSlot naturalSlot(final ItemStack stack, final GearKind kind) {
		return switch (kind) {
			case ARMOR -> GearInfo.armorSlot(stack);
			case WEAPON, TOOL -> EquipmentSlot.MAINHAND;
			default -> null;
		};
	}

	static double bonus(final double base, final double next, final double band) {
		double raw = base * band;
		if (raw <= 0.0 || next < 0.0) {
			return raw;
		}
		if (next <= base) {
			return 0.0;
		}
		return Math.min(raw, GAP_FRACTION * (next - base));
	}

	private static Baseline baseline(final ItemStack stack) {
		double attack = 0;
		double armor = 0;
		double toughness = 0;
		ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		for (ItemAttributeModifiers.Entry e : modifiers.modifiers()) {
			if (e.modifier().operation() != AttributeModifier.Operation.ADD_VALUE) {
				continue;
			}
			if (e.attribute().equals(Attributes.ATTACK_DAMAGE)) attack += e.modifier().amount();
			else if (e.attribute().equals(Attributes.ARMOR)) armor += e.modifier().amount();
			else if (e.attribute().equals(Attributes.ARMOR_TOUGHNESS)) toughness += e.modifier().amount();
		}
		return new Baseline(attack, armor, toughness, toolSpeed(stack.get(DataComponents.TOOL)));
	}

	private static double toolSpeed(final @Nullable Tool tool) {
		if (tool == null) {
			return 0.0;
		}
		double best = 0.0;
		for (Tool.Rule rule : tool.rules()) {
			if (rule.speed().isPresent() && rule.correctForDrops().orElse(true)) {
				best = Math.max(best, rule.speed().get());
			}
		}
		return best;
	}

	private static @Nullable Baseline next(final Item item) {
		return NEXT_CACHE.computeIfAbsent(item, QualityStats::computeNext).orElse(null);
	}

	private static Optional<Baseline> computeNext(final Item item) {
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		String path = id.getPath();
		int underscore = path.startsWith("rose_gold_") ? "rose_gold".length() : path.indexOf('_');
		if (underscore <= 0) {
			return Optional.empty();
		}
		String nextMaterial = NEXT_MATERIAL.get(path.substring(0, underscore));
		if (nextMaterial == null) {
			return Optional.empty();
		}
		Identifier nextId = Identifier.fromNamespaceAndPath(id.getNamespace(), nextMaterial + path.substring(underscore));
		return BuiltInRegistries.ITEM.getOptional(nextId).map(next -> baseline(next.getDefaultInstance()));
	}
}
