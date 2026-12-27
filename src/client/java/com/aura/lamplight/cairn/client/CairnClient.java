package com.aura.lamplight.cairn.client;

import com.aura.lamplight.cairn.CairnConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class CairnClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CairnConfig.get();
		ClientTickEvents.START_CLIENT_TICK.register(client -> BandParticles.resetBudget());
		ClientTickEvents.END_CLIENT_TICK.register(StructureVoidOverlay::tick);
	}
}