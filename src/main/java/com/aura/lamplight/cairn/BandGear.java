package com.aura.lamplight.cairn;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class BandGear {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final String[] SUFFIX = {"helmet", "chestplate", "leggings", "boots"};

	private BandGear() {
	}

	public static void apply(Mob mob, int band) {
		if (!(mob instanceof Zombie) && !(mob instanceof AbstractSkeleton)) {
			return;
		}
		CairnConfig cfg = CairnConfig.get();
		double chance = cfg.at(cfg.gearChance, band);
		if (chance <= 0.0) {
			return;
		}
		RandomSource random = mob.getRandom();

		String material = cfg.atString(cfg.gearMaterial, band);
		if (!material.isBlank()) {
			for (int i = 0; i < ARMOR.length; i++) {
				if (mob.getItemBySlot(ARMOR[i]).isEmpty() && random.nextDouble() < chance) {
					Item item = armorItem(material, SUFFIX[i]);
					if (item != null) {
						mob.setItemSlot(ARMOR[i], new ItemStack(item));
					}
				}
			}
		}

		String weapon = cfg.atString(cfg.gearWeapon, band);
		if (mob instanceof Zombie && !weapon.isBlank() && mob.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()
				&& random.nextDouble() < chance) {
			Identifier id = Identifier.tryParse(weapon);
			Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
			if (item != null) {
				mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
			}
		}
	}

	private static Item armorItem(String material, String suffix) {
		Identifier base = Identifier.tryParse(material);
		if (base == null) {
			return null;
		}
		Identifier id = Identifier.fromNamespaceAndPath(base.getNamespace(), base.getPath() + "_" + suffix);
		return BuiltInRegistries.ITEM.getOptional(id).orElse(null);
	}
}
