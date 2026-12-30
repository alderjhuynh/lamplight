package com.aura.lamplight.puppeteer.emote;

import net.minecraft.resources.Identifier;

public record Emote(Identifier id, Type type, float previewTick, float previewYaw) {

    public enum Type {
        ONE_SHOT,
        HELD
    }

    public String translationKey() {
        return "emote." + id.getNamespace() + "." + id.getPath();
    }
}
