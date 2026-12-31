package com.aura.lamplight.folio.effect;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.spell.SpellSchool;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public final class FolioDamageTypes {
    private FolioDamageTypes() {}

    public static final ResourceKey<DamageType> BURN = key("folio_burn");
    public static final ResourceKey<DamageType> BURN_EXPLOSION = key("folio_burn_explosion");
    public static final ResourceKey<DamageType> BLEED = key("folio_bleed");
    public static final ResourceKey<DamageType> RUPTURE = key("folio_rupture");
    public static final ResourceKey<DamageType> RETRIBUTION = key("folio_retribution");
    public static final ResourceKey<DamageType> SHOCK_CHAIN = key("folio_shock_chain");

    public static final ResourceKey<DamageType> ICE = key("folio_ice");
    public static final ResourceKey<DamageType> LIGHTNING = key("folio_lightning");
    public static final ResourceKey<DamageType> NATURE = key("folio_nature");
    public static final ResourceKey<DamageType> ARCANE = key("folio_arcane");
    public static final ResourceKey<DamageType> FLAME = key("folio_flame");
    public static final ResourceKey<DamageType> BLOOD = key("folio_blood");
    public static final ResourceKey<DamageType> WIND = key("folio_wind");
    public static final ResourceKey<DamageType> HOLY = key("folio_holy");

    public static final ResourceKey<DamageType> TETHER = key("tether_bond");
    public static final ResourceKey<DamageType> VOODOO = key("voodoo_hex");

    public static final ResourceKey<DamageType> CORRUPTION_BACKLASH = key("corruption_backlash");
    public static final ResourceKey<DamageType> CORRUPTION_COLLAPSE = key("corruption_collapse");

    public static ResourceKey<DamageType> of(final SpellSchool school) {
        return switch (school) {
            case ICE -> ICE;
            case LIGHTNING -> LIGHTNING;
            case NATURE -> NATURE;
            case ARCANE -> ARCANE;
            case FLAME -> FLAME;
            case BLOOD -> BLOOD;
            case WIND -> WIND;
            case HOLY -> HOLY;
        };
    }

    private static ResourceKey<DamageType> key(final String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Folio.id(path));
    }
}
