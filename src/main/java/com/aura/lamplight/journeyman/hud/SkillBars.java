package com.aura.lamplight.journeyman.hud;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.ability.AbilityManager;
import com.aura.lamplight.journeyman.skill.LevelCurve;
import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.skill.SkillProgress;
import com.aura.lamplight.journeyman.skill.Skills;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SkillBars {
	private static final int SKILL_BAR_TICKS = 40;
	private static final int LEVEL_UP_TICKS = 10;
	private static final Map<UUID, Bars> BARS = new HashMap<>();

	private SkillBars() {
	}

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(SkillBars::tick);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> BARS.put(handler.player.getUUID(), new Bars(handler.player)));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			Bars bars = BARS.remove(handler.player.getUUID());
			if (bars != null) {
				bars.close();
			}
		});
	}

	private static void tick(final MinecraftServer server) {
		boolean enabled = JourneymanConfig.get().enabled;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Bars bars = BARS.computeIfAbsent(player.getUUID(), id -> new Bars(player));
			if (!enabled) {
				bars.skill.setVisible(false);
				bars.ability.setVisible(false);
				continue;
			}
			updateSkill(player, bars);
			updateAbility(player, bars);
		}
	}

	private static void updateSkill(final ServerPlayer player, final Bars bars) {
		SkillManager.State state = SkillManager.state(player);
		long now = player.level().getGameTime();
		boolean levelUp = now - state.levelUpTick < LEVEL_UP_TICKS;
		boolean show = levelUp || now - state.lastGainTick < SKILL_BAR_TICKS;
		bars.skill.setVisible(show);
		if (!show) {
			return;
		}
		LevelCurve curve = Skills.curve();
		SkillProgress progress = Skills.progress(player);
		int level = curve.levelFor(progress.xp());
		bars.skill.setProgress((float) curve.progress(progress.xp()));
		bars.skill.setColor(levelUp ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.YELLOW);
		Component name;
		if (level >= curve.maxLevel()) {
			name = Component.translatable("journeyman.bar.skill_max", level);
		} else {
			name = Component.translatable("journeyman.bar.skill", level,
				Math.round(curve.xpIntoLevel(progress.xp())), Math.round(curve.xpSpanOfLevel(level)));
		}
		bars.skill.setName(name);
	}

	private static void updateAbility(final ServerPlayer player, final Bars bars) {
		AbilityManager.HudView view = AbilityManager.hud(player);
		bars.ability.setVisible(view != null);
		if (view != null) {
			bars.ability.setName(view.label());
			bars.ability.setProgress(view.progress());
			bars.ability.setColor(view.color());
		}
	}

	private static final class Bars {
		final ServerBossEvent skill = new ServerBossEvent(UUID.randomUUID(), Component.translatable("journeyman.bar.skill", 0, 0, 0),
			BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
		final ServerBossEvent ability = new ServerBossEvent(UUID.randomUUID(), Component.translatable("journeyman.hud.ready", ""),
			BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);

		Bars(final ServerPlayer owner) {
			this.skill.setVisible(false);
			this.ability.setVisible(false);
			this.skill.addPlayer(owner);
			this.ability.addPlayer(owner);
		}

		void close() {
			this.skill.removeAllPlayers();
			this.ability.removeAllPlayers();
		}
	}
}
