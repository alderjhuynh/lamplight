package com.aura.lamplight.courier.client.phone;

import com.aura.lamplight.courier.client.voice.ClientCalls;
import com.aura.lamplight.wayfarer.client.input.MapKeybindings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class PhoneKeybindings {

	public static final KeyMapping OPEN_PHONE = new KeyMapping(
			"key.lamplight.open_phone", GLFW.GLFW_KEY_O, MapKeybindings.CATEGORY);

	public static final KeyMapping ANSWER_CALL = new KeyMapping(
			"key.lamplight.answer_call", GLFW.GLFW_KEY_RIGHT_BRACKET, MapKeybindings.CATEGORY);
	public static final KeyMapping DECLINE_CALL = new KeyMapping(
			"key.lamplight.decline_call", GLFW.GLFW_KEY_LEFT_BRACKET, MapKeybindings.CATEGORY);
	public static final KeyMapping TOGGLE_MUTE = new KeyMapping(
			"key.lamplight.toggle_mute", GLFW.GLFW_KEY_BACKSLASH, MapKeybindings.CATEGORY);

	private PhoneKeybindings() {
	}

	public static void register() {
		KeyMappingHelper.registerKeyMapping(OPEN_PHONE);
		KeyMappingHelper.registerKeyMapping(ANSWER_CALL);
		KeyMappingHelper.registerKeyMapping(DECLINE_CALL);
		KeyMappingHelper.registerKeyMapping(TOGGLE_MUTE);
		ClientTickEvents.END_CLIENT_TICK.register(PhoneKeybindings::tick);
	}

	private static void tick(Minecraft mc) {
		while (OPEN_PHONE.consumeClick()) {
			if (mc.player != null && mc.gui.screen() == null) {
				mc.setScreenAndShow(new PhoneScreen());
			}
		}
		while (ANSWER_CALL.consumeClick()) {
			ClientCalls.answer();
		}
		while (DECLINE_CALL.consumeClick()) {
			ClientCalls.hangUp();
		}
		while (TOGGLE_MUTE.consumeClick()) {
			ClientCalls.toggleMute();
		}
	}
}
