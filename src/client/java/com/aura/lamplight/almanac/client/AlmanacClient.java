package com.aura.lamplight.almanac.client;

import com.aura.lamplight.almanac.Almanac;
import com.aura.lamplight.almanac.AlmanacGameRules;
import com.aura.lamplight.almanac.AlmanacSeasonsPayload;
import com.aura.lamplight.almanac.AlmanacSettings;
import com.aura.lamplight.almanac.AlmanacSync;
import com.aura.lamplight.almanac.client.tint.SeasonColormaps;
import com.aura.lamplight.almanac.client.tint.SeasonalTint;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public class AlmanacClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SeasonColormaps.register();
		ClientTickEvents.END_CLIENT_TICK.register(SeasonalTint::tick);

		ClientPlayNetworking.registerGlobalReceiver(AlmanacSync.TYPE, (payload, context) ->
				context.client().execute(() -> AlmanacSettings.useSynced(payload.settings())));
		ClientPlayNetworking.registerGlobalReceiver(AlmanacSeasonsPayload.TYPE, (payload, context) ->
				context.client().execute(() -> AlmanacGameRules.setClientSeasons(payload.enabled())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			AlmanacSettings.useLocal();
			AlmanacGameRules.setClientSeasons(true);
		});

		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, Almanac.id("clock_readout"),
				new ClockReadout());
	}
}
