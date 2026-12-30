package com.aura.lamplight.arcanum;

import com.aura.lamplight.arcanum.command.ArcanumTestCommand;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import com.aura.lamplight.arcanum.server.AerodynamicsHandler;
import com.aura.lamplight.arcanum.server.DashHandler;
import com.aura.lamplight.arcanum.server.DoubleJumpHandler;
import com.aura.lamplight.arcanum.server.CapstoneHandler;
import com.aura.lamplight.arcanum.server.FlowGlideHandler;
import com.aura.lamplight.arcanum.server.RebuildHandler;
import com.aura.lamplight.arcanum.server.JetServerHandler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Arcanum implements ModInitializer {
	public static final String MOD_ID = "lamplight";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Arcanum initialized");

		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.GlidePayload.TYPE, ArcanumPackets.GlidePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.MovementPosePayload.TYPE, ArcanumPackets.MovementPosePayload.CODEC);
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(ArcanumPackets.MovementPosePayload.TYPE,
				(payload, context) -> context.server().execute(() -> com.aura.lamplight.puppeteer.MovementPoseState.set(
						context.player(), payload.sliding(), payload.waveDashing())));
		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.AerodynamicsPayload.TYPE, ArcanumPackets.AerodynamicsPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.DashPayload.TYPE, ArcanumPackets.DashPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.DodgeRollPayload.TYPE, ArcanumPackets.DodgeRollPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.SidestepPayload.TYPE, ArcanumPackets.SidestepPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.DoubleJumpPayload.TYPE, ArcanumPackets.DoubleJumpPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.FlowGlidePayload.TYPE, ArcanumPackets.FlowGlidePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.WallRunPayload.TYPE, ArcanumPackets.WallRunPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.SkimPayload.TYPE, ArcanumPackets.SkimPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ArcanumPackets.ResonanceProbePayload.TYPE, ArcanumPackets.ResonanceProbePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ArcanumPackets.JetBoostPayload.TYPE, ArcanumPackets.JetBoostPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ArcanumPackets.KnockbackBlendPayload.TYPE, ArcanumPackets.KnockbackBlendPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ArcanumPackets.StunPayload.TYPE, ArcanumPackets.StunPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ArcanumPackets.ResonanceSyncPayload.TYPE, ArcanumPackets.ResonanceSyncPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ArcanumPackets.ResonanceDisplayPayload.TYPE, ArcanumPackets.ResonanceDisplayPayload.CODEC);

		JetServerHandler.register();
		AerodynamicsHandler.register();
		DashHandler.register();
		com.aura.lamplight.arcanum.server.DodgeRollHandler.register();
		com.aura.lamplight.arcanum.server.DefenseHandler.register();
		DoubleJumpHandler.register();
		FlowGlideHandler.register();
		com.aura.lamplight.arcanum.server.WallRunHandler.register();
		com.aura.lamplight.arcanum.server.SkimHandler.register();
		com.aura.lamplight.arcanum.server.ZephyrState.init();
		com.aura.lamplight.arcanum.server.StunHandler.register();
		CapstoneHandler.register();
		com.aura.lamplight.arcanum.server.ArmorEnchantGuard.register();
		RebuildHandler.register();
		com.aura.lamplight.arcanum.server.BorrowedTimeHandler.register();
		com.aura.lamplight.arcanum.server.ArsenalHandler.register();
		com.aura.lamplight.arcanum.server.SpellguardHandler.register();
		com.aura.lamplight.arcanum.server.ResonanceProbeHandler.register();
		ArcanumTestCommand.register();

		ServerTickEvents.END_SERVER_TICK.register(JetServerHandler::tick);
		ServerTickEvents.END_SERVER_TICK.register(FlowGlideHandler::tick);
		ServerTickEvents.END_SERVER_TICK.register(com.aura.lamplight.arcanum.server.WallRunHandler::tick);
		ServerTickEvents.END_SERVER_TICK.register(com.aura.lamplight.arcanum.server.SkimHandler::tick);
		ServerTickEvents.END_SERVER_TICK.register(com.aura.lamplight.arcanum.server.MovementVerifier::tick);

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			JetServerHandler.clear(handler.getPlayer().getUUID());
			FlowGlideHandler.clear(handler.getPlayer().getUUID());
			com.aura.lamplight.arcanum.server.WallRunHandler.clear(handler.getPlayer().getUUID());
			com.aura.lamplight.arcanum.server.SkimHandler.clear(handler.getPlayer().getUUID());
			com.aura.lamplight.arcanum.server.MovementVerifier.clear(handler.getPlayer().getUUID());
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
