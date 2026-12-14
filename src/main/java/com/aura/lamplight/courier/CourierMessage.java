package com.aura.lamplight.courier;

import java.util.UUID;

public record CourierMessage(long seq, UUID from, String fromName, UUID to, String toName, long sentAtMillis, String text) {

	public UUID peerOf(UUID self) {
		return from.equals(self) ? to : from;
	}

	public String peerNameOf(UUID self) {
		return from.equals(self) ? toName : fromName;
	}
}
