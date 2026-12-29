package com.aura.lamplight.journeyman.combat;

import com.aura.lamplight.arcanum.server.RebuildHandler;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.ability.AbilityManager;
import com.aura.lamplight.journeyman.gear.ArmorClass;
import com.aura.lamplight.journeyman.gear.GearInfo;
import com.aura.lamplight.journeyman.gear.GearKind;
import com.aura.lamplight.journeyman.gear.GearQuality;
import com.aura.lamplight.journeyman.gear.GearRequirements;
import com.aura.lamplight.journeyman.gear.Handling;
import com.aura.lamplight.journeyman.gear.QualityStats;
import com.aura.lamplight.journeyman.gear.JourneymanComponents;
import com.aura.lamplight.journeyman.gear.WeightClass;
import com.aura.lamplight.journeyman.mana.ManaSources;
import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.stats.StatSheet;
import com.aura.lamplight.journeyman.tree.Stat;
import com.aura.lamplight.journeyman.xp.XpGovernor;
import com.aura.lamplight.journeyman.xp.XpSource;
import com.aura.lamplight.journeyman.xp.XpTable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;

public final class DamageModifiers {
	private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> Boolean.FALSE);

	private DamageModifiers() {
	}

	public static final float CANCEL = -1.0F;

	private static boolean isMagic(final DamageSource source) {
		if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(DamageTypes.WITHER)
			|| source.is(DamageTypes.DRAGON_BREATH) || source.is(DamageTypes.SONIC_BOOM)) {
			return true;
		}
		return source.typeHolder().unwrapKey().map(k -> {
			Identifier id = k.identifier();
			return id.getNamespace().equals("lamplight") && id.getPath().startsWith("folio_");
		}).orElse(false);
	}

	private static boolean isMelee(final DamageSource source, final Player attacker) {
		return source.getDirectEntity() == attacker && source.is(DamageTypes.PLAYER_ATTACK);
	}

	public static float modifyAttack(final ServerLevel level, final LivingEntity victim, final DamageSource source, final float amount) {
		if (BUSY.get() || amount <= 0.0F || !JourneymanConfig.get().enabled) {
			return amount;
		}
		if (source.getEntity() instanceof ServerPlayer attacker && attacker != victim) {
			return attackerBonuses(level, attacker, victim, source, amount);
		}
		return amount;
	}

	public static float modifyDefense(final ServerLevel level, final LivingEntity victim, final DamageSource source, final float amount) {
		if (amount <= 0.0F || !JourneymanConfig.get().enabled || !(victim instanceof ServerPlayer defender)) {
			return amount;
		}
		float result = defenderEffects(level, defender, source, amount);
		return result <= 0.0F ? CANCEL : result;
	}

	private static float attackerBonuses(final ServerLevel level, final ServerPlayer p, final LivingEntity victim,
		final DamageSource source, final float amount) {
		double mult = 1.0;
		RandomSource random = p.getRandom();
		ItemStack held = p.getMainHandItem();

		if (isMelee(source, p)) {
			GearKind kind = GearInfo.kind(held);
			boolean weapon = kind == GearKind.WEAPON;
			boolean light = weapon && GearInfo.weightClass(held) == WeightClass.LIGHT;
			boolean heavy = weapon && !light;
			mult *= StatSheet.meleeDamageMultiplier(p);
			if (light) {
				mult *= StatSheet.lightDamageMultiplier(p);
				int combo = CombatState.of(p).activeCombo(level.getGameTime());
				mult *= 1.0 + Skills.stat(p, Stat.COMBO_DAMAGE_PER_HIT) * Math.min(5, combo);
				double duelist = Skills.stat(p, Stat.DUELIST_DAMAGE_PCT);
				if (duelist > 0.0 && hostilesNear(level, victim) <= 1) {
					mult *= 1.0 + duelist;
				}
			}
			if (heavy) {
				mult *= StatSheet.heavyDamageMultiplier(p);
				double execute = Skills.stat(p, Stat.EXECUTE_DAMAGE_PCT);
				if (execute > 0.0 && victim.getHealth() < victim.getMaxHealth() * 0.3F) {
					mult *= 1.0 + execute;
				}
			}
			if (weapon) {
				double pen = heavy ? StatSheet.armorPenetration(p) : 0.0;
				if (Handling.hardened(held) && !Handling.isUtilityTool(held)) {
					pen += JourneymanConfig.get().hardenedArmorPen;
				}
				if (pen > 0.0) {
					double reduction = Math.min(0.8, victim.getArmorValue() * 0.04);
					if (reduction > 0.0) {
						mult *= Math.min(3.0, (1.0 - reduction * (1.0 - pen)) / (1.0 - reduction));
					}
				}
				mult *= 1.0 - GearRequirements.penalty(p, held);
				mult *= makerBonus(p, held);
				double crit = StatSheet.critChance(p, light);
				if (crit > 0.0 && random.nextDouble() < crit) {
					double extra = StatSheet.critDamageMultiplier(p) - 1.0;
					if (victim instanceof ServerPlayer vp && StatSheet.armorClass(vp) == ArmorClass.HEAVY) {
						extra *= 1.0 - Mth.clamp(Skills.stat(vp, Stat.CRIT_RESIST), 0.0, 0.9);
					}
					mult *= 1.0 + extra;
					level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 10, 0.25, 0.25, 0.25, 0.2);
				}
			}
		} else if (source.getDirectEntity() instanceof Projectile && !isMagic(source)) {
			mult *= StatSheet.rangedDamageMultiplier(p);
			if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getWeaponItem() != null
				&& GearInfo.kind(arrow.getWeaponItem()) == GearKind.RANGED) {
				mult *= 1.0 + QualityStats.statBand(arrow.getWeaponItem());
			}
			ItemStack ranged = p.getMainHandItem();
			if (GearInfo.kind(ranged) == GearKind.RANGED) {
				mult *= 1.0 - GearRequirements.penalty(p, ranged);
				mult *= makerBonus(p, ranged);
			}
		} else if (isMagic(source)) {
			mult *= StatSheet.spellDamageMultiplier(p);
		}
		return (float) (amount * Math.max(0.05, mult));
	}

	private static double makerBonus(final Player p, final ItemStack stack) {
		GearQuality quality = stack.get(JourneymanComponents.QUALITY);
		if (quality != null && p.getUUID().equals(quality.makerId())) {
			return 1.0 + Skills.stat(p, Stat.MAKER_DAMAGE_PCT);
		}
		return 1.0;
	}

	private static int hostilesNear(final ServerLevel level, final LivingEntity center) {
		return level.getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(8.0),
			e -> e instanceof Enemy && e.isAlive()).size();
	}

	private static float defenderEffects(final ServerLevel level, final ServerPlayer defender, final DamageSource source, final float amount) {
		float result = AbilityManager.onIncomingHit(defender, source, amount);
		if (result <= 0.0F) {
			return 0.0F;
		}
		boolean unavoidable = isHardDamage(source) || source.is(DamageTypeTags.BYPASSES_ARMOR);
		boolean attacked = source.getEntity() != null || source.getDirectEntity() != null;

		if (!unavoidable && attacked) {
			if (defender.getRandom().nextDouble() < StatSheet.dodgeChance(defender)) {
				level.sendParticles(ParticleTypes.CLOUD, defender.getX(), defender.getY(0.5), defender.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
				return 0.0F;
			}
			Entity attacker = source.getEntity();
			if (!BUSY.get() && !source.is(RebuildHandler.ENCHANT_PROC) && attacker instanceof LivingEntity livingAttacker
				&& source.getDirectEntity() == attacker && tryParry(level, defender, livingAttacker)) {
				result *= 0.4F;
			}
		}

		if (resistible(source)) {
			double resist = isMagic(source) ? StatSheet.magicalResistance(defender) : StatSheet.physicalResistance(defender);
			resist += StatSheet.lowHealthResistance(defender);
			result *= (float) (1.0 - Mth.clamp(resist, 0.0, JourneymanConfig.get().capResistance + 0.15));
		}
		return result;
	}

	private static boolean isHardDamage(final DamageSource source) {
		return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.FALL)
			|| source.is(DamageTypes.STARVE) || source.is(DamageTypes.DROWN);
	}

	private static boolean resistible(final DamageSource source) {
		return !isHardDamage(source) && (!source.is(DamageTypeTags.BYPASSES_ARMOR) || isMagic(source));
	}

	public static float secondWind(final ServerPlayer defender, final DamageSource source, final float amount) {
		if (!JourneymanConfig.get().enabled || !resistible(source) || !StatSheet.hasSecondWind(defender)
			|| amount < defender.getHealth() + defender.getAbsorptionAmount()) {
			return amount;
		}
		CombatState state = CombatState.of(defender);
		long now = defender.level().getGameTime();
		if (now < state.secondWindReadyTick) {
			return amount;
		}
		state.secondWindReadyTick = now + 12000;
		defender.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 2));
		defender.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("journeyman.message.second_wind"));
		return Math.max(0.0F, defender.getHealth() - 1.0F);
	}

	private static boolean tryParry(final ServerLevel level, final ServerPlayer defender, final LivingEntity attacker) {
		int window = (int) Skills.stat(defender, Stat.PARRY_WINDOW_TICKS);
		if (window <= 0) {
			return false;
		}
		ItemStack held = defender.getMainHandItem();
		if (GearInfo.kind(held) != GearKind.WEAPON || GearInfo.weightClass(held) != WeightClass.LIGHT) {
			return false;
		}
		long now = level.getGameTime();
		if (now - CombatState.of(defender).lastSwingTick > window) {
			return false;
		}
		CombatState.of(defender).lastSwingTick = Long.MIN_VALUE / 2;
		boolean prior = BUSY.get();
		BUSY.set(Boolean.TRUE);
		try {
			double counter = defender.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.6;
			attacker.hurtServer(level, level.damageSources().playerAttack(defender), (float) counter);
		} finally {
			BUSY.set(prior);
		}
		level.sendParticles(ParticleTypes.ENCHANTED_HIT, attacker.getX(), attacker.getY(0.6), attacker.getZ(), 10, 0.3, 0.3, 0.3, 0.1);
		level.playSound(null, defender.blockPosition(), net.minecraft.sounds.SoundEvents.SHIELD_BLOCK.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.6F);
		SkillManager.award(defender, XpSource.PARRYING, XpGovernor.Kind.ACTION, "parry", null,
			XpTable.PARRY_FLAT + XpTable.PARRY_PER_HP * 4.0, 1.0);
		return true;
	}

	public static void afterHit(final ServerLevel level, final LivingEntity victim, final DamageSource source, final float dealt) {
		if (BUSY.get() || !JourneymanConfig.get().enabled || !(source.getEntity() instanceof ServerPlayer p) || p == victim) {
			return;
		}
		if (!isMelee(source, p)) {
			return;
		}
		ItemStack held = p.getMainHandItem();
		if (GearInfo.kind(held) != GearKind.WEAPON) {
			return;
		}
		CombatState state = CombatState.of(p);
		long now = level.getGameTime();
		int combo = state.registerHit(now);
		if (combo % 3 == 0 && Skills.stat(p, Stat.MANA_ON_COMBO) > 0.0) {
			ManaSources.onCombo(p);
		}
		AbilityManager.onFlurryHit(p);
		boolean light = GearInfo.weightClass(held) == WeightClass.LIGHT;

		BUSY.set(Boolean.TRUE);
		try {
			if (!light) {
				heavyRiders(level, p, victim);
			} else if (StatSheet.hasEchoStrike(p) && ++state.echoCounter >= 4) {
				state.echoCounter = 0;
				victim.invulnerableTime = 0;
				victim.hurtServer(level, source, dealt * 0.6F);
				level.sendParticles(ParticleTypes.SWEEP_ATTACK, victim.getX(), victim.getY(0.5), victim.getZ(), 1, 0, 0, 0, 0);
			}
		} finally {
			BUSY.set(Boolean.FALSE);
		}
	}

	private static void heavyRiders(final ServerLevel level, final ServerPlayer p, final LivingEntity victim) {
		if (Skills.stat(p, Stat.HEAVY_SHIELD_BREAK) > 0.0 && victim instanceof Player target && target.isBlocking()) {
			int ticks = (int) Math.round(100 * Handling.factor(target.getUseItem(), Handling.Type.DISABLE_COOLDOWN));
			target.getCooldowns().addCooldown(target.getUseItem(), ticks);
			target.stopUsingItem();
			level.playSound(null, target.blockPosition(), net.minecraft.sounds.SoundEvents.SHIELD_BREAK.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.9F, 1.0F);
		}
		double stagger = Skills.stat(p, Stat.STAGGER_CHANCE);
		if (stagger > 0.0 && p.getRandom().nextDouble() < stagger) {
			victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2), p);
			level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.9), victim.getZ(), 6, 0.2, 0.2, 0.2, 0.1);
		}
	}
}
