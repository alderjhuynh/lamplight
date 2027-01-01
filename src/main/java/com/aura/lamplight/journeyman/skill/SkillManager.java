package com.aura.lamplight.journeyman.skill;

import com.aura.lamplight.folio.warlock.Pacts;
import com.aura.lamplight.folio.warlock.Warlocks;
import com.aura.lamplight.journeyman.Journeyman;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.GearLoad;
import com.aura.lamplight.journeyman.stats.DerivedStats;
import com.aura.lamplight.journeyman.tree.AbilityNode;
import com.aura.lamplight.journeyman.tree.AbilityTree;
import com.aura.lamplight.journeyman.tree.Branch;
import com.aura.lamplight.journeyman.tree.Stat;
import com.aura.lamplight.journeyman.xp.XpGovernor;
import com.aura.lamplight.journeyman.xp.XpSource;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SkillManager {
	private static final Map<UUID, State> STATES = new HashMap<>();
	private static final int DERIVED_REFRESH_INTERVAL = 10;
	private static final int MILESTONE_CHECK_INTERVAL = 40;

	public static final class State {
		public final XpGovernor governor = new XpGovernor();
		double pending;
		double vanillaFraction;
		public long lastGainTick = Long.MIN_VALUE / 2;
		public double lastGain;
		public double lastVariety;
		public long levelUpTick = Long.MIN_VALUE / 2;
		public int lastLevelSeen = -1;
	}

	private SkillManager() {
	}

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(SkillManager::tick);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			ServerPlayer player = handler.player;
			State state = STATES.get(player.getUUID());
			if (state != null) {
				flush(player, state);
			}
			STATES.remove(player.getUUID());
			GearLoad.forget(player.getUUID());
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			state(newPlayer).lastLevelSeen = Skills.level(newPlayer);
			grantCoreNodes(newPlayer, false);
			DerivedStats.refresh(newPlayer);
		});
	}

	public static State state(final ServerPlayer player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new State());
	}

	private static void onJoin(final ServerPlayer player) {
		State state = state(player);
		state.lastLevelSeen = Skills.level(player);
		if (JourneymanConfig.get().enabled) {
			grantCoreNodes(player, true);
			Milestones.sync(player);
			DerivedStats.refresh(player);
		}
	}

	private static void tick(final MinecraftServer server) {
		boolean enabled = JourneymanConfig.get().enabled;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			State state = state(player);
			flush(player, state);
			if (enabled && (player.tickCount + player.getId()) % DERIVED_REFRESH_INTERVAL == 0) {
				DerivedStats.refresh(player);
			}
			if (enabled && (player.tickCount + player.getId()) % MILESTONE_CHECK_INTERVAL == 0) {
				Milestones.sync(player);
			}
		}
	}

	public record Spot(ServerLevel level, BlockPos pos) {
	}

	public static XpGovernor.Result award(
		final ServerPlayer player,
		final XpSource source,
		final XpGovernor.Kind kind,
		final String actionKey,
		final @Nullable Spot spot,
		final double base,
		final double extraMultiplier
	) {
		if (!JourneymanConfig.get().enabled || base <= 0.0 || player.isSpectator()) {
			return new XpGovernor.Result(0.0, 1, 1, 1, 0);
		}
		State state = state(player);
		long now = player.level().getGameTime();
		String areaA = null;
		String areaB = null;
		if (spot != null) {
			int cell = JourneymanConfig.get().areaCellSize;
			String dim = spot.level().dimension().identifier().toString();
			areaA = cellKey(dim, spot.pos(), cell, 0);
			areaB = cellKey(dim, spot.pos(), cell, cell / 2);
		}
		XpGovernor.Result result = state.governor.award(source, kind, actionKey, areaA, areaB, base, now, extraMultiplier);
		credit(player, state, result.xp(), now);
		state.lastVariety = result.varietyBonus();
		return result;
	}

	public static void awardMovement(final ServerPlayer player, final double blocks) {
		if (!JourneymanConfig.get().enabled || player.isSpectator()) {
			return;
		}
		State state = state(player);
		long now = player.level().getGameTime();
		double xp = state.governor.movement(blocks, now);
		if (xp > 0) {
			credit(player, state, xp, now);
		}
	}

	public static void awardDirect(final ServerPlayer player, final double xp) {
		if (xp <= 0.0) {
			return;
		}
		credit(player, state(player), xp, player.level().getGameTime());
	}

	private static void credit(final ServerPlayer player, final State state, final double xp, final long now) {
		if (xp <= 0.0) {
			return;
		}
		state.pending += xp;
		state.lastGain = xp;
		state.lastGainTick = now;
		double conversion = Skills.stat(player, Stat.SKILL_TO_VANILLA_XP_PCT);
		if (conversion > 0.0) {
			state.vanillaFraction += xp * conversion;
			int whole = (int) state.vanillaFraction;
			if (whole > 0) {
				state.vanillaFraction -= whole;
				player.giveExperiencePoints(whole);
			}
		}
	}

	private static String cellKey(final String dim, final BlockPos pos, final int size, final int offset) {
		return dim + ":" + Math.floorDiv(pos.getX() + offset, size) + "," + Math.floorDiv(pos.getY() + offset, size) + ","
			+ Math.floorDiv(pos.getZ() + offset, size);
	}

	private static void flush(final ServerPlayer player, final State state) {
		if (state.pending <= 0.0) {
			return;
		}
		LevelCurve curve = Skills.curve();
		SkillProgress progress = Skills.progress(player);
		double cap = curve.xpForLevel(curve.maxLevel());
		double newXp = Math.min(cap, progress.xp() + state.pending);
		state.pending = 0.0;
		if (newXp == progress.xp()) {
			return;
		}
		int before = curve.levelFor(progress.xp());
		int after = curve.levelFor(newXp);
		player.setAttached(SkillAttachments.PROGRESS, progress.withXp(newXp));
		if (after > before) {
			onLevelUp(player, state, before, after);
			grantCoreNodes(player, true);
		}
	}

	public static void setXp(final ServerPlayer player, final double xp) {
		LevelCurve curve = Skills.curve();
		SkillProgress progress = Skills.progress(player);
		double clamped = Math.max(0.0, Math.min(curve.xpForLevel(curve.maxLevel()), xp));
		int before = curve.levelFor(progress.xp());
		int after = curve.levelFor(clamped);
		player.setAttached(SkillAttachments.PROGRESS, progress.withXp(clamped));
		State state = state(player);
		state.lastGainTick = player.level().getGameTime();
		if (after > before) {
			onLevelUp(player, state, before, after);
		}
		grantCoreNodes(player, true);
		DerivedStats.refresh(player);
	}

	private static void grantCoreNodes(final ServerPlayer player, final boolean announce) {
		AbilityTree tree = AbilityTree.get();
		SkillProgress progress = Skills.progress(player);
		SkillNodes nodes = Skills.nodes(player);
		int level = Skills.level(player);

		int refunded = 0;
		boolean firstRefund = !progress.coreRefunded();
		if (firstRefund) {
			for (String id : nodes.ids()) {
				AbilityNode node = tree.node(id);
				if (node != null && node.branch() == Branch.CORE) {
					refunded++;
				}
			}
			player.setAttached(SkillAttachments.PROGRESS, progress.markCoreRefunded());
		}

		int added = 0;
		String firstName = null;
		boolean changed = true;
		while (changed) {
			changed = false;
			for (AbilityNode node : tree.all()) {
				if (node.branch() != Branch.CORE || node.cost() > 0 || node.level() > level || nodes.has(node.id())) {
					continue;
				}
				if (!tree.parentsMet(nodes.ids(), node)) {
					continue;
				}
				nodes = nodes.with(node.id());
				added++;
				changed = true;
				if (firstName == null) {
					firstName = node.nameKey();
				}
			}
		}
		if (added > 0) {
			player.setAttached(SkillAttachments.NODES, nodes);
		}
		if (announce && firstRefund && refunded > 0) {
			player.sendSystemMessage(Component.translatable("journeyman.message.core_refund", refunded)
				.withStyle(ChatFormatting.GREEN));
		}
		if (announce && added > 0) {
			if (added == 1 && firstName != null) {
				player.sendSystemMessage(Component.translatable("journeyman.message.core_unlocked",
					Component.translatable(firstName)).withStyle(ChatFormatting.GREEN));
			} else {
				player.sendSystemMessage(Component.translatable("journeyman.message.core_unlocked_many", added)
					.withStyle(ChatFormatting.GREEN));
			}
		}
	}

	private static void onLevelUp(final ServerPlayer player, final State state, final int from, final int to) {
		state.levelUpTick = player.level().getGameTime();
		state.lastLevelSeen = to;
		JourneymanConfig c = JourneymanConfig.get();
		int newPoints = to - from;
		int abilityGain = Skills.abilityPointsEarned(to) - Skills.abilityPointsEarned(from);
		player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.1F);
		player.sendSystemMessage(Component.translatable("journeyman.message.level_up", to).withStyle(ChatFormatting.GOLD));
		if (newPoints > 0) {
			player.sendSystemMessage(Component.translatable("journeyman.message.points",
				Skills.skillPointsAvailable(player)).withStyle(ChatFormatting.YELLOW));
		}
		if (abilityGain > 0) {
			player.sendSystemMessage(Component.translatable("journeyman.message.ability_points", abilityGain)
				.withStyle(ChatFormatting.AQUA));
		}
		if (to >= c.maxLevel) {
			player.sendSystemMessage(Component.translatable("journeyman.message.max_level").withStyle(ChatFormatting.LIGHT_PURPLE));
		}
		DerivedStats.refresh(player);
	}

	public static boolean allocate(final ServerPlayer player, final Attr attr, final int amount) {
		if (amount <= 0) {
			return false;
		}
		int granted = Math.min(amount, Skills.skillPointsAvailable(player));
		if (granted <= 0) {
			return false;
		}
		SkillProgress progress = Skills.progress(player);
		player.setAttached(SkillAttachments.PROGRESS, progress.withPoints(attr, progress.points(attr) + granted));
		DerivedStats.refresh(player);
		return true;
	}

	public static boolean deallocate(final ServerPlayer player, final Attr attr, final int amount) {
		if (amount <= 0) {
			return false;
		}
		SkillProgress progress = Skills.progress(player);
		int removed = Math.min(amount, progress.points(attr));
		if (removed <= 0) {
			return false;
		}
		player.setAttached(SkillAttachments.PROGRESS, progress.withPoints(attr, progress.points(attr) - removed));
		DerivedStats.refresh(player);
		return true;
	}

	public static AbilityTree.Check unlock(final ServerPlayer player, final String nodeId) {
		AbilityTree tree = AbilityTree.get();
		SkillNodes nodes = Skills.nodes(player);
		if (Warlocks.isWarlock(player) && Pacts.isSorceryNode(nodeId)) {
			return AbilityTree.Check.WARLOCK;
		}
		AbilityTree.Check check = tree.check(nodes.ids(), nodeId, Skills.abilityPointsAvailable(player), Skills.level(player));
		if (check == AbilityTree.Check.OK) {
			player.setAttached(SkillAttachments.NODES, nodes.with(nodeId));
			AbilityNode node = tree.node(nodeId);
			player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.2F);
			if (node != null) {
				player.sendOverlayMessage(Component.translatable("journeyman.message.unlocked", Component.translatable(node.nameKey()))
					.withStyle(ChatFormatting.GREEN));
			}
			DerivedStats.refresh(player);
		}
		return check;
	}

	public static void respec(final ServerPlayer player) {
		player.setAttached(SkillAttachments.PROGRESS, Skills.progress(player).resetAttributes());
		player.setAttached(SkillAttachments.NODES, SkillNodes.EMPTY);
		grantCoreNodes(player, false);
		DerivedStats.refresh(player);
		player.sendSystemMessage(Component.translatable("journeyman.message.respec").withStyle(ChatFormatting.YELLOW));
	}

	public static boolean selfRespec(final ServerPlayer player) {
		JourneymanConfig c = JourneymanConfig.get();
		if (!c.allowSelfRespec) {
			player.sendSystemMessage(Component.translatable("journeyman.message.respec_disabled").withStyle(ChatFormatting.RED));
			return false;
		}
		if (!player.getAbilities().instabuild && player.experienceLevel < c.respecCostLevels) {
			player.sendSystemMessage(Component.translatable("journeyman.message.respec_cost", c.respecCostLevels).withStyle(ChatFormatting.RED));
			return false;
		}
		if (!player.getAbilities().instabuild) {
			player.giveExperienceLevels(-c.respecCostLevels);
		}
		respec(player);
		return true;
	}

	public static void onConfigReload(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (JourneymanConfig.get().enabled) {
				grantCoreNodes(player, false);
				Milestones.sync(player);
				DerivedStats.refresh(player);
			} else {
				DerivedStats.clear(player);
			}
		}
		Journeyman.LOGGER.info("Journeyman config reloaded");
	}
}
