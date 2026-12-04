package com.aura.lamplight.arcanum.enchantment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

public final class ResonanceModel {
    private ResonanceModel() {}

    public interface Catalog {
        boolean eligible(String id);
        int maxLevel(String id);
        Set<String> roles(String id);
        boolean capstone(String id);
    }

    public interface Dice {
        double nextDouble();
    }

    public enum Kind { EMPTY, PLAIN_BOOK, OTHER, ENCHANTED }

    public record Entry(String id, int level) {}

    public record Slot(Kind kind, List<Entry> entries) {
        public static final Slot EMPTY = new Slot(Kind.EMPTY, List.of());
        public static final Slot PLAIN_BOOK = new Slot(Kind.PLAIN_BOOK, List.of());
        public static final Slot OTHER = new Slot(Kind.OTHER, List.of());

        public static Slot enchanted(Entry... entries) {
            return new Slot(Kind.ENCHANTED, List.of(entries));
        }

        public static Slot enchanted(List<Entry> entries) {
            return new Slot(Kind.ENCHANTED, List.copyOf(entries));
        }
    }

    public record Shelf(boolean chiseled, List<Slot> slots) {
        public static Shelf regular() {
            return new Shelf(false, List.of());
        }

        public static Shelf chiseled(Slot... slots) {
            return new Shelf(true, List.of(slots));
        }
    }

    public static int shelfPotency(Shelf shelf) {
        if (!shelf.chiseled()) return ResonanceTuning.REGULAR_SHELF_POTENCY;

        boolean anyEnchanted = false;
        boolean anyOccupied = false;
        boolean allPlain = true;
        for (Slot slot : shelf.slots()) {
            if (slot.kind() == Kind.EMPTY) continue;
            anyOccupied = true;
            if (slot.kind() == Kind.ENCHANTED) anyEnchanted = true;
            if (slot.kind() != Kind.PLAIN_BOOK) allPlain = false;
        }
        if (anyEnchanted) return ResonanceTuning.ENCHANTED_SHELF_POTENCY;
        if (anyOccupied && allPlain) return ResonanceTuning.DENSE_SHELF_POTENCY;
        return ResonanceTuning.REGULAR_SHELF_POTENCY;
    }

    public record EnchantStat(String id, int copies, int maxStuffedLevel, int dedicatedShelves, int maxLevel) {
        public int ceiling() {
            return Math.min(maxLevel, maxStuffedLevel);
        }

        public boolean ceilingAtMax() {
            return ceiling() >= maxLevel;
        }

        public boolean overlevelEligible() {
            return maxLevel >= 2 && ceilingAtMax();
        }
    }

    public record Analysis(int rawPotency, Map<String, EnchantStat> locked, int disciplineShelves,
                           int capstoneShelves) {
         public int potency() {
            return Math.min(ResonanceTuning.POTENCY_CAP, rawPotency);
        }

        public boolean anyResonance() {
            return !locked.isEmpty() || disciplineShelves > 0 || capstoneShelves > 0;
        }
    }

    public record ShelfReport(int potency, boolean discipline, boolean capstone,
                              Set<String> disciplineRoles, Map<String, EnchantStat> attuned,
                              int enchantedSlots, int plainSlots, int otherSlots) {}

    public static ShelfReport inspectShelf(Shelf shelf, Catalog catalog) {
        int potency = shelfPotency(shelf);
        if (!shelf.chiseled()) {
            return new ShelfReport(potency, false, false, Set.of(), Map.of(), 0, 0, 0);
        }

        int enchantedSlots = 0;
        int plainSlots = 0;
        int otherSlots = 0;
        boolean capstoneBearing = false;
        Map<String, int[]> onShelf = new HashMap<>();

        for (Slot slot : shelf.slots()) {
            switch (slot.kind()) {
                case ENCHANTED -> enchantedSlots++;
                case PLAIN_BOOK -> plainSlots++;
                case OTHER -> otherSlots++;
                default -> { }
            }
            if (slot.kind() != Kind.ENCHANTED) continue;
            for (Entry entry : slot.entries()) {
                if (!catalog.eligible(entry.id())) continue;
                if (catalog.capstone(entry.id())) capstoneBearing = true;

                int max = catalog.maxLevel(entry.id());
                if (entry.level() < 1 || entry.level() > max) continue;
                int[] c = onShelf.computeIfAbsent(entry.id(), k -> new int[2]);
                c[0]++;
                c[1] = Math.max(c[1], entry.level());
            }
        }

        Map<String, EnchantStat> attuned = new TreeMap<>();
        for (Map.Entry<String, int[]> e : onShelf.entrySet()) {
            int[] c = e.getValue();
            if (c[0] < ResonanceTuning.DEDICATED_MIN_COPIES) continue;
            attuned.put(e.getKey(), new EnchantStat(e.getKey(), c[0], c[1], 1, catalog.maxLevel(e.getKey())));
        }

        Set<String> disciplineRoles = disciplineRoles(shelf, catalog);
        return new ShelfReport(potency, !disciplineRoles.isEmpty(), capstoneBearing,
                disciplineRoles, Collections.unmodifiableMap(attuned),
                enchantedSlots, plainSlots, otherSlots);
    }

    public static Analysis analyze(List<Shelf> ring, Catalog catalog) {
        int rawPotency = 0;
        int disciplineShelves = 0;
        int capstoneShelves = 0;

        Map<String, int[]> totals = new TreeMap<>();

        for (Shelf shelf : ring) {
            ShelfReport report = inspectShelf(shelf, catalog);
            rawPotency += report.potency();
            if (!shelf.chiseled()) continue;

            if (report.capstone()) capstoneShelves++;
            if (report.discipline()) disciplineShelves++;

            for (EnchantStat stat : report.attuned().values()) {
                int[] t = totals.computeIfAbsent(stat.id(), k -> new int[3]);
                t[0] += stat.copies();
                t[1] = Math.max(t[1], stat.maxStuffedLevel());
                t[2]++;
            }
        }

        Map<String, EnchantStat> locked = new TreeMap<>();
        for (Map.Entry<String, int[]> e : totals.entrySet()) {
            int[] t = e.getValue();
            if (t[0] < ResonanceTuning.DEDICATED_MIN_COPIES) continue;
            locked.put(e.getKey(), new EnchantStat(e.getKey(), t[0], t[1], t[2], catalog.maxLevel(e.getKey())));
        }
        return new Analysis(rawPotency, Collections.unmodifiableMap(locked), disciplineShelves, capstoneShelves);
    }

    public static boolean isDisciplineShelf(Shelf shelf, Catalog catalog) {
        return !disciplineRoles(shelf, catalog).isEmpty();
    }

    public static Set<String> disciplineRoles(Shelf shelf, Catalog catalog) {
        if (!shelf.chiseled()) return Set.of();
        if (shelf.slots().size() != ResonanceTuning.DISCIPLINE_SLOT_COUNT) return Set.of();

        Set<String> shared = null;
        for (Slot slot : shelf.slots()) {
            if (slot.kind() != Kind.ENCHANTED || slot.entries().isEmpty()) return Set.of();
            for (Entry entry : slot.entries()) {
                if (!catalog.eligible(entry.id())) return Set.of();
                Set<String> roles = catalog.roles(entry.id());
                if (roles.isEmpty()) return Set.of();
                if (shared == null) {
                    shared = new HashSet<>(roles);
                } else {
                    shared.retainAll(roles);
                }
                if (shared.isEmpty()) return Set.of();
            }
        }
        return shared == null ? Set.of() : Collections.unmodifiableSet(shared);
    }

    public static double lockedInclusion(int copies) {
        return Math.min(ResonanceTuning.LOCKED_INCLUSION_CAP, ResonanceTuning.LOCKED_INCLUSION_PER_COPY * copies);
    }

    public static double disciplinePrune(int shelves) {
        return Math.min(ResonanceTuning.DISCIPLINE_PRUNE_CAP, ResonanceTuning.DISCIPLINE_PRUNE_PER_SHELF * shelves);
    }

    public static double capstoneInject(int shelves) {
        return Math.min(ResonanceTuning.CAPSTONE_INJECT_CAP, ResonanceTuning.CAPSTONE_INJECT_PER_SHELF * shelves);
    }

    public static double[] overlevelChances(int dedicatedShelves) {
        int idx = Math.max(0, Math.min(dedicatedShelves, ResonanceTuning.OVERLEVEL_PLUS1_BY_SHELVES.length - 1));
        return new double[]{ResonanceTuning.OVERLEVEL_PLUS1_BY_SHELVES[idx], ResonanceTuning.OVERLEVEL_PLUS2_BY_SHELVES[idx]};
    }

    public record Seed(String id, int slot, int ceiling, int rung, int copies) {}

    public record Plan(boolean prune, Seed seed, boolean injectCapstone) {
        public static final Plan NONE = new Plan(false, null, false);
    }

    public static Plan plan(Analysis analysis, Dice dice, List<Integer> activeSlots, Predicate<String> applicable) {
        boolean prune = analysis.disciplineShelves() > 0
                && dice.nextDouble() < disciplinePrune(analysis.disciplineShelves());

        Seed seed = rollSeed(analysis, dice, activeSlots, applicable);

        boolean inject = false;
        boolean thirdSlotOffered = activeSlots.contains(ResonanceTuning.CAPSTONE_SLOT);
        boolean seedClaimedThird = seed != null && seed.slot() == ResonanceTuning.CAPSTONE_SLOT;
        if (analysis.capstoneShelves() > 0 && thirdSlotOffered && !seedClaimedThird) {
            inject = dice.nextDouble() < capstoneInject(analysis.capstoneShelves());
        }
        return new Plan(prune, seed, inject);
    }

    private static Seed rollSeed(Analysis analysis, Dice dice, List<Integer> activeSlots, Predicate<String> applicable) {
        if (activeSlots.isEmpty()) return null;

        List<EnchantStat> triggered = new ArrayList<>();
        for (EnchantStat stat : analysis.locked().values()) {
            if (!applicable.test(stat.id())) continue;
            if (dice.nextDouble() < lockedInclusion(stat.copies())) triggered.add(stat);
        }
        if (triggered.isEmpty()) return null;

        EnchantStat winner = triggered.get(0);
        if (triggered.size() > 1) {
            int total = 0;
            for (EnchantStat s : triggered) total += s.copies();
            double r = dice.nextDouble() * total;
            for (EnchantStat s : triggered) {
                r -= s.copies();
                if (r < 0) {
                    winner = s;
                    break;
                }
            }
        }

        int slot = activeSlots.get(Math.min(activeSlots.size() - 1, (int) (dice.nextDouble() * activeSlots.size())));

        int rung = 0;
        if (winner.overlevelEligible()) {
            double[] chances = overlevelChances(winner.dedicatedShelves());
            if (chances[0] + chances[1] > 0) {
                double u = dice.nextDouble();
                if (u < chances[1]) {
                    rung = 2;
                } else if (u < chances[0] + chances[1]) {
                    rung = 1;
                }
            }
        }
        return new Seed(winner.id(), slot, winner.ceiling(), rung, winner.copies());
    }

    public static int offeredLevel(Seed seed, int maxLevel, int vanillaLevel) {
        if (seed.rung() > 0) return maxLevel + Math.min(seed.rung(), ResonanceTuning.OVERLEVEL_HARD_CAP);
        return Math.min(maxLevel, Math.max(Math.max(1, vanillaLevel), seed.ceiling()));
    }
}
