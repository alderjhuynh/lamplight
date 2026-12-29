package com.aura.lamplight.armory.client;

final class BackSlotSwapTimer {
	record Clip(long start, boolean draws, float handoffTick) {}
	static final float CLIP_WAIT_TICKS = 20.0F;
	static final float UNSEEN_TICKS = 5.0F;
	private static final long NONE = Long.MIN_VALUE;

	private boolean shownInHand;
	private float lastAsked = Float.NEGATIVE_INFINITY;
	private float changedAt;
	private boolean changing;
	private long seenClip = NONE;
	private float seenAt;
	private long followed = NONE;
	private long finished = NONE;

	boolean update(boolean holding, Clip clip, float now) {
		if (clip != null && clip.start() != seenClip) {
			seenClip = clip.start();
			seenAt = now;
		}
		boolean unseen = now - lastAsked > UNSEEN_TICKS;
		lastAsked = now;
		if (unseen || holding == shownInHand) {
			return settle(holding);
		}
		if (!changing) {
			changing = true;
			changedAt = now;
		}
		if (clip != null && clip.draws() == holding && clip.start() != finished) {
			followed = clip.start();
			return now - seenAt >= clip.handoffTick() ? settle(holding) : shownInHand;
		}
		if (followed != NONE || now - changedAt > CLIP_WAIT_TICKS) {
			return settle(holding);
		}
		return shownInHand;
	}

	private boolean settle(boolean holding) {
		if (followed != NONE) {
			finished = followed;
		}
		followed = NONE;
		changing = false;
		shownInHand = holding;
		return holding;
	}
}
