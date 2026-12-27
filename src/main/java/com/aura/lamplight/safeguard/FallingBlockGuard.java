package com.aura.lamplight.safeguard;

import com.aura.lamplight.Lamplight;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class FallingBlockGuard {
	private static final int ENTITIES_PER_WINDOW = 64;
	private static final int WINDOW_TICKS = 20;
	private static final int LOG_COOLDOWN_TICKS = 1200;

	private static final class Budget {
		long windowStart;
		long lastLog = -LOG_COOLDOWN_TICKS;
		int used;
	}

	private static final Map<ServerLevel, Budget> BUDGETS = new WeakHashMap<>();

	private FallingBlockGuard() {
	}

	public static boolean settleIfOverBudget(BlockState state, ServerLevel level, BlockPos pos) {
		if (!FallingBlock.isFree(level.getBlockState(pos.below())) || pos.getY() <= level.getMinY()) {
			return false;
		}
		long now = level.getGameTime();
		Budget budget = BUDGETS.computeIfAbsent(level, k -> new Budget());
		if (now - budget.windowStart >= WINDOW_TICKS) {
			budget.windowStart = now;
			budget.used = 0;
		}
		if (budget.used < ENTITIES_PER_WINDOW) {
			budget.used++;
			return false;
		}

		BlockPos.MutableBlockPos target = pos.mutable().move(0, -1, 0);
		while (target.getY() > level.getMinY() && FallingBlock.isFree(level.getBlockState(target.below()))) {
			target.move(0, -1, 0);
		}
		level.setBlock(pos, state.getFluidState().createLegacyBlock(), 3);
		level.setBlock(target, state, 3);

		if (now - budget.lastLog >= LOG_COOLDOWN_TICKS) {
			budget.lastLog = now;
			Lamplight.LOGGER.warn("[FallingBlockGuard] {} mass collapse at {} ({}); settling without entities",
				level.dimension().identifier(), pos.toShortString(), state.getBlock());
		}
		return true;
	}
}
