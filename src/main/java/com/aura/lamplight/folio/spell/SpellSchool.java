package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Arrays;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public enum SpellSchool {
    ICE("ice", "Ice"),
    LIGHTNING("lightning", "Lightning"),
    NATURE("nature", "Nature"),
    ARCANE("arcane", "Arcane"),
    FLAME("flame", "Flame"),
    BLOOD("blood", "Blood"),
    WIND("wind", "Wind"),
    HOLY("holy", "Holy");

    public static final Codec<SpellSchool> CODEC = Codec.STRING.comapFlatMap(SpellSchool::parse, SpellSchool::id);

    private final String id;
    private final String displayName;

    private static DataResult<SpellSchool> parse(final String raw) {
        String path = raw.startsWith(Folio.MOD_ID + ":") ? raw.substring(Folio.MOD_ID.length() + 1) : raw;
        return Arrays.stream(values())
            .filter(school -> school.id.equals(path))
            .<DataResult<SpellSchool>>map(DataResult::success)
            .findFirst()
            .orElseGet(() -> DataResult.error(() -> "Unknown spell school: " + raw));
    }

    SpellSchool(final String id, final String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() {
        return id;
    }

    public Component displayName() {
        return Component.translatable("school.lamplight." + id);
    }

    public Identifier scrollItemId() {
        return Folio.id(id + "_scroll");
    }

    @Override
    public String toString() {
        return displayName;
    }
}
