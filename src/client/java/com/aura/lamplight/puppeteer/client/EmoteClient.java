package com.aura.lamplight.puppeteer.client;

import com.aura.lamplight.puppeteer.Puppeteer;
import com.aura.lamplight.puppeteer.emote.Emote;
import com.aura.lamplight.puppeteer.emote.Emotes;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public final class EmoteClient {
    private EmoteClient() {}

    public static void initialize() {
        EmoteKeys.initialize();
        ClientTickEvents.END_CLIENT_TICK.register(EmoteClient::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
            Puppeteer.id("emote_hint"), EmoteClient::drawHint);
    }

    static @Nullable Emote activeEmote() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return null;
        }
        AnimationClientState.ActiveSet set = AnimationClientState.get(client.player.getId());
        if (set == null) {
            return null;
        }
        for (AnimationClientState.Layer layer : set.layers()) {
            Emote emote = Emotes.byId(layer.animationId());
            if (emote != null) {
                return emote;
            }
        }
        return null;
    }

    private static void tick(final Minecraft client) {
        boolean clicked = false;
        while (EmoteKeys.WHEEL.consumeClick()) {
            clicked = true;
        }
        if (clicked && client.player != null && !client.player.isSpectator()
            && client.gui.screen() == null && EmoteKeys.WHEEL.isDown()) {
            client.gui.setScreen(new EmoteWheelScreen());
        }
    }

    private static void drawHint(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        Emote emote = activeEmote();
        if (emote == null || emote.type() != Emote.Type.HELD || client.gui.screen() != null) {
            return;
        }
        g.centeredText(client.font,
            Component.translatable("gui.lamplight.emote.exit_hint", client.options.keyShift.getTranslatedKeyMessage()),
            g.guiWidth() / 2, g.guiHeight() - 84, 0xFFCCCCCC);
    }
}
