package com.aura.lamplight.harbinger.boss;

import com.aura.lamplight.harbinger.Harbinger;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

public record BossScaling(
		double healthPerOmenLevel,
		double healthPerExtraPlayer,
		double damagePerOmenLevel,
		double damagePerExtraPlayer,
		int maxCountedPlayers,
		int maxOmenLevel) {

	public static final Identifier HEALTH_MODIFIER_ID = Harbinger.id("boss_omen_scaling_health");
	public static final Identifier DAMAGE_MODIFIER_ID = Harbinger.id("boss_omen_scaling_damage");

	public static final double PLAYER_COUNT_RADIUS = 64.0;

	public static final BossScaling NONE = new BossScaling(0.0, 0.0, 0.0, 0.0, 1, 1);

	public double healthMultiplier(int omenLevel, int playerCount) {
		return 1.0 + this.healthPerOmenLevel * extraLevels(omenLevel) + this.healthPerExtraPlayer * extraPlayers(playerCount);
	}

	public double damageMultiplier(int omenLevel, int playerCount) {
		return 1.0 + this.damagePerOmenLevel * extraLevels(omenLevel) + this.damagePerExtraPlayer * extraPlayers(playerCount);
	}

	private int extraLevels(int omenLevel) {
		return Mth.clamp(omenLevel, 1, Math.max(1, this.maxOmenLevel)) - 1;
	}

	private int extraPlayers(int playerCount) {
		return Mth.clamp(playerCount, 1, Math.max(1, this.maxCountedPlayers)) - 1;
	}

	public void apply(Mob boss, int omenLevel, int playerCount) {
		addMultiplier(boss, Attributes.MAX_HEALTH, HEALTH_MODIFIER_ID, this.healthMultiplier(omenLevel, playerCount));
		addMultiplier(boss, Attributes.ATTACK_DAMAGE, DAMAGE_MODIFIER_ID, this.damageMultiplier(omenLevel, playerCount));
	}

	private static void addMultiplier(Mob boss, Holder<Attribute> attribute, Identifier id, double multiplier) {
		AttributeInstance instance = boss.getAttribute(attribute);
		if (instance != null) {
			instance.addOrReplacePermanentModifier(
					new AttributeModifier(id, multiplier - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}

	public static int countNearbyPlayers(ServerLevel level, Vec3 center) {
		double radiusSqr = PLAYER_COUNT_RADIUS * PLAYER_COUNT_RADIUS;
		int count = 0;
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && !player.isCreative() && player.position().distanceToSqr(center) <= radiusSqr) {
				count++;
			}
		}
		return Math.max(1, count);
	}
}
