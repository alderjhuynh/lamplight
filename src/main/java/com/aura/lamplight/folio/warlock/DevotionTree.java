package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.spell.SpellSchool;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class DevotionTree {
    private DevotionTree() {}

    public record Node(String id, Optional<SpellSchool> god, int cost, int maxRanks, String icon) {
        public boolean keystone() {
            return this.god.isPresent();
        }

        public String nameKey() {
            return "devotion.lamplight." + this.id;
        }

        public String descKey() {
            return this.nameKey() + ".desc";
        }
    }

    public static final String MAX_MANA = "max_mana";
    public static final String MANA_REGEN = "mana_regen";
    public static final String CAST_SPEED = "cast_speed";
    public static final String STATUS_DURATION = "status_duration";
    public static final String PASSIVE = "passive";

    public static final double MAX_MANA_PER_RANK = 10.0D;
    public static final double MANA_REGEN_PER_RANK = 0.08D;
    public static final double CAST_SPEED_PER_RANK = 0.10D;
    public static final double STATUS_DURATION_PER_RANK = 0.10D;
    public static final double PASSIVE_PER_RANK = 0.25D;

    public static final String ICE_LASTING = "ice_lasting";
    public static final String ICE_SHATTER = "ice_shatter";
    public static final String LIGHTNING_REACH = "lightning_reach";
    public static final String LIGHTNING_POWER = "lightning_power";
    public static final String NATURE_BULWARK = "nature_bulwark";
    public static final String NATURE_BLIGHT = "nature_blight";
    public static final String ARCANE_EDGE = "arcane_edge";
    public static final String ARCANE_FOCUS = "arcane_focus";
    public static final String FLAME_BLAST = "flame_blast";
    public static final String FLAME_CINDER = "flame_cinder";
    public static final String BLOOD_EDGE = "blood_edge";
    public static final String BLOOD_FRENZY = "blood_frenzy";
    public static final String WIND_FLOW = "wind_flow";
    public static final String WIND_GALE = "wind_gale";
    public static final String HOLY_CLEANSE = "holy_cleanse";
    public static final String HOLY_VERDICT = "holy_verdict";

    private static final List<Node> SHARED = List.of(
        shared(MAX_MANA, "minecraft:experience_bottle"),
        shared(MANA_REGEN, "minecraft:heart_of_the_sea"),
        shared(CAST_SPEED, "minecraft:clock"),
        shared(STATUS_DURATION, "minecraft:glowstone_dust"),
        shared(PASSIVE, "minecraft:nether_star"));

    private static final List<Node> KEYSTONES = List.of(
        keystone(ICE_LASTING, SpellSchool.ICE, "minecraft:packed_ice"),
        keystone(ICE_SHATTER, SpellSchool.ICE, "minecraft:blue_ice"),
        keystone(LIGHTNING_REACH, SpellSchool.LIGHTNING, "minecraft:lightning_rod"),
        keystone(LIGHTNING_POWER, SpellSchool.LIGHTNING, "minecraft:copper_ingot"),
        keystone(NATURE_BULWARK, SpellSchool.NATURE, "minecraft:mossy_cobblestone"),
        keystone(NATURE_BLIGHT, SpellSchool.NATURE, "minecraft:spider_eye"),
        keystone(ARCANE_EDGE, SpellSchool.ARCANE, "minecraft:iron_sword"),
        keystone(ARCANE_FOCUS, SpellSchool.ARCANE, "minecraft:ender_eye"),
        keystone(FLAME_BLAST, SpellSchool.FLAME, "minecraft:fire_charge"),
        keystone(FLAME_CINDER, SpellSchool.FLAME, "minecraft:blaze_powder"),
        keystone(BLOOD_EDGE, SpellSchool.BLOOD, "minecraft:iron_sword"),
        keystone(BLOOD_FRENZY, SpellSchool.BLOOD, "minecraft:redstone"),
        keystone(WIND_FLOW, SpellSchool.WIND, "minecraft:feather"),
        keystone(WIND_GALE, SpellSchool.WIND, "minecraft:wind_charge"),
        keystone(HOLY_CLEANSE, SpellSchool.HOLY, "minecraft:milk_bucket"),
        keystone(HOLY_VERDICT, SpellSchool.HOLY, "minecraft:gold_ingot"));

    private static Node shared(final String id, final String icon) {
        return new Node(id, Optional.empty(), 1, 2, icon);
    }

    private static Node keystone(final String id, final SpellSchool god, final String icon) {
        return new Node(id, Optional.of(god), 5, 1, icon);
    }

    public static List<Node> nodesFor(final SpellSchool god) {
        List<Node> nodes = new ArrayList<>(SHARED);
        for (Node node : KEYSTONES) {
            if (node.god().orElseThrow() == god) {
                nodes.add(node);
            }
        }
        return nodes;
    }

    public static Optional<Node> node(final SpellSchool god, final String id) {
        return nodesFor(god).stream().filter(node -> node.id().equals(id)).findFirst();
    }

    public static int ranks(final List<String> taken, final String id) {
        int count = 0;
        for (String entry : taken) {
            if (entry.equals(id)) {
                count++;
            }
        }
        return count;
    }

    public static int spent(final SpellSchool god, final List<String> taken) {
        int total = 0;
        for (String id : taken) {
            total += node(god, id).map(Node::cost).orElse(0);
        }
        return total;
    }

    public enum Check {
        OK,
        UNKNOWN,
        ALREADY,
        NO_POINTS
    }

    public static Check check(final SpellSchool god, final List<String> taken, final String id, final int points) {
        Optional<Node> node = node(god, id);
        if (node.isEmpty()) {
            return Check.UNKNOWN;
        }
        if (ranks(taken, id) >= node.get().maxRanks()) {
            return Check.ALREADY;
        }
        return spent(god, taken) + node.get().cost() > points ? Check.NO_POINTS : Check.OK;
    }

    public static List<String> trim(final SpellSchool god, final List<String> taken, final int points) {
        List<String> kept = new ArrayList<>(taken);
        kept.removeIf(id -> node(god, id).isEmpty());
        while (!kept.isEmpty() && spent(god, kept) > points) {
            kept.removeLast();
        }
        return List.copyOf(kept);
    }
}
