package com.aura.lamplight.courier.voice;

public final class VoiceRules {
	public static final long RING_TIMEOUT_MILLIS = 30_000L;
	public static final int MAX_FRAME_BYTES = 400;
	public static final int FRAME_MILLIS = 20;
	public static final int FRAME_BURST = 100;
	public static final long FRAME_MILLIS_PER_TOKEN = 16L;
	public static final int COMMAND_BURST = 8;
	public static final long COMMAND_MILLIS_PER_TOKEN = 500L;

	private VoiceRules() {
	}
}
