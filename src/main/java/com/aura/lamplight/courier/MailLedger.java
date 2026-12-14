package com.aura.lamplight.courier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MailLedger {
	private final int cap;
	private final Map<UUID, List<CourierMessage>> boxes = new HashMap<>();
	private long nextSeq;

	public MailLedger(int cap) {
		this(cap, 1L, Map.of());
	}

	public MailLedger(int cap, long nextSeq, Map<UUID, List<CourierMessage>> restored) {
		this.cap = cap;
		this.nextSeq = Math.max(1L, nextSeq);
		restored.forEach((owner, messages) -> {
			List<CourierMessage> sorted = new ArrayList<>(messages);
			sorted.sort((a, b) -> Long.compare(a.seq(), b.seq()));
			this.boxes.put(owner, sorted);
			for (CourierMessage m : sorted) {
				this.nextSeq = Math.max(this.nextSeq, m.seq() + 1);
			}
			this.trim(sorted);
		});
	}

	public synchronized CourierMessage append(UUID from, String fromName, UUID to, String toName, long nowMillis, String text) {
		if (from.equals(to)) {
			throw new IllegalArgumentException("cannot message self");
		}
		CourierMessage message = new CourierMessage(this.nextSeq++, from, fromName, to, toName, nowMillis, text);
		this.put(from, message);
		this.put(to, message);
		return message;
	}

	public synchronized List<CourierMessage> since(UUID owner, long afterSeq, int limit) {
		List<CourierMessage> box = this.boxes.get(owner);
		if (box == null) {
			return List.of();
		}
		List<CourierMessage> out = new ArrayList<>(Math.min(limit, box.size()));
		for (CourierMessage m : box) {
			if (m.seq() > afterSeq) {
				out.add(m);
				if (out.size() >= limit) {
					break;
				}
			}
		}
		return out;
	}

	public synchronized long nextSeq() {
		return this.nextSeq;
	}

	public synchronized Map<UUID, List<CourierMessage>> snapshot() {
		Map<UUID, List<CourierMessage>> copy = new HashMap<>();
		this.boxes.forEach((owner, box) -> copy.put(owner, new ArrayList<>(box)));
		return copy;
	}

	private void put(UUID owner, CourierMessage message) {
		List<CourierMessage> box = this.boxes.computeIfAbsent(owner, k -> new ArrayList<>());
		box.add(message);
		this.trim(box);
	}

	private void trim(List<CourierMessage> box) {
		int excess = box.size() - this.cap;
		if (excess > 0) {
			box.subList(0, excess).clear();
		}
	}
}
