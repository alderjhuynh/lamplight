package com.aura.lamplight.journeyman.gather;

import com.aura.lamplight.journeyman.Journeyman;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.ability.ChainBreak;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Consecutive pickaxe breaks build break speed. It is an attribute modifier rather than a destroy-speed hook
 * so that the server can own the stack count and the client still predicts mining correctly.
 */
public final class SteadySwing {
	private static final Identifier ID = Journeyman.id("steady_swing");

	private record Streak(int stacks, long expires) {
	}

	private static final Map<UUID, Streak> STREAKS = new HashMap<>();

	private SteadySwing() {
	}

	public static void initialize() {
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
			// Chain breaks (Veinmining) are one swing, not many.
			if (player instanceof ServerPlayer sp && !ChainBreak.active()) {
				onBreak(sp);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Streak streak = STREAKS.get(player.getUUID());
				if (streak == null || !active(player) || player.level().getGameTime() > streak.expires()) {
					end(player);
				}
			}
		});
	}

	private static boolean active(final ServerPlayer player) {
		return JourneymanConfig.get().enabled && Skills.stat(player, Stat.STEADY_SWING_PCT) > 0.0
			&& player.getMainHandItem().is(ItemTags.PICKAXES);
	}

	private static void onBreak(final ServerPlayer player) {
		if (!active(player)) {
			return;
		}
		JourneymanConfig c = JourneymanConfig.get();
		long now = player.level().getGameTime();
		Streak last = STREAKS.get(player.getUUID());
		int stacks = last == null || now > last.expires() ? 1 : last.stacks() + 1;
		stacks = Math.min(c.steadySwingMaxStacks, stacks);
		STREAKS.put(player.getUUID(), new Streak(stacks, now + c.steadySwingWindowTicks));

		AttributeInstance speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
		if (speed != null && stacks > 0) {
			speed.addOrUpdateTransientModifier(new AttributeModifier(ID, stacks * Skills.stat(player, Stat.STEADY_SWING_PCT),
				AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}

	private static void end(final ServerPlayer player) {
		STREAKS.remove(player.getUUID());
		AttributeInstance speed = player.getAttribute(Attributes.BLOCK_BREAK_SPEED);
		if (speed != null && speed.getModifier(ID) != null) {
			speed.removeModifier(ID);
		}
	}
}
