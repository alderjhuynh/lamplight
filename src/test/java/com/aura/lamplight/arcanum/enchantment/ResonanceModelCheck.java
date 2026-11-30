package com.aura.lamplight.arcanum.enchantment;

import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Analysis;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Catalog;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Dice;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Entry;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Plan;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Seed;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Shelf;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Slot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class ResonanceModelCheck {
    private static int checks = 0;

    static final Map<String, Integer> MAX = new HashMap<>();
    static final Map<String, Set<String>> ROLES = new HashMap<>();
    static final Set<String> CAPSTONES = Set.of("cap1", "cap4");
    static final Set<String> REMOVED = Set.of("sharpness");

    static {
        for (String id : List.of("frost", "slow", "edge1", "edge2", "tempo1", "cap1", "single", "sharpness")) MAX.put(id, 1);
        for (String id : List.of("cold", "anchor", "edge3")) MAX.put(id, 2);
        MAX.put("cold", 3);
        MAX.put("cap4", 4);
        for (String id : List.of("edge1", "edge2", "edge3", "cold")) ROLES.put(id, Set.of("EDGE"));
        ROLES.put("tempo1", Set.of("TEMPO"));
        ROLES.put("frost", Set.of("MAIN_EFFECT"));
        ROLES.put("slow", Set.of("MAIN_EFFECT"));
        ROLES.put("anchor", Set.of("WARD"));
        ROLES.put("single", Set.of("RITE"));
        ROLES.put("cap1", Set.of("RITE"));
        ROLES.put("cap4", Set.of("RITE"));
        ROLES.put("dual", Set.of("EDGE", "TEMPO"));
        MAX.put("dual", 1);
        ROLES.put("sharpness", Set.of("EDGE"));
    }

    static final Catalog CATALOG = new Catalog() {
        public boolean eligible(String id) { return MAX.containsKey(id) && !REMOVED.contains(id); }
        public int maxLevel(String id) { return MAX.get(id); }
        public Set<String> roles(String id) { return ROLES.getOrDefault(id, Set.of()); }
        public boolean capstone(String id) { return CAPSTONES.contains(id); }
    };

    static Slot book(String id, int lvl) { return Slot.enchanted(new Entry(id, lvl)); }

    static Shelf shelf(Slot... s) { return Shelf.chiseled(s); }

    static Shelf full(String id, int lvl) {
        return shelf(book(id, lvl), book(id, lvl), book(id, lvl), book(id, lvl), book(id, lvl), book(id, lvl));
    }

    static Dice fixed(double... values) {
        int[] i = {0};
        return () -> values[Math.min(i[0]++, values.length - 1)];
    }

    static void ok(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    static void eq(Object expected, Object actual, String msg) {
        checks++;
        if (!expected.equals(actual)) throw new AssertionError("FAILED: " + msg + " expected=" + expected + " actual=" + actual);
    }

    static void near(double expected, double actual, double tol, String msg) {
        checks++;
        if (Math.abs(expected - actual) > tol) throw new AssertionError("FAILED: " + msg + " expected~" + expected + " actual=" + actual);
    }

    static void potency() {
        eq(1, ResonanceModel.shelfPotency(Shelf.regular()), "vanilla bookshelf is 1");
        eq(2, ResonanceModel.shelfPotency(shelf(Slot.PLAIN_BOOK)), "one plain book is dense");
        eq(2, ResonanceModel.shelfPotency(shelf(Slot.PLAIN_BOOK, Slot.PLAIN_BOOK, Slot.PLAIN_BOOK, Slot.PLAIN_BOOK, Slot.PLAIN_BOOK, Slot.PLAIN_BOOK)), "six plain books are dense");
        eq(1, ResonanceModel.shelfPotency(shelf(Slot.EMPTY, Slot.EMPTY)), "empty chiseled shelf is NOT dense");
        eq(1, ResonanceModel.shelfPotency(shelf(Slot.PLAIN_BOOK, Slot.OTHER)), "plain + written book is plain 1");
        eq(1, ResonanceModel.shelfPotency(shelf(Slot.PLAIN_BOOK, book("frost", 1))), "mixed with an enchanted book is 1");
        eq(1, ResonanceModel.shelfPotency(shelf(book("frost", 1))), "lone enchanted book is still a valid 1 shelf");

        List<Shelf> ring = new ArrayList<>();
        for (int i = 0; i < 10; i++) ring.add(shelf(Slot.PLAIN_BOOK));
        Analysis a = ResonanceModel.analyze(ring, CATALOG);
        eq(20, a.rawPotency(), "ten dense shelves sum to 20 raw");
        eq(15, a.potency(), "potency caps at 15");
    }

    static void dedicatedAndCanon() {
        Analysis stray = ResonanceModel.analyze(List.of(shelf(book("cold", 3)), shelf(book("cold", 3))), CATALOG);
        ok(stray.locked().isEmpty(), "lone stray copies on two shelves contribute nothing");

        Analysis two = ResonanceModel.analyze(List.of(shelf(book("cold", 1), book("cold", 3))), CATALOG);
        eq(2, two.locked().get("cold").copies(), "two copies lock, levels may differ");
        eq(3, two.locked().get("cold").maxStuffedLevel(), "ceiling input is the highest stuffed level");

        Analysis over = ResonanceModel.analyze(List.of(shelf(book("cold", 1), book("cold", 4), book("cold", 5))), CATALOG);
        ok(over.locked().isEmpty(), "overlevel copies do not count; one canon copy is a stray");
        Analysis over2 = ResonanceModel.analyze(List.of(shelf(book("cold", 2), book("cold", 2), book("cold", 5))), CATALOG);
        eq(2, over2.locked().get("cold").copies(), "overlevel copy is ignored, canon copies still count");
        eq(2, over2.locked().get("cold").maxStuffedLevel(), "overlevel copy never raises the ceiling");

        Analysis sum = ResonanceModel.analyze(List.of(full("cold", 2), shelf(book("cold", 3), book("cold", 1), book("cold", 1)), shelf(book("cold", 3))), CATALOG);
        eq(9, sum.locked().get("cold").copies(), "6 + 3 contributing; the lone stray on shelf 3 is excluded");
        eq(2, sum.locked().get("cold").dedicatedShelves(), "two dedicated shelves");
        eq(3, sum.locked().get("cold").ceiling(), "ceiling min(max=3, stuffed=3)");

        Analysis removed = ResonanceModel.analyze(List.of(full("sharpness", 1)), CATALOG);
        ok(removed.locked().isEmpty(), "removed enchantments never lock");
    }

    static void ceilingIsCappedAtMax() {
        Analysis a = ResonanceModel.analyze(List.of(shelf(book("anchor", 2), book("anchor", 2))), CATALOG);
        eq(1, a.locked().get("anchor").maxLevel() == 2 ? 1 : 0, "anchor max is 2 in the fake game");
        ok(a.locked().get("anchor").ceiling() <= 2, "ceiling never above normal max");
    }

    static void discipline() {
        Shelf good = shelf(book("edge1", 1), book("edge2", 1), book("edge3", 1), book("cold", 2), book("edge1", 1), book("edge2", 1));
        ok(ResonanceModel.isDisciplineShelf(good, CATALOG), "six Edge books qualify");
        Shelf five = shelf(book("edge1", 1), book("edge2", 1), book("edge3", 1), book("cold", 2), book("edge1", 1));
        ok(!ResonanceModel.isDisciplineShelf(five, CATALOG), "five books is not enough");
        Shelf mixed = shelf(book("edge1", 1), book("edge2", 1), book("edge3", 1), book("cold", 2), book("edge1", 1), book("tempo1", 1));
        ok(!ResonanceModel.isDisciplineShelf(mixed, CATALOG), "one Tempo book breaks it");
        Shelf withPlain = shelf(book("edge1", 1), book("edge2", 1), book("edge3", 1), book("cold", 2), book("edge1", 1), Slot.PLAIN_BOOK);
        ok(!ResonanceModel.isDisciplineShelf(withPlain, CATALOG), "plain book breaks it");
        Shelf dual = shelf(book("dual", 1), book("dual", 1), book("dual", 1), book("dual", 1), book("dual", 1), book("dual", 1));
        ok(ResonanceModel.isDisciplineShelf(dual, CATALOG), "multi-role enchantment counts toward each role");
        Shelf dualMix = shelf(book("dual", 1), book("dual", 1), book("dual", 1), book("dual", 1), book("dual", 1), book("anchor", 1));
        ok(!ResonanceModel.isDisciplineShelf(dualMix, CATALOG), "dual + Ward share no role");
        Shelf removed = shelf(book("sharpness", 1), book("edge1", 1), book("edge2", 1), book("edge3", 1), book("cold", 1), book("edge1", 1));
        ok(!ResonanceModel.isDisciplineShelf(removed, CATALOG), "a removed enchantment disqualifies");

        eq(2, ResonanceModel.analyze(List.of(good, good, Shelf.regular()), CATALOG).disciplineShelves(), "counts discipline shelves");
        near(0.18, ResonanceModel.disciplinePrune(1), 1e-9, "18% per shelf");
        near(0.54, ResonanceModel.disciplinePrune(3), 1e-9, "54% at three");
        near(0.75, ResonanceModel.disciplinePrune(5), 1e-9, "caps at 75%");
    }

    static void lockedProbabilities() {
        near(0.12, ResonanceModel.lockedInclusion(2), 1e-9, "2 copies -> 12%");
        near(0.36, ResonanceModel.lockedInclusion(6), 1e-9, "6 copies -> 36%");
        near(0.90, ResonanceModel.lockedInclusion(15), 1e-9, "15 copies -> 90% cap");
        near(0.90, ResonanceModel.lockedInclusion(40), 1e-9, "stays capped");
    }

    static void seedArbitrationIsCProportional() {
        Analysis a = ResonanceModel.analyze(List.of(full("frost", 1), shelf(book("slow", 1), book("slow", 1))), CATALOG);
        eq(6, a.locked().get("frost").copies(), "frost C");
        eq(2, a.locked().get("slow").copies(), "slow C");
        Random rnd = new Random(42);
        int frost = 0, slow = 0, none = 0, n = 200_000;
        Dice d = rnd::nextDouble;
        for (int i = 0; i < n; i++) {
            Plan p = ResonanceModel.plan(a, d, List.of(0, 1, 2), id -> true);
            if (p.seed() == null) none++; else if (p.seed().id().equals("frost")) frost++; else slow++;
        }
        double pFrost = 0.3168 + 0.0432 * 0.75;
        double pSlow = 0.0768 + 0.0432 * 0.25;
        near(pFrost, frost / (double) n, 0.006, "frost win rate");
        near(pSlow, slow / (double) n, 0.006, "slow win rate");
        near(1 - pFrost - pSlow, none / (double) n, 0.006, "no seed rate");
    }

    static void seedRespectsApplicability() {
        Analysis a = ResonanceModel.analyze(List.of(full("frost", 1)), CATALOG);
        Plan p = ResonanceModel.plan(a, fixed(0.0, 0.0, 0.0, 0.0), List.of(0, 1, 2), id -> false);
        ok(p.seed() == null, "inapplicable locked enchantment never seeds");
        // a six-Frost shelf is also a discipline shelf, so draw 1 is the prune roll, draw 2 the inclusion roll
        Plan q = ResonanceModel.plan(a, fixed(0.99, 0.99, 0.0, 0.0), List.of(0, 1, 2), id -> true);
        ok(q.seed() == null, "failed inclusion roll -> no seed");
        Plan r = ResonanceModel.plan(a, fixed(0.0, 0.0, 0.0), List.of(), id -> true);
        ok(r.seed() == null, "no active slots -> no seed");
    }

    // --- Rule 3: capstone ----------------------------------------------------------------------
    static void capstone() {
        Analysis none = ResonanceModel.analyze(List.of(full("frost", 1)), CATALOG);
        eq(0, none.capstoneShelves(), "no capstone");
        Analysis single = ResonanceModel.analyze(List.of(shelf(book("cap1", 1))), CATALOG);
        eq(1, single.capstoneShelves(), "a SINGLE capstone copy is enough");
        ok(single.locked().isEmpty(), "...but it is not locked (dedicated-shelf rule does not apply to Rule 3 only)");
        Analysis overCap = ResonanceModel.analyze(List.of(shelf(book("cap4", 9))), CATALOG);
        eq(1, overCap.capstoneShelves(), "capstone-bearing even when the book is above canon level");
        Analysis three = ResonanceModel.analyze(List.of(shelf(book("cap1", 1)), shelf(book("cap4", 2)), shelf(book("cap1", 1), Slot.PLAIN_BOOK), Shelf.regular()), CATALOG);
        eq(3, three.capstoneShelves(), "counts shelves, not books");
        near(0.10, ResonanceModel.capstoneInject(1), 1e-9, "10%");
        near(0.45, ResonanceModel.capstoneInject(9), 1e-9, "45% cap");

        // injection only on slot index 2, and not if the seed claimed it
        Analysis a = ResonanceModel.analyze(List.of(shelf(book("cap1", 1)), shelf(book("cap1", 1))), CATALOG);
        Plan p = ResonanceModel.plan(a, fixed(0.0), List.of(0, 1, 2), id -> true);
        ok(p.injectCapstone(), "20% chance hit -> inject");
        Plan q = ResonanceModel.plan(a, fixed(0.0), List.of(0, 1), id -> true);
        ok(!q.injectCapstone(), "third slot not on offer -> no injection");

        Analysis both = ResonanceModel.analyze(List.of(full("frost", 1), shelf(book("cap1", 1)), shelf(book("cap1", 1))), CATALOG);
        // draws: prune (frost shelf is a discipline shelf), inclusion(frost)=0.0 -> trigger,
        // slot draw 0.99 -> index 2 (the third slot), frost is single-level so no rung draw, capstone draw 0.0
        Plan claimed = ResonanceModel.plan(both, fixed(0.0, 0.0, 0.99, 0.0), List.of(0, 1, 2), id -> true);
        eq(2, claimed.seed().slot(), "seed took the third slot");
        ok(!claimed.injectCapstone(), "a locked seed claims slot 3 first; no capstone injection");
    }

    // --- Rule 4: overlevel ---------------------------------------------------------------------
    static void overlevelTable() {
        double[][] expected = {{0, 0}, {0, 0}, {0.12, 0}, {0.24, 0.04}, {0.36, 0.09}, {0.36, 0.09}, {0.36, 0.09}};
        for (int n = 0; n < expected.length; n++) {
            double[] c = ResonanceModel.overlevelChances(n);
            near(expected[n][0], c[0], 1e-9, "max+1 chance at " + n + " shelves");
            near(expected[n][1], c[1], 1e-9, "max+2 chance at " + n + " shelves");
        }
    }

    static void overlevelEligibility() {
        // single dedicated shelf at ceiling: never overlevel
        Analysis one = ResonanceModel.analyze(List.of(full("cold", 3)), CATALOG);
        ok(one.locked().get("cold").overlevelEligible(), "cold: max 3, ceiling 3 -> eligible");
        Random rnd = new Random(7);
        int over = 0;
        for (int i = 0; i < 50_000; i++) {
            Plan p = ResonanceModel.plan(one, rnd::nextDouble, List.of(0, 1, 2), id -> true);
            if (p.seed() != null && p.seed().rung() > 0) over++;
        }
        eq(0, over, "one dedicated shelf: 0% overlevel");

        // ceiling below max -> not eligible
        Analysis low = ResonanceModel.analyze(List.of(full("cold", 2), full("cold", 1)), CATALOG);
        ok(!low.locked().get("cold").overlevelEligible(), "ceiling II < max III -> no overlevel");

        // single-level and level-1 capstones are excluded entirely
        Analysis singles = ResonanceModel.analyze(List.of(full("frost", 1), full("frost", 1), full("frost", 1), full("frost", 1), full("cap1", 1), full("cap1", 1)), CATALOG);
        ok(!singles.locked().get("frost").overlevelEligible(), "single-level enchantment excluded");
        ok(!singles.locked().get("cap1").overlevelEligible(), "level-1 capstone excluded");
        // a multi-level capstone is NOT excluded
        Analysis cap4 = ResonanceModel.analyze(List.of(full("cap4", 4), full("cap4", 4)), CATALOG);
        ok(cap4.locked().get("cap4").overlevelEligible(), "multi-level capstone is eligible");
    }

    static void overlevelRates() {
        Analysis three = ResonanceModel.analyze(List.of(full("cold", 3), full("cold", 3), full("cold", 3)), CATALOG);
        Random rnd = new Random(99);
        int seeded = 0, r1 = 0, r2 = 0, n = 400_000;
        for (int i = 0; i < n; i++) {
            Plan p = ResonanceModel.plan(three, rnd::nextDouble, List.of(0, 1, 2), id -> true);
            if (p.seed() == null) continue;
            seeded++;
            if (p.seed().rung() == 1) r1++;
            if (p.seed().rung() == 2) r2++;
            ok(p.seed().rung() <= 2, "hard cap max+2");
        }
        near(0.24, r1 / (double) seeded, 0.01, "3 dedicated shelves -> 24% of seeded offers are max+1");
        near(0.04, r2 / (double) seeded, 0.005, "3 dedicated shelves -> 4% are max+2");
    }

    static void offeredLevel() {
        Seed canon = new Seed("cold", 0, 3, 0, 6);
        eq(3, ResonanceModel.offeredLevel(canon, 3, 0), "ceiling lifts an ineligible-by-cost offer to III");
        eq(3, ResonanceModel.offeredLevel(canon, 3, 1), "ceiling lifts a level I cost result");
        Seed low = new Seed("cold", 0, 2, 0, 6);
        eq(3, ResonanceModel.offeredLevel(low, 3, 3), "never lowers what the cost curve already gives");
        eq(2, ResonanceModel.offeredLevel(low, 3, 0), "ceiling II -> offered II");
        eq(4, ResonanceModel.offeredLevel(new Seed("cold", 0, 3, 1, 6), 3, 3), "rung 1 -> max+1");
        eq(5, ResonanceModel.offeredLevel(new Seed("cold", 0, 3, 2, 6), 3, 3), "rung 2 -> max+2");
        eq(3, ResonanceModel.offeredLevel(new Seed("cold", 0, 9, 0, 6), 3, 0), "never above normal max without a rung");
    }

    static void scaling() {
        near(3.0, OverlevelScaling.effectiveLevel(3, 3), 1e-6, "canon level untouched");
        near(2.0, OverlevelScaling.effectiveLevel(2, 3), 1e-6, "below max untouched");
        near(3.5, OverlevelScaling.effectiveLevel(4, 3), 1e-6, "max+1 -> +0.5");
        near(3.75, OverlevelScaling.effectiveLevel(5, 3), 1e-6, "max+2 -> +0.75 cumulative");
        near(3.75, OverlevelScaling.effectiveLevel(9, 3), 1e-6, "clamped at the hard cap");
        eq(3, OverlevelScaling.effectiveLevelFloor(5, 3), "int view never exceeds max");
        eq(2, OverlevelScaling.effectiveLevelFloor(2, 3), "int view of canon level");
    }

    static void unrelatedRingsAreInert() {
        Analysis a = ResonanceModel.analyze(List.of(Shelf.regular(), Shelf.regular(), shelf(Slot.PLAIN_BOOK)), CATALOG);
        ok(!a.anyResonance(), "plain/regular shelves give no resonance");
        Plan p = ResonanceModel.plan(a, fixed(0.0), List.of(0, 1, 2), id -> true);
        eq(Plan.NONE, p, "no resonance -> empty plan, vanilla roll untouched");
    }

    static void discipliveAndLockedStack() {
        Shelf both = shelf(book("edge1", 1), book("edge1", 1), book("edge2", 1), book("edge2", 1), book("edge3", 1), book("edge3", 1));
        Analysis a = ResonanceModel.analyze(List.of(both), CATALOG);
        eq(1, a.disciplineShelves(), "contributes to discipline");
        eq(3, a.locked().size(), "and to locked");
    }

    public static void main(String[] args) {
        potency();
        dedicatedAndCanon();
        ceilingIsCappedAtMax();
        discipline();
        lockedProbabilities();
        seedArbitrationIsCProportional();
        seedRespectsApplicability();
        capstone();
        overlevelTable();
        overlevelEligibility();
        overlevelRates();
        offeredLevel();
        scaling();
        unrelatedRingsAreInert();
        discipliveAndLockedStack();
        System.out.println("ALL OK (" + checks + " checks)");
    }
}
