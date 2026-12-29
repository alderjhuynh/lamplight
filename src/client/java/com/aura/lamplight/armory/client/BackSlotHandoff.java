package com.aura.lamplight.armory.client;

import com.aura.lamplight.puppeteer.animation.AnimationDefinition;
import com.aura.lamplight.puppeteer.animation.AnimationDefinitions;
import com.aura.lamplight.puppeteer.client.AnimationClientState;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.player.Player;

public final class BackSlotHandoff {
	private static final Map<Integer, BackSlotSwapTimer> TIMERS = new HashMap<>();

	private BackSlotHandoff() {
	}

	public static boolean shownInHand(Player player, boolean holding, float partialTick) {
		float now = player.level().getGameTime() + partialTick;
		return TIMERS.computeIfAbsent(player.getId(), id -> new BackSlotSwapTimer())
				.update(holding, runningClip(player), now);
	}

	public static void forget(Player player) {
		TIMERS.remove(player.getId());
	}

	private static BackSlotSwapTimer.Clip runningClip(Player player) {
		AnimationClientState.ActiveSet set = AnimationClientState.get(player.getId());
		if (set == null) {
			return null;
		}
		BackSlotSwapTimer.Clip newest = null;
		for (AnimationClientState.Layer layer : set.layers()) {
			AnimationDefinition definition = AnimationDefinitions.byId(layer.animationId());
			if (definition == null || definition.timing().handoffTick() < 0.0F
					|| newest != null && layer.startGameTime() < newest.start()) {
				continue;
			}
			newest = new BackSlotSwapTimer.Clip(layer.startGameTime(),
					definition.id().getPath().startsWith("back_draw"), definition.timing().handoffTick());
		}
		return newest;
	}
}
