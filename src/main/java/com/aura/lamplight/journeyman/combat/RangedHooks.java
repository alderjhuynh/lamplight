package com.aura.lamplight.journeyman.combat;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.ability.Abilities;
import com.aura.lamplight.journeyman.ability.AbilityManager;
import com.aura.lamplight.journeyman.gear.GearInfo;
import com.aura.lamplight.journeyman.gear.GearKind;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class RangedHooks {
	private static final String PROCESSED = "lamplight_ranged_processed";

	private RangedHooks() {
	}

	public static void initialize() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof AbstractArrow arrow && arrow.getOwner() instanceof ServerPlayer player && JourneymanConfig.get().enabled) {
				onArrowSpawn(player, arrow);
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
			if (taken > 0.0F && source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getOwner() instanceof ServerPlayer shooter
				&& victim.level() instanceof ServerLevel level && JourneymanConfig.get().enabled) {
				onArrowHit(level, shooter, arrow, victim);
			}
		});
	}

	private static void onArrowSpawn(final ServerPlayer player, final AbstractArrow arrow) {
		if (arrow.tickCount > 0 || arrow.entityTags().contains(PROCESSED)) {
			return;
		}
		ItemStack held = player.getMainHandItem();
		if (GearInfo.kind(held) != GearKind.RANGED) {
			held = player.getOffhandItem();
			if (GearInfo.kind(held) != GearKind.RANGED) {
				return;
			}
		}
		arrow.addTag(PROCESSED);
		double speed = Skills.stat(player, Stat.PROJECTILE_SPEED_PCT);
		if (speed > 0.0) {
			arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1.0 + speed));
		}
		int pierce = (int) Skills.stat(player, Stat.PIERCE_LEVEL);
		if (pierce > 0) {
			ArrowTweaks.addPierce(arrow, pierce);
		}
		AbilityManager.onArrowLoad(player, arrow);
	}

	private static void onArrowHit(final ServerLevel level, final ServerPlayer shooter, final AbstractArrow arrow, final LivingEntity victim) {
		if (arrow.entityTags().contains(Abilities.IMPACT_TAG)) {
			Abilities.impact(level, victim, shooter);
		}
		double recovery = Skills.stat(shooter, Stat.ARROW_RECOVERY_CHANCE);
		if (recovery > 0.0 && arrow.pickup == AbstractArrow.Pickup.ALLOWED && shooter.getRandom().nextDouble() < recovery) {
			Entity drop = new ItemEntity(level, victim.getX(), victim.getY(0.5), victim.getZ(), new ItemStack(Items.ARROW));
			level.addFreshEntity(drop);
		}
	}
}
