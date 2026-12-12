package com.aura.lamplight.journeyman.client;

import com.aura.lamplight.client.LamplightKeyCategories;
import com.aura.lamplight.journeyman.gear.GearTooltip;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

public final class JourneymanClient implements ClientModInitializer {
	private static final KeyMapping OPEN = KeyMappingHelper.registerKeyMapping(new KeyMapping(
		"key.lamplight.journeyman", InputConstants.Type.KEYSYM, InputConstants.KEY_H, LamplightKeyCategories.MAIN));

	public static boolean isOpenKey(final KeyEvent event) {
		return OPEN.matches(event);
	}

	@Override
	public void onInitializeClient() {
		GearTooltip.setAltSupplier(() -> {
			Minecraft client = Minecraft.getInstance();
			return client.getWindow() != null
				&& (InputConstants.isKeyDown(client.getWindow(), InputConstants.KEY_LALT)
					|| InputConstants.isKeyDown(client.getWindow(), InputConstants.KEY_RALT));
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (OPEN.consumeClick()) {
				if (client.level != null && client.player != null && client.gui.screen() == null) {
					client.gui.setScreen(new JourneymanScreen());
				}
			}
		});
	}
}
