package com.aura.lamplight.puppeteer.client;

import com.aura.lamplight.puppeteer.Puppeteer;
import com.aura.lamplight.puppeteer.emote.Emote;
import com.aura.lamplight.puppeteer.emote.Emotes;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

final class EmoteSlots {
    private EmoteSlots() {}

    static final int COUNT = 8;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lamplight_emote_slots.json");
    private static final Identifier[] SLOTS = new Identifier[COUNT];
    private static boolean loaded;

    static @Nullable Emote get(final int slot) {
        load();
        return SLOTS[slot] == null ? null : Emotes.byId(SLOTS[slot]);
    }

    static void set(final int slot, final @Nullable Emote emote) {
        load();
        SLOTS[slot] = emote == null ? null : emote.id();
        save();
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (!Files.exists(FILE)) {
            return;
        }
        try {
            JsonArray array = JsonParser.parseString(Files.readString(FILE)).getAsJsonArray();
            for (int i = 0; i < Math.min(COUNT, array.size()); i++) {
                JsonElement element = array.get(i);
                SLOTS[i] = element.isJsonNull() ? null : Identifier.tryParse(element.getAsString());
            }
        } catch (IOException | RuntimeException e) {
            Puppeteer.LOGGER.warn("Could not read emote slots from {}", FILE, e);
        }
    }

    private static void save() {
        JsonArray array = new JsonArray();
        for (Identifier id : SLOTS) {
            if (id == null) {
                array.add(JsonNull.INSTANCE);
            } else {
                array.add(id.toString());
            }
        }
        try {
            Files.writeString(FILE, array.toString());
        } catch (IOException e) {
            Puppeteer.LOGGER.warn("Could not save emote slots to {}", FILE, e);
        }
    }
}
