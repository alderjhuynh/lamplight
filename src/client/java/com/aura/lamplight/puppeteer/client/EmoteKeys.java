package com.aura.lamplight.puppeteer.client;

import com.aura.lamplight.client.LamplightKeyCategories;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class EmoteKeys {
    private EmoteKeys() {}

    public static final KeyMapping WHEEL = KeyMappingHelper.registerKeyMapping(
        new KeyMapping("key.lamplight.emote_wheel", GLFW.GLFW_KEY_R, LamplightKeyCategories.MAIN));

    public static void initialize() {
    }
}
