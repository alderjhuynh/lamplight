package com.aura.lamplight.arcanum.enchantment;

import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Analysis;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Entry;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Shelf;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Slot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class ResonanceScanner {
    private ResonanceScanner() {}

    public static Analysis scan(Level level, BlockPos tablePos, ResonanceModel.Catalog catalog) {
        List<Shelf> ring = new ArrayList<>();
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (!EnchantingTableBlock.isValidBookShelf(level, tablePos, offset)) continue;
            ring.add(readShelf(level, tablePos.offset(offset)));
        }
        return ResonanceModel.analyze(ring, catalog);
    }

    public static BlockPos findTableForShelf(Level level, BlockPos shelfPos, Vec3 reference) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            BlockPos tablePos = shelfPos.offset(-offset.getX(), -offset.getY(), -offset.getZ());
            if (!level.getBlockState(tablePos).is(Blocks.ENCHANTING_TABLE)) continue;
            if (!EnchantingTableBlock.isValidBookShelf(level, tablePos, offset)) continue;

            double distance = reference.distanceToSqr(Vec3.atCenterOf(tablePos));
            if (distance < bestDistance) {
                bestDistance = distance;
                best = tablePos;
            }
        }
        return best;
    }

    public static Shelf readShelf(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.CHISELED_BOOKSHELF)
                || !(level.getBlockEntity(pos) instanceof ChiseledBookShelfBlockEntity be)) {
            return Shelf.regular();
        }
        List<Slot> slots = new ArrayList<>(ChiseledBookShelfBlockEntity.MAX_BOOKS_IN_STORAGE);
        for (int i = 0; i < ChiseledBookShelfBlockEntity.MAX_BOOKS_IN_STORAGE; i++) {
            slots.add(classify(be.getItem(i)));
        }
        return new Shelf(true, slots);
    }

    private static Slot classify(ItemStack stack) {
        if (stack.isEmpty()) return Slot.EMPTY;
        if (stack.is(Items.BOOK)) return Slot.PLAIN_BOOK;
        if (!stack.is(Items.ENCHANTED_BOOK)) return Slot.OTHER;
        ItemEnchantments stored = ArcanumEnchantmentHelper.getStoredEnchantments(stack);
        List<Entry> entries = new ArrayList<>();
        for (Holder<Enchantment> holder : stored.keySet()) {
            holder.unwrapKey().ifPresent(k -> entries.add(new Entry(k.identifier().toString(), stored.getLevel(holder))));
        }
        return Slot.enchanted(entries);
    }

    public static final class RegistryCatalog implements ResonanceModel.Catalog {
        private final HolderLookup.RegistryLookup<Enchantment> lookup;
        private final Map<String, Optional<Holder<Enchantment>>> cache = new HashMap<>();

        public RegistryCatalog(HolderLookup.RegistryLookup<Enchantment> lookup) {
            this.lookup = lookup;
        }

        public Optional<Holder<Enchantment>> holder(String id) {
            return cache.computeIfAbsent(id, k -> {
                Identifier parsed = Identifier.tryParse(k);
                if (parsed == null) return Optional.empty();
                return lookup.get(ResourceKey.create(Registries.ENCHANTMENT, parsed)).map(h -> (Holder<Enchantment>) h);
            });
        }

        @Override
        public boolean eligible(String id) {
            return holder(id).map(h -> !RemovedEnchantments.isRemoved(h)).orElse(false);
        }

        @Override
        public int maxLevel(String id) {
            return holder(id).map(h -> h.value().getMaxLevel()).orElse(0);
        }

        @Override
        public Set<String> roles(String id) {
            Set<String> out = new HashSet<>();
            holder(id).ifPresent(h -> SlotType.rolesFor(h).forEach(r -> out.add(r.name())));
            return out;
        }

        @Override
        public boolean capstone(String id) {
            return holder(id).map(ArcanumEnchantmentTags::isCapstone).orElse(false);
        }
    }
}
