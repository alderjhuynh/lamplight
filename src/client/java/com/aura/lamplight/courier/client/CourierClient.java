package com.aura.lamplight.courier.client;

import com.aura.lamplight.courier.DeliverPayload;
import com.aura.lamplight.courier.SendResultPayload;
import com.aura.lamplight.courier.SyncBatchPayload;
import com.aura.lamplight.courier.client.phone.PhoneKeybindings;
import com.aura.lamplight.courier.client.voice.ClientCalls;
import com.aura.lamplight.courier.voice.CallEventPayload;
import com.aura.lamplight.courier.voice.VoiceFramePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class CourierClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(DeliverPayload.TYPE, (payload, context) ->
				context.client().execute(() -> ClientMailbox.receive(payload.message())));
		ClientPlayNetworking.registerGlobalReceiver(SyncBatchPayload.TYPE, (payload, context) ->
				context.client().execute(() -> ClientMailbox.receiveBatch(payload.messages(), payload.more())));
		ClientPlayNetworking.registerGlobalReceiver(SendResultPayload.TYPE, (payload, context) ->
				context.client().execute(() -> ClientMailbox.receiveResult(payload)));

		ClientPlayNetworking.registerGlobalReceiver(CallEventPayload.TYPE, (payload, context) ->
				context.client().execute(() -> ClientCalls.onEvent(payload)));
		ClientPlayNetworking.registerGlobalReceiver(VoiceFramePayload.TYPE, (payload, context) ->
				ClientCalls.onFrame(payload));

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			if (client.player != null && ClientPlayNetworking.canSend(com.aura.lamplight.courier.SyncRequestPayload.TYPE)) {
				ClientMailbox.begin(client.player.getUUID());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ClientMailbox.end();
			ClientCalls.reset();
		});

		PhoneKeybindings.register();
		ClientCalls.register();
	}
}
