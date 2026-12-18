package com.aura.lamplight.courier.voice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class CallBook {

	public enum Phase {
		RINGING, ACTIVE
	}

	public record Call(UUID id, UUID caller, UUID callee, Phase phase, long startedAtMillis) {

		public UUID peerOf(UUID self) {
			return caller.equals(self) ? callee : caller;
		}

		public boolean involves(UUID player) {
			return caller.equals(player) || callee.equals(player);
		}

		Call with(Phase next, long now) {
			return new Call(id, caller, callee, next, now);
		}
	}

	public enum DialResult {
		OK, SELF, CALLER_BUSY, CALLEE_BUSY
	}

	public record Dialed(DialResult result, Call call) {
	}

	private final Map<UUID, Call> byId = new HashMap<>();
	private final Map<UUID, UUID> callOfPlayer = new HashMap<>();

	public Dialed dial(UUID caller, UUID callee, long now) {
		if (caller.equals(callee)) {
			return new Dialed(DialResult.SELF, null);
		}
		if (callOfPlayer.containsKey(caller)) {
			return new Dialed(DialResult.CALLER_BUSY, null);
		}
		if (callOfPlayer.containsKey(callee)) {
			return new Dialed(DialResult.CALLEE_BUSY, null);
		}
		Call call = new Call(UUID.randomUUID(), caller, callee, Phase.RINGING, now);
		byId.put(call.id(), call);
		callOfPlayer.put(caller, call.id());
		callOfPlayer.put(callee, call.id());
		return new Dialed(DialResult.OK, call);
	}

	public Optional<Call> accept(UUID callee, UUID callId, long now) {
		Call call = byId.get(callId);
		if (call == null || !call.callee().equals(callee) || call.phase() != Phase.RINGING) {
			return Optional.empty();
		}
		Call active = call.with(Phase.ACTIVE, now);
		byId.put(callId, active);
		return Optional.of(active);
	}

	public Optional<Call> end(UUID player, UUID callId) {
		Call call = byId.get(callId);
		if (call == null || !call.involves(player)) {
			return Optional.empty();
		}
		remove(call);
		return Optional.of(call);
	}

	public Optional<Call> dropPlayer(UUID player) {
		UUID id = callOfPlayer.get(player);
		if (id == null) {
			return Optional.empty();
		}
		Call call = byId.get(id);
		if (call == null) {
			callOfPlayer.remove(player);
			return Optional.empty();
		}
		remove(call);
		return Optional.of(call);
	}

	public List<Call> expire(long now, long ringTimeoutMillis) {
		List<Call> expired = new ArrayList<>();
		for (Call call : byId.values()) {
			if (call.phase() == Phase.RINGING && now - call.startedAtMillis() >= ringTimeoutMillis) {
				expired.add(call);
			}
		}
		for (Call call : expired) {
			remove(call);
		}
		return expired;
	}

	public Optional<Call> callOf(UUID player) {
		UUID id = callOfPlayer.get(player);
		return id == null ? Optional.empty() : Optional.ofNullable(byId.get(id));
	}

	public UUID relayTarget(UUID speaker) {
		return callOf(speaker).filter(c -> c.phase() == Phase.ACTIVE).map(c -> c.peerOf(speaker)).orElse(null);
	}

	public List<Call> activeCalls() {
		List<Call> out = new ArrayList<>();
		for (Call call : byId.values()) {
			if (call.phase() == Phase.ACTIVE) {
				out.add(call);
			}
		}
		return out;
	}

	public void clear() {
		byId.clear();
		callOfPlayer.clear();
	}

	public int size() {
		return byId.size();
	}

	private void remove(Call call) {
		byId.remove(call.id());
		callOfPlayer.remove(call.caller(), call.id());
		callOfPlayer.remove(call.callee(), call.id());
	}
}
