package com.aura.lamplight.arcanum.client;

import com.aura.lamplight.arcanum.client.ability.*;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import com.aura.lamplight.arcanum.synergy.SynergyTooltip;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public class ArcanumClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {

		com.aura.lamplight.arcanum.client.fx.SpeedFx.init();
		ClientTickEvents.END_CLIENT_TICK.register(com.aura.lamplight.arcanum.client.fx.SpeedFx::tick);

		ClientTickEvents.START_CLIENT_TICK.register(StunClient::tick);
		ClientTickEvents.END_CLIENT_TICK.register(Aerodynamics::tick);
		ClientTickEvents.END_CLIENT_TICK.register(Skim::tick);
		ClientTickEvents.END_CLIENT_TICK.register(WallRun::tick);
		ClientTickEvents.END_CLIENT_TICK.register(Dash::tick);
		ClientTickEvents.END_CLIENT_TICK.register(Sidestep::tick);
		ClientTickEvents.END_CLIENT_TICK.register(Slide::tick);
		ClientTickEvents.END_CLIENT_TICK.register(DodgeRoll::tick);
		ClientTickEvents.END_CLIENT_TICK.register(DoubleJump::tick);
		ClientTickEvents.END_CLIENT_TICK.register(WaveDash::tick);
		ClientTickEvents.END_CLIENT_TICK.register(com.aura.lamplight.arcanum.client.ability.MovementPoseReporter::tick);
		ClientTickEvents.END_CLIENT_TICK.register(FlowGlide::tick);
		ClientTickEvents.END_CLIENT_TICK.register(JetGlide::tick);
		ClientTickEvents.END_CLIENT_TICK.register(GlideCamera::tick);
		ClientTickEvents.END_CLIENT_TICK.register(ResonanceClientState::tick);
		ClientTickEvents.END_CLIENT_TICK.register(ResonanceWorldDisplay::tick);

		ClientPlayNetworking.registerGlobalReceiver(ArcanumPackets.ResonanceSyncPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> ResonanceClientState.accept(payload));
		});

		ClientPlayNetworking.registerGlobalReceiver(ArcanumPackets.ResonanceDisplayPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> ResonanceWorldDisplay.accept(payload));
		});

		ClientPlayNetworking.registerGlobalReceiver(ArcanumPackets.JetBoostPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> JetGlide.setBoost(payload.ticks()));
		});

		ClientPlayNetworking.registerGlobalReceiver(ArcanumPackets.KnockbackBlendPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> KnockbackBlend.apply(context.client().player, payload.pushX(), payload.pushZ()));
		});

		ClientPlayNetworking.registerGlobalReceiver(ArcanumPackets.StunPayload.TYPE, (payload, context) ->
				context.client().execute(() -> StunClient.accept(payload.ticks())));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> StunClient.clear());

		FirstBloodClient.register();

		ResonanceWorldDisplay.register();

		SynergyTooltip.setAltDownSupplier(() -> Minecraft.getInstance().hasAltDown());
	}
}
