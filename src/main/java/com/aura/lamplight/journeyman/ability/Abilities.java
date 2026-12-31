package com.aura.lamplight.journeyman.ability;

import com.aura.lamplight.folio.server.Corruption;
import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Attr;
import com.aura.lamplight.journeyman.skill.Skills;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Abilities {
	private Abilities() {
	}

	private static double mana(final AbilityId id, final double extra) {
		return (id.baseMana() + extra) * JourneymanConfig.get().abilityManaMultiplier;
	}

	public static boolean pay(final ServerPlayer player, final double cost) {
		return !Corruption.active(player) && FolioManaHandler.spend(player, cost);
	}

	public static int speedMiningDuration(final ServerPlayer p) {
		return (int) (300 * (Skills.hasMod(p, AbilityId.SPEED_MINING, "duration") ? 1.5 : 1.0));
	}

	public static boolean speedMining(final ServerPlayer p) {
		if (!pay(p, mana(AbilityId.SPEED_MINING, 0))) {
			return false;
		}
		int amplifier = 1 + (int) (Skills.effective(p, Attr.STRENGTH) / 30.0) + (Skills.hasMod(p, AbilityId.SPEED_MINING, "potency") ? 1 : 0);
		p.addEffect(new MobEffectInstance(MobEffects.HASTE, speedMiningDuration(p), Math.min(amplifier, 5), false, false, true));
		return true;
	}

	private static String family(final BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().replace("deepslate_", "");
	}

	public static boolean isVeinBlock(final BlockState state) {
		String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		return path.endsWith("_ore") || path.equals("ancient_debris") || path.equals("amethyst_cluster");
	}

	public static boolean veinmine(final ServerPlayer p, final ServerLevel level, final BlockPos origin, final BlockState state) {
		int max = 20 + (int) (Skills.effective(p, Attr.STRENGTH) * 0.4) + (Skills.hasMod(p, AbilityId.VEINMINING, "reach") ? 24 : 0);
		int radius = 8 + (Skills.hasMod(p, AbilityId.VEINMINING, "reach") ? 8 : 0);
		String family = family(state);
		List<BlockPos> found = flood(level, origin, max, radius, s -> family(s).equals(family));
		return breakAll(p, level, found, AbilityId.VEINMINING, 0.7);
	}

	public static boolean treecapitate(final ServerPlayer p, final ServerLevel level, final BlockPos origin, final BlockState state) {
		boolean big = Skills.hasMod(p, AbilityId.TREECAPITATOR, "reach");
		int max = 40 + (int) (Skills.effective(p, Attr.STRENGTH) * 0.8) + (big ? 60 : 0);
		int radius = 14 + (big ? 10 : 0);
		List<BlockPos> logs = flood(level, origin, max, radius, s -> s.is(BlockTags.LOGS));
		if (logs.isEmpty()) {
			return false;
		}
		BlockPos lowest = logs.stream().min(Comparator.comparingInt(BlockPos::getY)).orElse(origin);
		BlockState lowestState = level.getBlockState(lowest);
		boolean ok = breakAll(p, level, logs, AbilityId.TREECAPITATOR, 0.4);
		if (ok && Skills.hasMod(p, AbilityId.TREECAPITATOR, "replant")) {
			replantSapling(level, lowest, lowestState);
		}
		return ok;
	}

	private static void replantSapling(final ServerLevel level, final BlockPos base, final BlockState logState) {
		if (!level.getBlockState(base).isAir() || !level.getBlockState(base.below()).is(BlockTags.DIRT)) {
			return;
		}
		Identifier id = BuiltInRegistries.BLOCK.getKey(logState.getBlock());
		String path = id.getPath().replace("stripped_", "");
		if (!path.endsWith("_log") && !path.endsWith("_wood")) {
			return;
		}
		String wood = path.substring(0, path.lastIndexOf('_'));
		Item sapling = BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath(id.getNamespace(), wood + "_sapling")).orElse(null);
		if (sapling == null || !(sapling instanceof BlockItem blockItem)) {
			return;
		}
		for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(8.0))) {
			ItemStack stack = entity.getItem();
			if (stack.is(sapling)) {
				BlockState saplingState = blockItem.getBlock().defaultBlockState();
				if (saplingState.canSurvive(level, base)) {
					stack.shrink(1);
					if (stack.isEmpty()) {
						entity.discard();
					}
					level.setBlock(base, saplingState, 3);
				}
				return;
			}
		}
	}

	public static boolean excavate(final ServerPlayer p, final ServerLevel level, final BlockPos origin, final BlockState state) {
		boolean wide = Skills.hasMod(p, AbilityId.EXCAVATE, "wide");
		boolean deep = Skills.hasMod(p, AbilityId.EXCAVATE, "depth");
		int r = wide ? 2 : 1;
		int depth = deep ? 1 : 0;
		Vec3 look = p.getLookAngle();
		Direction axis = Direction.getApproximateNearest(look.x, look.y, look.z);
		float hardness = state.getDestroySpeed(level, origin);
		List<BlockPos> targets = new ArrayList<>();
		for (int a = -r; a <= r; a++) {
			for (int b = -r; b <= r; b++) {
				for (int d = 0; d <= depth; d++) {
					BlockPos pos = switch (axis.getAxis()) {
						case X -> origin.offset(axis.getStepX() * d, a, b);
						case Y -> origin.offset(a, axis.getStepY() * d, b);
						case Z -> origin.offset(a, b, axis.getStepZ() * d);
					};
					if (pos.equals(origin)) {
						continue;
					}
					BlockState s = level.getBlockState(pos);
					if (s.is(BlockTags.MINEABLE_WITH_SHOVEL) && s.getDestroySpeed(level, pos) <= Math.max(1.0F, hardness) + 0.5F) {
						targets.add(pos);
					}
				}
			}
		}
		return breakAll(p, level, targets, AbilityId.EXCAVATE, 0.5);
	}

	private static List<BlockPos> flood(final ServerLevel level, final BlockPos origin, final int max, final int radius,
		final java.util.function.Predicate<BlockState> match) {
		List<BlockPos> result = new ArrayList<>();
		LongOpenHashSet seen = new LongOpenHashSet();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		seen.add(origin.asLong());
		queue.add(origin);
		while (!queue.isEmpty() && result.size() < max) {
			BlockPos current = queue.poll();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						if (dx == 0 && dy == 0 && dz == 0) {
							continue;
						}
						BlockPos next = current.offset(dx, dy, dz);
						if (Math.abs(next.getX() - origin.getX()) > radius || Math.abs(next.getY() - origin.getY()) > radius
							|| Math.abs(next.getZ() - origin.getZ()) > radius || !seen.add(next.asLong())) {
							continue;
						}
						if (match.test(level.getBlockState(next))) {
							BlockPos stored = next.immutable();
							queue.add(stored);
							result.add(stored);
							if (result.size() >= max) {
								return result;
							}
						}
					}
				}
			}
		}
		return result;
	}

	private static boolean breakAll(final ServerPlayer p, final ServerLevel level, final List<BlockPos> blocks,
		final AbilityId id, final double perBlock) {
		double base = mana(id, 0);
		if (Corruption.active(p) || !FolioManaHandler.hasMana(p, base)) {
			return false;
		}
		int affordable = blocks.size();
		while (affordable > 0 && !FolioManaHandler.hasMana(p, base + perBlock * affordable * JourneymanConfig.get().abilityManaMultiplier)) {
			affordable--;
		}
		if (!pay(p, base + perBlock * affordable * JourneymanConfig.get().abilityManaMultiplier)) {
			return false;
		}
		final int count = affordable;
		ChainBreak.run(() -> {
			for (int i = 0; i < count; i++) {
				if (p.getMainHandItem().isEmpty()) {
					break;
				}
				p.gameMode.destroyBlock(blocks.get(i));
			}
		});
		return true;
	}

	public static int flurryDuration(final ServerPlayer p) {
		return (int) (160 * (Skills.hasMod(p, AbilityId.FLURRY, "duration") ? 1.4 : 1.0));
	}

	public static boolean flurry(final ServerPlayer p) {
		return pay(p, mana(AbilityId.FLURRY, 0));
	}

	public static double flurryAttackSpeed(final ServerPlayer p) {
		return 0.35 + Skills.effective(p, Attr.DEXTERITY) * 0.006;
	}

	public static boolean earthshaker(final ServerPlayer p, final ServerLevel level, final LivingEntity center) {
		if (!pay(p, mana(AbilityId.EARTHSHAKER, 0))) {
			return false;
		}
		double radius = 3.0 + (Skills.hasMod(p, AbilityId.EARTHSHAKER, "radius") ? 2.0 : 0.0);
		double damage = p.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.8 * (1.0 + Skills.effective(p, Attr.STRENGTH) * 0.01);
		boolean stagger = Skills.hasMod(p, AbilityId.EARTHSHAKER, "stagger");
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(radius, 1.5, radius))) {
			if (target == p || target == center || !target.isAlive() || target.isAlliedTo(p)) {
				continue;
			}
			if (target.hurtServer(level, level.damageSources().playerAttack(p), (float) damage)) {
				Vec3 away = target.position().subtract(center.position()).multiply(1, 0, 1);
				Vec3 push = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(0.6);
				target.setDeltaMovement(target.getDeltaMovement().add(push.x, 0.45, push.z));
				target.hurtMarked = true;
				if (stagger) {
					target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1), p);
				}
			}
		}
		level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, center.getX(), center.getY() + 0.1, center.getZ(), 1, 0, 0, 0, 0);
		level.playSound(null, center.blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(),
			net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.4F);
		return true;
	}

	public static final String CHARGED_TAG = "lamplight_charged";
	public static final String IMPACT_TAG = "lamplight_charged_impact";

	public static boolean chargedShot(final ServerPlayer p, final AbstractArrow arrow) {
		if (!pay(p, mana(AbilityId.CHARGED_SHOT, 0))) {
			return false;
		}
		double dex = Skills.effective(p, Attr.DEXTERITY);
		arrow.setBaseDamage(com.aura.lamplight.journeyman.combat.ArrowTweaks.baseDamage(arrow) * (2.0 + dex * 0.012));
		arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1.3));
		arrow.setCritArrow(true);
		arrow.setGlowingTag(true);
		if (Skills.hasMod(p, AbilityId.CHARGED_SHOT, "pierce")) {
			com.aura.lamplight.journeyman.combat.ArrowTweaks.addPierce(arrow, 3);
		}
		arrow.addTag(CHARGED_TAG);
		if (Skills.hasMod(p, AbilityId.CHARGED_SHOT, "impact")) {
			arrow.addTag(IMPACT_TAG);
		}
		return true;
	}

	public static void impact(final ServerLevel level, final LivingEntity victim, final Entity shooter) {
		for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(3.0))) {
			if (near == victim || near == shooter || near.isAlliedTo(shooter)) {
				continue;
			}
			Vec3 away = near.position().subtract(victim.position()).multiply(1, 0, 1);
			if (away.lengthSqr() > 1.0E-4) {
				near.setDeltaMovement(near.getDeltaMovement().add(away.normalize().scale(0.9)).add(0, 0.3, 0));
				near.hurtMarked = true;
			}
		}
	}

	public static boolean evasion(final ServerPlayer p) {
		if (!pay(p, mana(AbilityId.EVASION, 0))) {
			return false;
		}
		if (Skills.hasMod(p, AbilityId.EVASION, "afterimage")) {
			p.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, false, true, true));
		}
		return true;
	}

	public static int aegisDuration(final ServerPlayer p) {
		return (int) (120 * (Skills.hasMod(p, AbilityId.AEGIS, "duration") ? 1.5 : 1.0));
	}

	public static boolean aegis(final ServerPlayer p) {
		return pay(p, mana(AbilityId.AEGIS, 0));
	}

	public static double aegisManaPerDamage(final ServerPlayer p) {
		return 1.6 / (1.0 + Skills.effective(p, Attr.CONSTITUTION) * 0.02);
	}
}
