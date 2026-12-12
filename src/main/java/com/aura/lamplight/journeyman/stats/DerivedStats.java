package com.aura.lamplight.journeyman.stats;

import com.aura.lamplight.folio.attribute.FolioAttributes;
import com.aura.lamplight.journeyman.Journeyman;
import com.aura.lamplight.journeyman.gear.ArmorClass;
import com.aura.lamplight.journeyman.gear.GearInfo;
import com.aura.lamplight.journeyman.gear.GearKind;
import com.aura.lamplight.journeyman.gear.GearLoad;
import com.aura.lamplight.journeyman.gear.GearRequirements;
import com.aura.lamplight.journeyman.gear.WeightClass;
import com.aura.lamplight.journeyman.skill.Attr;
import com.aura.lamplight.journeyman.tree.Stat;
import com.aura.lamplight.journeyman.skill.Skills;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

public final class DerivedStats {
	private static final Holder<Attribute> MAX_MANA = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(FolioAttributes.MAX_MANA);
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private static final Identifier HEALTH = Journeyman.id("derived/max_health");
	private static final Identifier MANA = Journeyman.id("derived/max_mana");
	private static final Identifier SPEED = Journeyman.id("derived/move_speed");
	private static final Identifier ATTACK_SPEED = Journeyman.id("derived/attack_speed");
	private static final Identifier ARMOR_PENALTY = Journeyman.id("derived/armor_penalty");
	private static final Identifier TOUGHNESS_PENALTY = Journeyman.id("derived/toughness_penalty");
	private static final Identifier KNOCKBACK = Journeyman.id("derived/heavy_knockback");
	private static final Identifier FALL = Journeyman.id("derived/fall");
	private static final Identifier REACH = Journeyman.id("derived/heavy_reach");

	private DerivedStats() {
	}

	public static void refresh(final ServerPlayer player) {
		GearLoad.Loadout load = GearLoad.cached(player);

		set(player, Attributes.MAX_HEALTH, HEALTH, StatSheet.maxHealthBonus(player), AttributeModifier.Operation.ADD_VALUE);
		set(player, MAX_MANA, MANA, StatSheet.maxManaBonus(player), AttributeModifier.Operation.ADD_VALUE);
		set(player, Attributes.MOVEMENT_SPEED, SPEED,
			StatSheet.moveSpeedBonus(player) - load.overloadPenalty() * com.aura.lamplight.journeyman.JourneymanConfig.get().overloadMoveFactor,
			AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

		ItemStack held = player.getMainHandItem();
		GearKind kind = GearInfo.kind(held);
		boolean weapon = kind == GearKind.WEAPON;
		boolean light = weapon && GearInfo.weightClass(held) == WeightClass.LIGHT;
		double attackSpeed = StatSheet.attackSpeedBonus(player, light) + (light ? com.aura.lamplight.journeyman.ability.AbilityManager.flurryBonus(player) : 0.0);
		if (weapon) {
			attackSpeed -= GearRequirements.penalty(player, held) * 0.5;
		}
		set(player, Attributes.ATTACK_SPEED, ATTACK_SPEED, attackSpeed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		boolean heavyReach = weapon && !light && StatSheet.atLeast(player, Attr.STRENGTH, com.aura.lamplight.journeyman.JourneymanConfig.get().thresholdHigh);
		set(player, Attributes.ENTITY_INTERACTION_RANGE, REACH, heavyReach ? 0.5 : 0.0, AttributeModifier.Operation.ADD_VALUE);

		double armorLoss = 0.0;
		double toughnessLoss = 0.0;
		for (EquipmentSlot slot : ARMOR) {
			ItemStack piece = player.getItemBySlot(slot);
			double penalty = GearRequirements.penalty(player, piece);
			if (penalty <= 0.0) {
				continue;
			}
			double[] sums = new double[2];
			piece.forEachModifier(slot, (attribute, modifier) -> {
				if (modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
					if (attribute.equals(Attributes.ARMOR)) sums[0] += modifier.amount();
					else if (attribute.equals(Attributes.ARMOR_TOUGHNESS)) sums[1] += modifier.amount();
				}
			});
			armorLoss += sums[0] * penalty;
			toughnessLoss += sums[1] * penalty;
		}
		set(player, Attributes.ARMOR, ARMOR_PENALTY, -armorLoss, AttributeModifier.Operation.ADD_VALUE);
		set(player, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_PENALTY, -toughnessLoss, AttributeModifier.Operation.ADD_VALUE);

		set(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK,
			load.armorClass() == ArmorClass.HEAVY ? Skills.stat(player, Stat.HEAVYARMOR_KNOCKBACK_RESIST) : 0.0,
			AttributeModifier.Operation.ADD_VALUE);
		set(player, Attributes.FALL_DAMAGE_MULTIPLIER, FALL, StatSheet.fallDamageMultiplier(player) - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
	}

	public static void clear(final ServerPlayer player) {
		remove(player, Attributes.MAX_HEALTH, HEALTH);
		remove(player, MAX_MANA, MANA);
		remove(player, Attributes.MOVEMENT_SPEED, SPEED);
		remove(player, Attributes.ATTACK_SPEED, ATTACK_SPEED);
		remove(player, Attributes.ENTITY_INTERACTION_RANGE, REACH);
		remove(player, Attributes.ARMOR, ARMOR_PENALTY);
		remove(player, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_PENALTY);
		remove(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK);
		remove(player, Attributes.FALL_DAMAGE_MULTIPLIER, FALL);
	}

	private static void set(final ServerPlayer player, final Holder<Attribute> attribute, final Identifier id,
		final double amount, final AttributeModifier.Operation operation) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		AttributeModifier existing = instance.getModifier(id);
		if (Math.abs(amount) < 1.0E-6) {
			if (existing != null) {
				instance.removeModifier(id);
			}
			return;
		}
		if (existing != null && Math.abs(existing.amount() - amount) < 1.0E-6 && existing.operation() == operation) {
			return;
		}
		instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
	}

	private static void remove(final ServerPlayer player, final Holder<Attribute> attribute, final Identifier id) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance != null) {
			instance.removeModifier(id);
		}
	}
}
