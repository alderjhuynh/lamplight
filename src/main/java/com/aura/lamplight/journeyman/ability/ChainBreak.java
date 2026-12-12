package com.aura.lamplight.journeyman.ability;

public final class ChainBreak {
	private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> Boolean.FALSE);

	private ChainBreak() {
	}

	public static boolean active() {
		return ACTIVE.get();
	}

	public static void run(final Runnable action) {
		if (ACTIVE.get()) {
			return;
		}
		ACTIVE.set(Boolean.TRUE);
		try {
			action.run();
		} finally {
			ACTIVE.set(Boolean.FALSE);
		}
	}
}
