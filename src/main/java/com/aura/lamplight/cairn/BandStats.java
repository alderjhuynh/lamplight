package com.aura.lamplight.cairn;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class BandStats {
	private static final Identifier HEALTH_ID = Cairn.id("band_health");
	private static final Identifier DAMAGE_ID = Cairn.id("band_damage");
	private static final Identifier SPEED_ID = Cairn.id("band_speed");
	private static final Identifier KNOCKBACK_ID = Cairn.id("band_knockback");

	private BandStats() {
	}

	public static void apply(Mob mob, int band) {
		float oldMax = mob.getMaxHealth();
		float fraction = oldMax > 0.0F ? mob.getHealth() / oldMax : 1.0F;
		write(mob, band, true);
		mob.setHealth(mob.getMaxHealth() * fraction);
	}

	public static void ensure(Mob mob, int band) {
		write(mob, band, false);
	}

	public static double damageMultiplier(int band) {
		return CairnConfig.get().at(CairnConfig.get().damageMultiplier, band);
	}

	private static void write(Mob mob, int band, boolean replace) {
		CairnConfig cfg = CairnConfig.get();
		put(mob, Attributes.MAX_HEALTH, HEALTH_ID, cfg.at(cfg.healthMultiplier, band) - 1.0,
			AttributeModifier.Operation.ADD_MULTIPLIED_BASE, replace);
		put(mob, Attributes.ATTACK_DAMAGE, DAMAGE_ID, cfg.at(cfg.damageMultiplier, band) - 1.0,
			AttributeModifier.Operation.ADD_MULTIPLIED_BASE, replace);
		put(mob, Attributes.MOVEMENT_SPEED, SPEED_ID, cfg.at(cfg.speedMultiplier, band) - 1.0,
			AttributeModifier.Operation.ADD_MULTIPLIED_BASE, replace);
		put(mob, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID, cfg.at(cfg.knockbackResistance, band),
			AttributeModifier.Operation.ADD_VALUE, replace);
	}

	private static void put(Mob mob, Holder<Attribute> attribute, Identifier id, double amount,
			AttributeModifier.Operation operation, boolean replace) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		if (replace) {
			instance.removeModifier(id);
		} else if (instance.hasModifier(id)) {
			return;
		}
		if (amount != 0.0) {
			instance.addPermanentModifier(new AttributeModifier(id, amount, operation));
		}
	}
}
