package com.aura.lamplight.arcanum.enchantment;

import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Analysis;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Plan;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Seed;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.IdMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ResonanceRoller {
    private ResonanceRoller() {}

    public enum Kind { NONE, ATTUNED, CEILING, OVERLEVEL, GRAND }

    public record Meta(Kind kind, String enchantId, int copies) {
        public static final Meta NONE = new Meta(Kind.NONE, "", 0);
    }

    public record Option(List<EnchantmentInstance> instances, Meta meta) {
        public Optional<EnchantmentInstance> overlevel() {
            return instances.stream().filter(i -> i.level() > i.enchantment().value().getMaxLevel()).findFirst();
        }
    }

    public record Result(Option[] options, int enchantSeed, BlockPos pos, int disciplineShelves, int capstoneShelves) {}

     public static Result refresh(ServerLevel level, BlockPos pos, ItemStack item, RandomSource random, int seed,
                                 int[] costs, int[] enchantClue, int[] levelClue) {
        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        IdMap<Holder<Enchantment>> ids = registry.asHolderIdMap();
        ResonanceScanner.RegistryCatalog catalog = new ResonanceScanner.RegistryCatalog(registry);

        Analysis analysis = ResonanceScanner.scan(level, pos, catalog);

        random.setSeed(seed);
        List<Integer> active = new ArrayList<>(3);
        for (int i = 0; i < ResonanceTuning.OFFER_SLOTS; i++) {
            costs[i] = EnchantmentHelper.getEnchantmentCost(random, i, analysis.rawPotency(), item);
            enchantClue[i] = -1;
            levelClue[i] = -1;
            if (costs[i] < i + 1) costs[i] = 0;
            if (costs[i] > 0) active.add(i);
        }

        List<Holder<Enchantment>> basePool = registry.get(EnchantmentTags.IN_ENCHANTING_TABLE)
                .map(set -> set.stream().<Holder<Enchantment>>map(h -> h).toList())
                .orElse(List.of());

        RandomSource dice = RandomSource.create((long) seed * 0x9E3779B97F4A7C15L ^ 0x5EED5EEDL);
        Plan plan = analysis.anyResonance()
                ? ResonanceModel.plan(analysis, dice::nextDouble, active, id ->
                        catalog.holder(id).filter(h -> ArcanumEnchantmentHelper.canApplyForTable(item, h, h.value().getMinLevel(), 0)).isPresent())
                : Plan.NONE;

        List<Holder<Enchantment>> pool = basePool;
        if (plan.prune()) {
            pool = basePool.stream()
                    .filter(h -> ArcanumEnchantmentHelper.canApplyForTable(item, h, h.value().getMinLevel(), 0))
                    .toList();
        }

        Option[] options = new Option[ResonanceTuning.OFFER_SLOTS];
        for (int ix = 0; ix < options.length; ix++) {
            options[ix] = new Option(List.of(), Meta.NONE);
            if (costs[ix] <= 0) continue;

            random.setSeed(seed + ix);
            Option opt;
            int clue;
            Seed s = plan.seed();
            if (s != null && s.slot() == ix) {
                opt = seeded(item, random, costs[ix], pool, catalog, s);
                clue = 0;
            } else if (plan.injectCapstone() && ix == ResonanceTuning.CAPSTONE_SLOT) {
                opt = capstone(item, random, costs[ix], registry, analysis);
                clue = 0;
            } else {
                opt = new Option(vanillaRoll(random, item, costs[ix], pool), Meta.NONE);
                clue = opt.instances().isEmpty() ? 0 : random.nextInt(opt.instances().size());
            }

            if (!opt.instances().isEmpty() && !passesGate(item, opt)) {
                random.setSeed(seed + ix + ResonanceTuning.OFFER_SLOTS);
                opt = new Option(vanillaRoll(random, item, costs[ix], pool), Meta.NONE);
                clue = opt.instances().isEmpty() ? 0 : random.nextInt(opt.instances().size());
                if (!passesGate(item, opt)) opt = new Option(List.of(), Meta.NONE);
            }
            options[ix] = opt;

            if (opt.instances().isEmpty()) {
                costs[ix] = 0;
                continue;
            }
            EnchantmentInstance shown = opt.instances().get(Math.min(clue, opt.instances().size() - 1));
            enchantClue[ix] = ids.getId(shown.enchantment());
            levelClue[ix] = shown.level();
            if (opt.meta().kind() == Kind.OVERLEVEL) {
                int priced = shown.enchantment().value().getMinCost(shown.level() + ResonanceTuning.OVERLEVEL_PRICE_EXTRA_LEVELS);
                costs[ix] = Math.max(costs[ix], priced);
            }
        }
        return new Result(options, seed, pos, analysis.disciplineShelves(), analysis.capstoneShelves());
    }

    private static boolean passesGate(ItemStack item, Option opt) {
        for (EnchantmentInstance inst : opt.instances()) {
            int max = inst.enchantment().value().getMaxLevel();
            int ceiling = Math.max(max, inst.level());
            if (!ArcanumEnchantmentHelper.canApplyForTable(item, inst.enchantment(), inst.level(), ceiling)) return false;
            if (RemovedEnchantments.isRemoved(inst.enchantment())) return false;
        }
        return true;
    }

    private static List<EnchantmentInstance> vanillaRoll(RandomSource random, ItemStack item, int cost, List<Holder<Enchantment>> pool) {
        List<EnchantmentInstance> list = EnchantmentHelper.selectEnchantment(random, item, cost, pool.stream());
        if (item.is(Items.BOOK) && list.size() > 1) list.remove(random.nextInt(list.size()));
        return list;
    }

    private static int vanillaLevel(Enchantment e, int cost) {
        for (int lvl = e.getMaxLevel(); lvl >= e.getMinLevel(); lvl--) {
            if (cost >= e.getMinCost(lvl) && cost <= e.getMaxCost(lvl)) return lvl;
        }
        return 0;
    }

    private static Option seeded(ItemStack item, RandomSource random, int cost, List<Holder<Enchantment>> pool,
                                 ResonanceScanner.RegistryCatalog catalog, Seed seed) {
        Optional<Holder<Enchantment>> holder = catalog.holder(seed.id());
        if (holder.isEmpty()) return new Option(List.of(), Meta.NONE);
        Enchantment ench = holder.get().value();
        int vanilla = vanillaLevel(ench, cost);
        int level = ResonanceModel.offeredLevel(seed, ench.getMaxLevel(), vanilla);

        EnchantmentInstance first = new EnchantmentInstance(holder.get(), level);
        List<EnchantmentInstance> results = new ArrayList<>();
        results.add(first);

        Enchantable enchantable = item.get(DataComponents.ENCHANTABLE);
        if (enchantable != null && !item.is(Items.BOOK)) {
            int c = cost + 1 + random.nextInt(enchantable.value() / 4 + 1) + random.nextInt(enchantable.value() / 4 + 1);
            float span = (random.nextFloat() + random.nextFloat() - 1.0F) * 0.15F;
            c = Mth.clamp(Math.round(c + c * span), 1, Integer.MAX_VALUE);
            List<EnchantmentInstance> avail = EnchantmentHelper.getAvailableEnchantmentResults(c, item, pool.stream());
            EnchantmentHelper.filterCompatibleEnchantments(avail, first);
            while (random.nextInt(50) <= c) {
                EnchantmentHelper.filterCompatibleEnchantments(avail, results.getLast());
                if (avail.isEmpty()) break;
                WeightedRandom.getRandomItem(random, avail, EnchantmentInstance::weight).ifPresent(results::add);
                c /= 2;
            }
        }

        Kind kind = seed.rung() > 0 ? Kind.OVERLEVEL : (level > vanilla ? Kind.CEILING : Kind.ATTUNED);
        return new Option(results, new Meta(kind, seed.id(), seed.copies()));
    }

    private static Option capstone(ItemStack item, RandomSource random, int cost,
                                   net.minecraft.core.HolderLookup.RegistryLookup<Enchantment> registry, Analysis analysis) {
        Optional<HolderSet.Named<Enchantment>> tag = registry.get(ArcanumEnchantmentTags.CAPSTONE);
        if (tag.isEmpty()) return new Option(List.of(), Meta.NONE);
        List<EnchantmentInstance> candidates = new ArrayList<>();
        tag.get().stream().forEach(h -> {
            Enchantment e = h.value();
            if (!ArcanumEnchantmentHelper.canApplyForTable(item, h, e.getMinLevel(), 0)) return;
            int lvl = Math.max(e.getMinLevel(), vanillaLevel(e, cost));
            candidates.add(new EnchantmentInstance(h, lvl));
        });
        Optional<EnchantmentInstance> pick = WeightedRandom.getRandomItem(random, candidates, EnchantmentInstance::weight);
        if (pick.isEmpty()) return new Option(List.of(), Meta.NONE);
        String id = pick.get().enchantment().unwrapKey().map(k -> k.identifier().toString()).orElse("");
        return new Option(new ArrayList<>(List.of(pick.get())), new Meta(Kind.GRAND, id, analysis.capstoneShelves()));
    }
}
