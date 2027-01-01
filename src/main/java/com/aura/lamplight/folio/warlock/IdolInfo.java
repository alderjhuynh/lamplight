package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.spell.SpellSchool;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record IdolInfo(SpellSchool god, int devotion) {
    public static final Codec<IdolInfo> CODEC = RecordCodecBuilder.create(i -> i.group(
        SpellSchool.CODEC.fieldOf("god").forGetter(IdolInfo::god),
        Codec.INT.fieldOf("devotion").forGetter(IdolInfo::devotion)
    ).apply(i, IdolInfo::new));
}
