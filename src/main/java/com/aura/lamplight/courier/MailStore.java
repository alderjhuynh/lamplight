package com.aura.lamplight.courier;

import com.aura.lamplight.Lamplight;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MailStore extends SavedData {

	private static final Codec<MailStore> CODEC = RecordCodecBuilder.create(instance ->
			instance.group(
					Codec.LONG.optionalFieldOf("next_seq", 1L).forGetter(store -> store.ledger.nextSeq()),
					Codec.unboundedMap(UUIDUtil.STRING_CODEC, CourierCodecs.PERSISTENT.listOf())
							.optionalFieldOf("boxes", Map.of()).forGetter(store -> store.ledger.snapshot()))
					.apply(instance, MailStore::new));

	public static final SavedDataType<MailStore> TYPE = new SavedDataType<>(
			Lamplight.id("courier_mail"), MailStore::new, CODEC, null);

	private final MailLedger ledger;

	public MailStore() {
		this.ledger = new MailLedger(CourierRules.MAILBOX_CAP);
	}

	private MailStore(long nextSeq, Map<UUID, List<CourierMessage>> boxes) {
		this.ledger = new MailLedger(CourierRules.MAILBOX_CAP, nextSeq, boxes);
	}

	public static MailStore get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	public CourierMessage append(UUID from, String fromName, UUID to, String toName, long nowMillis, String text) {
		CourierMessage message = this.ledger.append(from, fromName, to, toName, nowMillis, text);
		this.setDirty();
		return message;
	}

	public List<CourierMessage> since(UUID owner, long afterSeq, int limit) {
		return this.ledger.since(owner, afterSeq, limit);
	}
}
