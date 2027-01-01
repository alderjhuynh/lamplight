package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.spell.SpellSchool;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;

public record WarlockData(Optional<SpellSchool> pact, Map<SpellSchool, God> gods) {
    public record God(double devotion, List<Identifier> spells, List<String> nodes) {
        public static final God NONE = new God(0.0D, List.of(), List.of());

        public static final Codec<God> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("devotion", 0.0D).forGetter(God::devotion),
            Identifier.CODEC.listOf().optionalFieldOf("spells", List.of()).forGetter(God::spells),
            Codec.STRING.listOf().optionalFieldOf("nodes", List.of()).forGetter(God::nodes)
        ).apply(i, God::new));

        public int rank() {
            return WarlockRules.rank(this.devotion);
        }

        public int points() {
            return WarlockRules.points(this.devotion);
        }

        public God withDevotion(final double value) {
            return new God(Math.max(0.0D, value), this.spells, this.nodes);
        }

        public God withSpells(final List<Identifier> value) {
            return new God(this.devotion, List.copyOf(value), this.nodes);
        }

        public God withNodes(final List<String> value) {
            return new God(this.devotion, this.spells, List.copyOf(value));
        }
    }

    public static final WarlockData NONE = new WarlockData(Optional.empty(), Map.of());

    public static final Codec<WarlockData> CODEC = RecordCodecBuilder.create(i -> i.group(
        SpellSchool.CODEC.optionalFieldOf("pact").forGetter(WarlockData::pact),
        Codec.unboundedMap(SpellSchool.CODEC, God.CODEC).optionalFieldOf("gods", Map.of()).forGetter(WarlockData::gods)
    ).apply(i, WarlockData::new));

    public God god(final SpellSchool school) {
        return this.gods.getOrDefault(school, God.NONE);
    }

    public WarlockData withPact(final Optional<SpellSchool> value) {
        return new WarlockData(value, this.gods);
    }

    public WarlockData withGod(final SpellSchool school, final God god) {
        Map<SpellSchool, God> copy = new HashMap<>(this.gods);
        copy.put(school, god);
        return new WarlockData(this.pact, Map.copyOf(copy));
    }
}
