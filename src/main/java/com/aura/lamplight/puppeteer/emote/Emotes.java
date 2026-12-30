package com.aura.lamplight.puppeteer.emote;

import com.aura.lamplight.puppeteer.Puppeteer;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class Emotes {
    private Emotes() {}

    private static final Map<Identifier, Emote> BY_ID = new LinkedHashMap<>();

    static {
        register("cartwheel", Emote.Type.ONE_SHOT, 22.0F);
        register("meditation_mode", Emote.Type.HELD, 60.0F);
        register("flippin_fancy", Emote.Type.HELD, 60.0F);
        register("67", Emote.Type.HELD, 50.0F);
        register("anime_embarrassed", Emote.Type.HELD, 115.0F);
        register("backflip", Emote.Type.HELD, 27.0F);
        register("bow", Emote.Type.HELD, 36.0F);
        register("breakdance", Emote.Type.HELD, 116.0F);
        register("clap", Emote.Type.HELD, 7.0F);
        register("coin_flip", Emote.Type.ONE_SHOT, 48.0F);
        register("coin_toss_loop", Emote.Type.HELD, 54.0F);
        register("criss_cross", Emote.Type.HELD, 70.0F);
        register("death_drop", Emote.Type.HELD, 30.0F);
        register("devious_intentions", Emote.Type.HELD, 100.0F);
        register("ear_scratch", Emote.Type.HELD, 60.0F);
        register("evil_laugh", Emote.Type.HELD, 30.0F);
        register("exclaimed_point", Emote.Type.HELD, 52.0F);
        register("flop", Emote.Type.HELD, 40.0F);
        register("griddy", Emote.Type.HELD, 30.0F);
        register("howling", Emote.Type.ONE_SHOT, 66.0F);
        register("kicking_my_feet", Emote.Type.HELD, 35.0F);
        register("kiss", Emote.Type.ONE_SHOT, 26.0F);
        register("loaf", Emote.Type.HELD, 38.0F);
        register("pet_r", Emote.Type.HELD, 20.0F);
        register("possessed", Emote.Type.HELD, 120.0F);
        register("scuba_dance", Emote.Type.HELD, 44.0F);
        register("take_a_knee", Emote.Type.HELD, 148.0F);
        register("the_worm", Emote.Type.HELD, 12.0F);
        register("worship", Emote.Type.HELD, 27.0F);
    }

    private static void register(final String name, final Emote.Type type, final float previewTick) {
        register(name, type, previewTick, 200.0F);
    }

    private static void register(final String name, final Emote.Type type, final float previewTick, final float previewYaw) {
        Identifier id = Puppeteer.id(name);
        BY_ID.put(id, new Emote(id, type, previewTick, previewYaw));
    }

    public static Collection<Emote> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    public static @Nullable Emote byId(final Identifier id) {
        return BY_ID.get(id);
    }
}
