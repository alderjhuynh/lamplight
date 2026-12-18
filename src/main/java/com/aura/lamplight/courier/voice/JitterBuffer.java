package com.aura.lamplight.courier.voice;

import java.util.TreeMap;

public final class JitterBuffer {

	private static final long FRAME_NS = VoiceRules.FRAME_MILLIS * 1_000_000L;
	private static final long RESET_GAP_NS = 240_000_000L;
	private static final int MAX_QUEUED = 12;
	private static final int MIN_TARGET = 2;
	private static final int MAX_TARGET = 6;

	public record Frame(byte[] packet, boolean recoverPrevious) {
	}

	private final TreeMap<Integer, byte[]> packets = new TreeMap<>();
	private long lastArrival;
	private long firstArrival;
	private int highest = -1;
	private int next = -1;
	private int missing;
	private int depth;
	private double jitter;

	public synchronized void offer(int sequence, byte[] packet, long nowNanos) {
		if (sequence < 0) {
			return;
		}
		if (highest >= 0 && nowNanos - lastArrival > RESET_GAP_NS) {
			reset();
		}
		if (sequence < next || packets.putIfAbsent(sequence, packet) != null) {
			return;
		}
		if (packets.size() == 1 && next < 0) {
			firstArrival = nowNanos;
		}
		if (sequence > highest) {
			if (highest >= 0) {
				long expected = (sequence - highest) * FRAME_NS;
				long variation = Math.min(120_000_000L, Math.abs(nowNanos - lastArrival - expected));
				jitter += (variation - jitter) / 16.0;
			}
			highest = sequence;
			lastArrival = nowNanos;
		}
		while (packets.size() > MAX_QUEUED) {
			packets.pollFirstEntry();
		}
	}

	public synchronized Frame poll(long nowNanos) {
		int target = Math.clamp(2 + (int) Math.round(3.0 * jitter / FRAME_NS), MIN_TARGET, MAX_TARGET);
		if (next < 0) {
			if (packets.isEmpty() || nowNanos - firstArrival < target * FRAME_NS) {
				return null;
			}
			next = packets.firstKey();
			depth = target;
		} else if (packets.isEmpty() && depth < target) {
			depth++;
			return new Frame(null, false);
		}

		if (!packets.isEmpty() && (long) packets.lastKey() - next > target + 4) {
			next = Math.max(packets.firstKey(), packets.lastKey() - target);
			packets.headMap(next).clear();
		}

		byte[] packet = packets.remove(next++);
		if (packet != null) {
			missing = 0;
			return new Frame(packet, false);
		}
		if (++missing > 3 && packets.isEmpty()) {
			reset();
			return null;
		}
		byte[] following = packets.get(next);
		return new Frame(following, following != null);
	}

	public synchronized void clear() {
		reset();
		jitter = 0.0;
	}

	private void reset() {
		packets.clear();
		next = -1;
		highest = -1;
		missing = 0;
	}
}
