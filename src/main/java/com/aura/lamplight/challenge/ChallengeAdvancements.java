package com.aura.lamplight.challenge;

import com.aura.lamplight.Lamplight;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

public final class ChallengeAdvancements {
	private static final Identifier ROOT = Lamplight.id("challenge/root");
	private static final Identifier UNINTENDED = Lamplight.id("challenge/unintended");
	private static final Identifier GOD_COMPLEX = Lamplight.id("challenge/god_complex");

	public static final Set<Identifier> NOT_MILESTONES = Set.of(ROOT, UNINTENDED, GOD_COMPLEX);

	private static final UUID GOD = UUID.fromString("1176ac92-5aec-4761-96ab-6ead488f8bb5");

	private ChallengeAdvancements() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(LeftShoulderViewPayload.TYPE, LeftShoulderViewPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SnapToShoulderPayload.TYPE, SnapToShoulderPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(LeftShoulderViewPayload.TYPE,
				(payload, context) -> grant(context.player(), UNINTENDED));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.getPlayer()));
		ChallengeTracker.init();
	}

	private static void onJoin(ServerPlayer player) {
		if (player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) == 0
				&& ServerPlayNetworking.canSend(player, SnapToShoulderPayload.TYPE)) {
			ServerPlayNetworking.send(player, SnapToShoulderPayload.INSTANCE);
		}
		if (GOD.equals(player.getUUID())) {
			grant(player, GOD_COMPLEX);
		}
	}

	static void grant(ServerPlayer player, String name) {
		grant(player, Lamplight.id("challenge/" + name));
	}

	private static void grant(ServerPlayer player, Identifier id) {
		AdvancementHolder holder = player.level().getServer().getAdvancements().get(id);
		if (holder != null) {
			player.getAdvancements().award(holder, "granted");
		}
	}
}
