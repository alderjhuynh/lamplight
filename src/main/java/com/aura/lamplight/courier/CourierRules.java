package com.aura.lamplight.courier;

public final class CourierRules {
	public static final int MAX_TEXT_LENGTH = 500;
	public static final int WIRE_TEXT_LENGTH = 1024;
	public static final int MAX_NAME_LENGTH = 16;
	public static final int MAILBOX_CAP = 1000;
	public static final int SYNC_BATCH = 100;

	private CourierRules() {
	}

	public static String sanitize(String raw) {
		if (raw == null) {
			return "";
		}
		StringBuilder out = new StringBuilder(raw.length());
		boolean lastSpace = true;
		for (int i = 0; i < raw.length(); i++) {
			char c = raw.charAt(i);
			if (c == '§') {
				continue;
			}
			if (Character.isWhitespace(c) || Character.isISOControl(c)) {
				if (!lastSpace) {
					out.append(' ');
					lastSpace = true;
				}
				continue;
			}
			out.append(c);
			lastSpace = false;
		}
		int end = out.length();
		if (end > 0 && out.charAt(end - 1) == ' ') {
			out.setLength(end - 1);
		}
		return out.toString();
	}

	public static final class Throttle {
		private final double capacity;
		private final double refillPerMilli;
		private double tokens;
		private long lastMillis;

		public Throttle(int capacity, long millisPerToken, long nowMillis) {
			this.capacity = capacity;
			this.refillPerMilli = 1.0 / millisPerToken;
			this.tokens = capacity;
			this.lastMillis = nowMillis;
		}

		public boolean tryAcquire(long nowMillis) {
			long elapsed = Math.max(0L, nowMillis - this.lastMillis);
			this.lastMillis = nowMillis;
			this.tokens = Math.min(this.capacity, this.tokens + elapsed * this.refillPerMilli);
			if (this.tokens >= 1.0) {
				this.tokens -= 1.0;
				return true;
			}
			return false;
		}
	}
}
