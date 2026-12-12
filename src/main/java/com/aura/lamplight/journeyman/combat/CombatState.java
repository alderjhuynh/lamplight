package com.aura.lamplight.journeyman.combat;

import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CombatState {
	private static final Map<UUID, CombatState> STATES = new HashMap<>();
	public static final int COMBO_WINDOW_TICKS = 60;

	public int combo;
	public long lastHitTick = Long.MIN_VALUE / 2;
	public long lastSwingTick = Long.MIN_VALUE / 2;
	public int echoCounter;
	public long secondWindReadyTick;

	public static CombatState of(final Player player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new CombatState());
	}

	public static void forget(final UUID id) {
		STATES.remove(id);
	}

	public int activeCombo(final long now) {
		return now - lastHitTick <= COMBO_WINDOW_TICKS ? combo : 0;
	}

	public int registerHit(final long now) {
		combo = activeCombo(now) + 1;
		lastHitTick = now;
		return combo;
	}
}
