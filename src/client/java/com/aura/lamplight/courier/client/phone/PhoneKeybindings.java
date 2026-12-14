package com.aura.lamplight.courier.client.phone;

import com.aura.lamplight.wayfarer.client.input.MapKeybindings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class PhoneKeybindings {

	public static final KeyMapping OPEN_PHONE = new KeyMapping(
			"key.lamplight.open_phone", GLFW.GLFW_KEY_O, MapKeybindings.CATEGORY);

	private PhoneKeybindings() {
	}

	public static void register() {
		KeyMappingHelper.registerKeyMapping(OPEN_PHONE);
		ClientTickEvents.END_CLIENT_TICK.register(PhoneKeybindings::tick);
	}

	private static void tick(Minecraft mc) {
		while (OPEN_PHONE.consumeClick()) {
			if (mc.player != null && mc.gui.screen() == null) {
				// mc.setScreenAndShow(new PhoneScreen());
			}
		}
	}
}
