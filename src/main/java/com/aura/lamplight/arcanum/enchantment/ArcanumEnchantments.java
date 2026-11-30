package com.aura.lamplight.arcanum.enchantment;

import com.aura.lamplight.arcanum.Arcanum;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

public final class ArcanumEnchantments {
    private ArcanumEnchantments() {}

    public static final ResourceKey<Enchantment> PROPULSION = key("propulsion");
    public static final ResourceKey<Enchantment> AERODYNAMICS = key("aerodynamics");
    public static final ResourceKey<Enchantment> DASH = key("dash");
    public static final ResourceKey<Enchantment> DOUBLE_JUMP = key("double_jump");
    public static final ResourceKey<Enchantment> FROST = key("frost");
    public static final ResourceKey<Enchantment> ICE_ASPECT = key("ice_aspect");
    public static final ResourceKey<Enchantment> COLD_STEEL = key("cold_steel");
    public static final ResourceKey<Enchantment> DARKNESS_CLOAK = key("darkness_cloak");
    public static final ResourceKey<Enchantment> DRAGONHEART = key("dragonheart");
    public static final ResourceKey<Enchantment> FIRE_SHIELD = key("fire_shield");
    public static final ResourceKey<Enchantment> FLAME_WALKER = key("flame_walker");
    public static final ResourceKey<Enchantment> ICE_SHIELD = key("ice_shield");
    public static final ResourceKey<Enchantment> LEAPING = key("leaping");
    public static final ResourceKey<Enchantment> NIGHT_VISION = key("night_vision");
    public static final ResourceKey<Enchantment> REGROWTH = key("regrowth");
    public static final ResourceKey<Enchantment> SATURATION = key("saturation");
    public static final ResourceKey<Enchantment> ANCHOR = key("anchor");
    public static final ResourceKey<Enchantment> WATER_BREATHING = key("water_breathing");
    public static final ResourceKey<Enchantment> REELING = key("reeling");
    public static final ResourceKey<Enchantment> LEECH = key("leech");
    public static final ResourceKey<Enchantment> INFERNO = key("inferno");

    // capstones
    public static final ResourceKey<Enchantment> CINDERHEART = key("cinderheart");
    public static final ResourceKey<Enchantment> WINTERS_EDGE = key("winters_edge");
    public static final ResourceKey<Enchantment> THUNDERSTEP = key("thunderstep");
    public static final ResourceKey<Enchantment> SUNDER = key("sunder");
    public static final ResourceKey<Enchantment> HEARTWOOD = key("heartwood");
    public static final ResourceKey<Enchantment> WINDRUNNER = key("windrunner");
    public static final ResourceKey<Enchantment> GRAVECALLER = key("gravecaller");
    public static final ResourceKey<Enchantment> MAGNUM_OPUS = key("magnum_opus");
    public static final ResourceKey<Enchantment> EMBERFORGE = key("emberforge");
    public static final ResourceKey<Enchantment> ICEBOUND = key("icebound");
    public static final ResourceKey<Enchantment> STORMWARD = key("stormward");
    public static final ResourceKey<Enchantment> UNBROKEN = key("unbroken");
    public static final ResourceKey<Enchantment> GROVEKEEPER = key("grovekeeper");
    public static final ResourceKey<Enchantment> ZEPHYR = key("zephyr");
    public static final ResourceKey<Enchantment> SHROUD = key("shroud");
    public static final ResourceKey<Enchantment> PROVISIONER = key("provisioner");

    // chakram
    public static final ResourceKey<Enchantment> BUZZSAW = key("buzzsaw");
    public static final ResourceKey<Enchantment> ACCELERANDO = key("accelerando");
    public static final ResourceKey<Enchantment> SQUALL = key("squall");
    public static final ResourceKey<Enchantment> TETHER = key("tether");

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, Arcanum.id(path));
    }
    // generic enchant overhaul slop mod
    public static final ResourceKey<Enchantment> ADRENALINE = key("adrenaline");
    public static final ResourceKey<Enchantment> BANE_OF_ILLAGERS = key("bane_of_illagers");
    public static final ResourceKey<Enchantment> BLOOM = key("bloom");
    public static final ResourceKey<Enchantment> BULWARK = key("bulwark");
    public static final ResourceKey<Enchantment> CHAIN_LOAD = key("chain_load");
    public static final ResourceKey<Enchantment> COMETFALL = key("cometfall");
    public static final ResourceKey<Enchantment> COYOTE = key("coyote");
    public static final ResourceKey<Enchantment> CURRENT = key("current");
    public static final ResourceKey<Enchantment> DEADEYE = key("deadeye");
    public static final ResourceKey<Enchantment> DEEP_GAZE = key("deep_gaze");
    public static final ResourceKey<Enchantment> ECHO = key("echo");
    public static final ResourceKey<Enchantment> EMBER_TREAD = key("ember_tread");
    public static final ResourceKey<Enchantment> FANFARE = key("fanfare");
    public static final ResourceKey<Enchantment> FEINT = key("feint");
    public static final ResourceKey<Enchantment> FELLER = key("feller");
    public static final ResourceKey<Enchantment> FINALE = key("finale");
    public static final ResourceKey<Enchantment> FIRST_BLOOD = key("first_blood");
    public static final ResourceKey<Enchantment> FLURRY = key("flurry");
    public static final ResourceKey<Enchantment> GLEANER = key("gleaner");
    public static final ResourceKey<Enchantment> GRAVEDIGGER = key("gravedigger");
    public static final ResourceKey<Enchantment> GRIP_SPIKES = key("grip_spikes");
    public static final ResourceKey<Enchantment> HEAVY = key("heavy");
    public static final ResourceKey<Enchantment> HEAVY_DRAW = key("heavy_draw");
    public static final ResourceKey<Enchantment> HOLLOW_STEPS = key("hollow_steps");
    public static final ResourceKey<Enchantment> JOCKEY = key("jockey");
    public static final ResourceKey<Enchantment> KILN = key("kiln");
    public static final ResourceKey<Enchantment> KILN_HANDS = key("kiln_hands");
    public static final ResourceKey<Enchantment> KITING = key("kiting");
    public static final ResourceKey<Enchantment> KNOCKSHOT = key("knockshot");
    public static final ResourceKey<Enchantment> LAMPLIGHT = key("lamplight");
    public static final ResourceKey<Enchantment> LAST_STAND = key("last_stand");
    public static final ResourceKey<Enchantment> MAGNETISM = key("magnetism");
    public static final ResourceKey<Enchantment> MARKED_QUARRY = key("marked_quarry");
    public static final ResourceKey<Enchantment> MISER = key("miser");
    public static final ResourceKey<Enchantment> MOMENTUM = key("momentum");
    public static final ResourceKey<Enchantment> PHALANX = key("phalanx");
    public static final ResourceKey<Enchantment> PILGRIM = key("pilgrim");
    public static final ResourceKey<Enchantment> PLUNDER = key("plunder");
    public static final ResourceKey<Enchantment> PROSPECTOR = key("prospector");
    public static final ResourceKey<Enchantment> RAMPART = key("rampart");
    public static final ResourceKey<Enchantment> REAP = key("reap");
    public static final ResourceKey<Enchantment> REND = key("rend");
    public static final ResourceKey<Enchantment> REPLANTER = key("replanter");
    public static final ResourceKey<Enchantment> RHYTHM = key("rhythm");
    public static final ResourceKey<Enchantment> RICOCHET = key("ricochet");
    public static final ResourceKey<Enchantment> RIPOSTE = key("riposte");
    public static final ResourceKey<Enchantment> SCAVENGER = key("scavenger");
    public static final ResourceKey<Enchantment> SCENT_OF_BLOOD = key("scent_of_blood");
    public static final ResourceKey<Enchantment> SCHOLAR = key("scholar");
    public static final ResourceKey<Enchantment> SEVERING = key("severing");
    public static final ResourceKey<Enchantment> SINGE = key("singe");
    public static final ResourceKey<Enchantment> SIPHON = key("siphon");
    public static final ResourceKey<Enchantment> SMOKE_VEIL = key("smoke_veil");
    public static final ResourceKey<Enchantment> SOOTHING_PRESENCE = key("soothing_presence");
    public static final ResourceKey<Enchantment> SPINES = key("spines");
    public static final ResourceKey<Enchantment> SPITE = key("spite");
    public static final ResourceKey<Enchantment> SPLINTER = key("splinter");
    public static final ResourceKey<Enchantment> STATIC_CHARGE = key("static_charge");
    public static final ResourceKey<Enchantment> STEADY_AIM = key("steady_aim");
    public static final ResourceKey<Enchantment> STICKY_LANDING = key("sticky_landing");
    public static final ResourceKey<Enchantment> STORM_COIL = key("storm_coil");
    public static final ResourceKey<Enchantment> STORMBRAND = key("stormbrand");
    public static final ResourceKey<Enchantment> SURE_FOOTED = key("sure_footed");
    public static final ResourceKey<Enchantment> TAILWIND = key("tailwind");
    public static final ResourceKey<Enchantment> TILLER = key("tiller");
    public static final ResourceKey<Enchantment> TRENCHER = key("trencher");
    public static final ResourceKey<Enchantment> TUITION = key("tuition");
    public static final ResourceKey<Enchantment> UNDERTOW = key("undertow");
    public static final ResourceKey<Enchantment> UPDRAFT = key("updraft");
    public static final ResourceKey<Enchantment> VENOM = key("venom");
    public static final ResourceKey<Enchantment> VERDANT_PULSE = key("verdant_pulse");
    public static final ResourceKey<Enchantment> VIPER = key("viper");
    public static final ResourceKey<Enchantment> VULTURE = key("vulture");
    public static final ResourceKey<Enchantment> WALL_KICK = key("wall_kick");
    public static final ResourceKey<Enchantment> WARDING_SIGIL = key("warding_sigil");
    public static final ResourceKey<Enchantment> WEB_WALKER = key("web_walker");
    public static final ResourceKey<Enchantment> WHIRLWIND = key("whirlwind");
    public static final ResourceKey<Enchantment> WOUNDING = key("wounding");
}
