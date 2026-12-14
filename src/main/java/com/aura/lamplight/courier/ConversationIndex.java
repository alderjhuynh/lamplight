package com.aura.lamplight.courier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ConversationIndex {
	private final UUID self;
	private final List<CourierMessage> all = new ArrayList<>();
	private final Map<UUID, List<CourierMessage>> byPeer = new HashMap<>();
	private long lastSeq = 0L;

	public ConversationIndex(UUID self) {
		this.self = self;
	}

	public boolean add(CourierMessage message) {
		if (message.seq() <= this.lastSeq && this.containsSeq(message.seq())) {
			return false;
		}
		int at = Collections.binarySearch(this.all, message, (a, b) -> Long.compare(a.seq(), b.seq()));
		this.all.add(at < 0 ? -at - 1 : at, message);
		List<CourierMessage> thread = this.byPeer.computeIfAbsent(message.peerOf(this.self), k -> new ArrayList<>());
		int tat = Collections.binarySearch(thread, message, (a, b) -> Long.compare(a.seq(), b.seq()));
		thread.add(tat < 0 ? -tat - 1 : tat, message);
		this.lastSeq = Math.max(this.lastSeq, message.seq());
		return true;
	}

	public long lastSeq() {
		return this.lastSeq;
	}

	public List<CourierMessage> conversation(UUID peer) {
		return Collections.unmodifiableList(this.byPeer.getOrDefault(peer, List.of()));
	}

	public List<UUID> peersByRecency() {
		List<UUID> peers = new ArrayList<>(this.byPeer.keySet());
		peers.sort((a, b) -> Long.compare(this.lastOf(b), this.lastOf(a)));
		return peers;
	}

	private long lastOf(UUID peer) {
		List<CourierMessage> thread = this.byPeer.get(peer);
		return thread == null || thread.isEmpty() ? 0L : thread.get(thread.size() - 1).seq();
	}

	private boolean containsSeq(long seq) {
		CourierMessage probe = new CourierMessage(seq, this.self, "", this.self, "", 0L, "");
		return Collections.binarySearch(this.all, probe, (a, b) -> Long.compare(a.seq(), b.seq())) >= 0;
	}
}
