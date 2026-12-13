package com.aura.lamplight.armory.client;

import com.aura.lamplight.armory.ArmorLoadouts;
import com.aura.lamplight.armory.LoadoutSwitchPayload;
import com.aura.lamplight.client.LamplightKeyCategories;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class ArmorLoadoutClient implements ClientModInitializer {
	private static KeyMapping modifierKey;
	private static KeyMapping[] loadoutKeys;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = LamplightKeyCategories.MAIN;
		modifierKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.lamplight.loadout_modifier", InputConstants.Type.KEYSYM, InputConstants.KEY_LALT, category));
		loadoutKeys = new KeyMapping[ArmorLoadouts.COUNT];
		for (int i = 0; i < ArmorLoadouts.COUNT; i++) {
			loadoutKeys[i] = KeyMappingHelper.registerKeyMapping(new KeyMapping(
					"key.lamplight.loadout_" + (i + 1),
					InputConstants.Type.KEYSYM,
					InputConstants.KEY_1 + i,
					category));
		}

		ClientTickEvents.END_CLIENT_TICK.register(ArmorLoadoutClient::endTick);
	}

	public static boolean isModifierDown() {
		return modifierKey != null && modifierKey.isDown();
	}

	public static boolean isLoadoutKey(KeyMapping mapping) {
		if (loadoutKeys == null) {
			return false;
		}
		for (KeyMapping key : loadoutKeys) {
			if (key.same(mapping)) {
				return true;
			}
		}
		return false;
	}

	private static void endTick(Minecraft client) {
		int chosen = -1;
		for (int i = 0; i < loadoutKeys.length; i++) {
			while (loadoutKeys[i].consumeClick()) {
				chosen = i;
			}
		}

		if (chosen < 0 || client.player == null || client.level == null
				|| client.gui.screen() != null || !isModifierDown()) {
			return;
		}
		if (!ClientPlayNetworking.canSend(LoadoutSwitchPayload.TYPE)) {
			return;
		}

		ClientPlayNetworking.send(new LoadoutSwitchPayload(chosen));
	}
}
