package com.aura.lamplight.courier.client;

import com.aura.lamplight.courier.ConversationIndex;
import com.aura.lamplight.courier.CourierMessage;
import com.aura.lamplight.courier.CourierRules;
import com.aura.lamplight.courier.SendMessagePayload;
import com.aura.lamplight.courier.SendResultPayload;
import com.aura.lamplight.courier.SyncRequestPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ClientMailbox {

	public interface Listener {
		void onMessage(CourierMessage message);

		default void onSendResult(UUID clientId, SendResultPayload.Result result) {
		}
	}

	public record Pending(UUID clientId, UUID to, String text) {
	}

	private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
	private static final Map<UUID, Pending> PENDING = new HashMap<>();
	private static ConversationIndex index = null;

	private ClientMailbox() {
	}

	public static void addListener(Listener listener) {
		LISTENERS.add(listener);
	}

	public static void removeListener(Listener listener) {
		LISTENERS.remove(listener);
	}

	static void begin(UUID self) {
		index = new ConversationIndex(self);
		PENDING.clear();
		ClientPlayNetworking.send(new SyncRequestPayload(0L));
	}

	static void end() {
		index = null;
		PENDING.clear();
	}

	public static boolean isActive() {
		return index != null;
	}

	public static List<CourierMessage> conversation(UUID peer) {
		return index == null ? List.of() : index.conversation(peer);
	}

	public static List<UUID> peersByRecency() {
		return index == null ? List.of() : index.peersByRecency();
	}

	public static List<Pending> pendingTo(UUID peer) {
		List<Pending> out = new ArrayList<>();
		for (Pending p : PENDING.values()) {
			if (p.to().equals(peer)) {
				out.add(p);
			}
		}
		return out;
	}

	public static UUID send(UUID to, String text) {
		if (index == null) {
			return null;
		}
		String cleaned = CourierRules.sanitize(text);
		if (cleaned.isEmpty() || cleaned.length() > CourierRules.MAX_TEXT_LENGTH) {
			return null;
		}
		UUID clientId = UUID.randomUUID();
		PENDING.put(clientId, new Pending(clientId, to, cleaned));
		ClientPlayNetworking.send(new SendMessagePayload(clientId, to, cleaned));
		return clientId;
	}

	static void receive(CourierMessage message) {
		if (index != null && index.add(message)) {
			for (Listener l : LISTENERS) {
				l.onMessage(message);
			}
		}
	}

	static void receiveBatch(List<CourierMessage> messages, boolean more) {
		if (index == null) {
			return;
		}
		long before = index.lastSeq();
		for (CourierMessage m : messages) {
			receive(m);
		}
		if (more && index.lastSeq() > before) {
			ClientPlayNetworking.send(new SyncRequestPayload(index.lastSeq()));
		}
	}

	static void receiveResult(SendResultPayload payload) {
		PENDING.remove(payload.clientId());
		for (Listener l : LISTENERS) {
			l.onSendResult(payload.clientId(), payload.result());
		}
	}
}
