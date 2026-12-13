package com.aura.lamplight.armory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record ArmorLoadout(String name, List<ItemStack> armor) {
	public static final List<EquipmentSlot> SLOTS = List.of(
			EquipmentSlot.HEAD,
			EquipmentSlot.CHEST,
			EquipmentSlot.LEGS,
			EquipmentSlot.FEET);
	public static final int SLOT_COUNT = SLOTS.size();

	public static final Codec<ArmorLoadout> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.optionalFieldOf("name", "").forGetter(ArmorLoadout::name),
			ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("armor", List.of()).forGetter(ArmorLoadout::armor)
	).apply(instance, ArmorLoadout::new));

	public ArmorLoadout {
		List<ItemStack> normalized = new ArrayList<>(SLOT_COUNT);
		for (int i = 0; i < SLOT_COUNT; i++) {
			ItemStack stack = i < armor.size() && armor.get(i) != null ? armor.get(i) : ItemStack.EMPTY;
			normalized.add(stack.copy());
		}
		armor = List.copyOf(normalized);
		if (name == null) {
			name = "";
		}
	}

	public static ArmorLoadout empty(int index) {
		return new ArmorLoadout("Loadout " + (index + 1), emptyArmor());
	}

	public static List<ItemStack> emptyArmor() {
		List<ItemStack> armor = new ArrayList<>(SLOT_COUNT);
		for (int i = 0; i < SLOT_COUNT; i++) {
			armor.add(ItemStack.EMPTY);
		}
		return List.copyOf(armor);
	}

	public ArmorLoadout withName(String name) {
		return new ArmorLoadout(name, armor);
	}

	public ArmorLoadout withArmor(List<ItemStack> armor) {
		return new ArmorLoadout(name, armor);
	}
}
