package com.aura.lamplight.folio.item;

import com.aura.lamplight.folio.spell.SpellSchool;
import org.jspecify.annotations.Nullable;

public record SpellbookTier(
    int slots,
    double maxMana,
    double manaRegen,
    double spellDamage,
    double cooldownReduction,
    @Nullable SpellSchool school,
    double schoolDamage,
    double schoolCooldown
) {
    public static final int MAX_SLOTS = 6;

    public static final SpellbookTier NOTEBOOK = general(1, 0.0D, 0.00D, 0.00D, 0.00D);
    public static final SpellbookTier APPRENTICE = general(3, 25.0D, 0.10D, 0.05D, 0.00D);
    public static final SpellbookTier ADEPT = general(4, 50.0D, 0.20D, 0.10D, 0.05D);
    public static final SpellbookTier ARCHMAGE = general(MAX_SLOTS, 100.0D, 0.35D, 0.20D, 0.10D);

    public static SpellbookTier tome(final SpellSchool school) {
        return new SpellbookTier(4, 40.0D, 0.15D, 0.05D, 0.0D, school, 0.15D, 0.10D);
    }

    public static SpellbookTier grimoire(final SpellSchool school) {
        return new SpellbookTier(MAX_SLOTS, 80.0D, 0.25D, 0.10D, 0.0D, school, 0.30D, 0.20D);
    }

    private static SpellbookTier general(final int slots, final double maxMana, final double manaRegen,
                                         final double spellDamage, final double cooldownReduction) {
        return new SpellbookTier(slots, maxMana, manaRegen, spellDamage, cooldownReduction, null, 0.0D, 0.0D);
    }
}
