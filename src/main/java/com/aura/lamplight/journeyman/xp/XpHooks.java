package com.aura.lamplight.journeyman.xp;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.ability.ChainBreak;
import com.aura.lamplight.journeyman.gear.GearInfo;
import com.aura.lamplight.journeyman.gear.GearKind;
import com.aura.lamplight.journeyman.gather.GatherBonuses;
import com.aura.lamplight.journeyman.mana.ManaSources;
import com.aura.lamplight.journeyman.skill.SkillAttachments;
import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public final class XpHooks {
	private static final int DISCOVERY_INTERVAL = 40;

	private XpHooks() {
	}

	public static void initialize() {
		PlayerBlockBreakEvents.AFTER.register(XpHooks::afterBlockBreak);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(XpHooks::afterDamage);
		ServerLivingEntityEvents.AFTER_DEATH.register(XpHooks::afterDeath);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!JourneymanConfig.get().enabled) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if ((player.tickCount + player.getId()) % DISCOVERY_INTERVAL == 0 && !player.isSpectator()) {
					checkDiscoveries(player);
				}
			}
		});
	}

	private static SkillManager.Spot spot(final ServerPlayer player, final BlockPos pos) {
		return new SkillManager.Spot(player.level(), pos);
	}

	private static void afterBlockBreak(final Level level, final Player player, final BlockPos pos, final BlockState state, final @Nullable BlockEntity be) {
		if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel serverLevel) || !JourneymanConfig.get().enabled) {
			return;
		}
		XpTable.BlockXp xp = XpTable.block(state, level, pos);
		boolean placed = xp != null && xp.trackPlaced() && PlacedBlocks.consume(serverLevel, pos);
		GatherBonuses.onBreak(sp, serverLevel, pos, state, xp, placed);
		if (xp == null || placed) {
			return;
		}
		double extra = ChainBreak.active() ? JourneymanConfig.get().abilityChainBlockMultiplier : 1.0;
		String key = xp.source().name() + ":" + BuiltInRegistries.BLOCK.getKey(state.getBlock());
		SkillManager.award(sp, xp.source(), XpGovernor.Kind.WORLD, key, spot(sp, pos), xp.base(), extra);
	}

	private static void afterDamage(final LivingEntity victim, final DamageSource source, final float baseDamage, final float damageTaken, final boolean blocked) {
		if (!JourneymanConfig.get().enabled) {
			return;
		}
		Entity attacker = source.getEntity();

		if (victim instanceof ServerPlayer hurt) {
			if (blocked && baseDamage > 0.0F) {
				double base = Math.min(XpTable.BLOCK_CAP, XpTable.BLOCK_PER_HP * baseDamage);
				SkillManager.award(hurt, XpSource.BLOCKING, XpGovernor.Kind.ACTION, "block", null, base, 1.0);
			}
			if (damageTaken > 0.0F) {
				if (source.is(DamageTypes.FALL)) {
					double base = Math.min(XpTable.FALL_CAP, XpTable.FALL_PER_HP * damageTaken);
					SkillManager.award(hurt, XpSource.FALLING, XpGovernor.Kind.ACTION, "fall", null, base, 1.0);
				} else if (attacker instanceof LivingEntity livingAttacker && attacker != hurt) {
					double danger = Mth.clamp(XpTable.mobDanger(livingAttacker), 0.3, 2.0);
					double base = Math.min(XpTable.DAMAGE_TAKEN_CAP, XpTable.DAMAGE_TAKEN_PER_HP * damageTaken) * danger;
					String key = "taken:" + BuiltInRegistries.ENTITY_TYPE.getKey(livingAttacker.getType());
					SkillManager.award(hurt, XpSource.DAMAGE_TAKEN, XpGovernor.Kind.WORLD, key, spot(hurt, hurt.blockPosition()), base,
						spawnerFactor(livingAttacker));
				}
			}
		}

		if (attacker instanceof ServerPlayer hitter && damageTaken > 0.0F && victim != hitter && rewardsDamage(hitter, victim)) {
			double danger = XpTable.mobDanger(victim);
			double base = Math.min(8.0, XpTable.DAMAGE_DEALT_PER_HP * damageTaken * danger);
			String key = "dealt:" + BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
			SkillManager.award(hitter, XpSource.DAMAGE_DEALT, XpGovernor.Kind.WORLD, key, spot(hitter, victim.blockPosition()), base, spawnerFactor(victim));
		}
	}

	private static boolean rewardsDamage(final ServerPlayer attacker, final LivingEntity victim) {
		if (victim instanceof ArmorStand || com.aura.lamplight.folio.spell.MarionetteSpell.isDoll(victim)) {
			return false;
		}
		return !(victim instanceof TamableAnimal pet && pet.isOwnedBy(attacker));
	}

	private static double spawnerFactor(final Entity entity) {
		return MobOrigin.fromSpawner(entity) ? JourneymanConfig.get().spawnerMobMultiplier : 1.0;
	}

	private static void afterDeath(final LivingEntity entity, final DamageSource source) {
		if (!JourneymanConfig.get().enabled || !(entity.level() instanceof ServerLevel level)) {
			return;
		}
		Entity killerEntity = source.getEntity();
		if (!(killerEntity instanceof ServerPlayer killer) || entity == killer || !rewardsDamage(killer, entity)) {
			return;
		}
		double danger = XpTable.mobDanger(entity);
		double base = XpTable.KILL_BASE * danger + XpTable.bossKillBonus(entity.getType());
		String key = "kill:" + BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
		SkillManager.award(killer, XpSource.KILL, XpGovernor.Kind.WORLD, key, spot(killer, entity.blockPosition()), base, spawnerFactor(entity));
		ManaSources.onKill(killer);

		double bonus = Skills.stat(killer, Stat.MOB_XP_BONUS_PCT);
		if (bonus > 0.0 && !MobOrigin.fromSpawner(entity)) {
			int reward = entity.getExperienceReward(level, killer);
			int extra = (int) Math.round(reward * bonus);
			if (extra > 0) {
				ExperienceOrb.award(level, entity.position(), extra);
			}
		}
	}

	public static void onStat(final ServerPlayer player, final net.minecraft.stats.Stat<?> stat, final int count) {
		if (!JourneymanConfig.get().enabled || count <= 0) {
			return;
		}
		if (stat.getType() == Stats.CUSTOM) {
			Identifier id = (Identifier) stat.getValue();
			if (isSelfPropelled(id)) {
				SkillManager.awardMovement(player, count / 100.0);
			} else if (id.equals(Stats.ANIMALS_BRED)) {
				SkillManager.award(player, XpSource.BREEDING, XpGovernor.Kind.WORLD, "breed", spot(player, player.blockPosition()),
					XpTable.BREED * count, 1.0);
			} else if (id.equals(Stats.FISH_CAUGHT)) {
				SkillManager.award(player, XpSource.FISHING, XpGovernor.Kind.WORLD, "fish", spot(player, player.blockPosition()),
					XpTable.FISH_CATCH * count, 1.0);
				GatherBonuses.onFishCaught(player);
			} else if (id.equals(Stats.TRADED_WITH_VILLAGER)) {
				SkillManager.award(player, XpSource.TRADING, XpGovernor.Kind.ACTION, "trade", null, XpTable.TRADE * count, 1.0);
			}
		} else if (stat.getType() == Stats.ITEM_CRAFTED) {
			Item item = (Item) stat.getValue();
			double base = craftValue(item.getDefaultInstance());
			if (base > 0.0) {
				String key = "craft:" + BuiltInRegistries.ITEM.getKey(item);
				SkillManager.award(player, XpSource.CRAFT_GEAR, XpGovernor.Kind.CRAFT, key, null, base * count, 1.0);
			}
		}
	}

	private static boolean isSelfPropelled(final Identifier id) {
		return id.equals(Stats.WALK_ONE_CM) || id.equals(Stats.SPRINT_ONE_CM) || id.equals(Stats.CROUCH_ONE_CM)
			|| id.equals(Stats.SWIM_ONE_CM) || id.equals(Stats.WALK_ON_WATER_ONE_CM)
			|| id.equals(Stats.WALK_UNDER_WATER_ONE_CM) || id.equals(Stats.CLIMB_ONE_CM) || id.equals(Stats.AVIATE_ONE_CM);
	}

	public static double craftValue(final ItemStack stack) {
		GearKind kind = GearInfo.kind(stack);
		if (kind == GearKind.NONE) {
			return 0.0;
		}
		double base = 2.0 + 1.1 * GearInfo.materialTier(stack);
		return kind == GearKind.ARMOR ? base * 1.15 : base;
	}

	private static void checkDiscoveries(final ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos pos = player.blockPosition();
		Set<String> seen = player.getAttachedOrCreate(SkillAttachments.DISCOVERED);
		boolean changed = false;

		var biome = level.getBiome(pos).unwrapKey();
		if (biome.isPresent()) {
			String key = "biome:" + biome.get().identifier();
			if (seen.add(key)) {
				changed = true;
				SkillManager.award(player, XpSource.DISCOVERY, XpGovernor.Kind.NONE, key, null, XpTable.BIOME_DISCOVERY, 1.0);
				player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("journeyman.message.discovered_biome",
					net.minecraft.network.chat.Component.translatable(biome.get().identifier().toLanguageKey("biome"))));
			}
		}

		var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (Structure structure : level.structureManager().getAllStructuresAt(pos).keySet()) {
			Identifier id = registry.getKey(structure);
			if (id == null) {
				continue;
			}
			String key = "structure:" + id;
			if (seen.contains(key)) {
				continue;
			}
			StructureStart start = level.structureManager().getStructureWithPieceAt(pos, structure);
			if (start.isValid()) {
				seen.add(key);
				changed = true;
				SkillManager.award(player, XpSource.DISCOVERY, XpGovernor.Kind.NONE, key, null, XpTable.STRUCTURE_DISCOVERY, 1.0);
				player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("journeyman.message.discovered_structure",
					net.minecraft.network.chat.Component.translatable(id.toLanguageKey("structure"))));
			}
		}
		if (changed) {
			player.setAttached(SkillAttachments.DISCOVERED, seen);
		}
	}
}
