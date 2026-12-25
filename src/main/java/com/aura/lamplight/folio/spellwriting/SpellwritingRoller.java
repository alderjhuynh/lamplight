package com.aura.lamplight.folio.spellwriting;

import com.aura.lamplight.folio.item.ModItems;
import com.aura.lamplight.folio.item.ScrollItem;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.folio.spell.Spells;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;
import org.jspecify.annotations.Nullable;

public final class SpellwritingRoller {
    public static final int MAX_COST = 30;

    private static final long SALT = 0x5E11_C0DEL;

    private SpellwritingRoller() {}

    public record Roll(Spell spell, int level) {}

    public static boolean isBlankScroll(final ItemStack stack) {
        return stack.is(ModItems.BLANK_SCROLL);
    }

    public static boolean isAmethystShard(final ItemStack stack) {
        return stack.is(Items.AMETHYST_SHARD);
    }

    public static int countShelves(final Level level, final BlockPos pos) {
        int shelves = 0;
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (EnchantingTableBlock.isValidBookShelf(level, pos, offset)) {
                shelves++;
            }
        }
        return shelves;
    }

    public static int cost(final RandomSource random, final int slot, final int shelves) {
        int bookcases = Math.min(shelves, 15);
        int selected = random.nextInt(8) + 1 + (bookcases >> 1) + random.nextInt(bookcases + 1);
        if (slot == 0) {
            return Math.max(selected / 3, 1);
        }
        return slot == 1 ? selected * 2 / 3 + 1 : Math.max(selected, bookcases * 2);
    }

    public static int levelFor(final int maxLevel, final int cost, final float roll) {
        int max = Math.max(1, maxLevel);
        float power = Mth.clamp(cost / (float) MAX_COST, 0.0F, 1.0F);
        float fraction = 0.5F * roll + 0.5F * power;
        return Mth.clamp(1 + (int) (fraction * max), 1, max);
    }

    public static List<List<Spell>> poolsBySchool(final Collection<? extends Spell> spells) {
        EnumMap<SpellSchool, List<Spell>> bySchool = new EnumMap<>(SpellSchool.class);
        for (Spell spell : spells) {
            bySchool.computeIfAbsent(spell.school(), k -> new ArrayList<>()).add(spell);
        }
        return new ArrayList<>(bySchool.values());
    }

    public static @Nullable Roll roll(final int seed, final int slot, final int cost) {
        List<List<Spell>> schools = poolsBySchool(Spells.all());
        if (schools.isEmpty()) {
            return null;
        }
        RandomSource random = RandomSource.create(((long) seed + slot * 0x9E3779B97F4A7C15L) ^ SALT);
        List<Spell> pool = schools.get(random.nextInt(schools.size()));
        Spell spell = pool.get(random.nextInt(pool.size()));
        return new Roll(spell, levelFor(spell.maxLevel(), cost, random.nextFloat()));
    }

    public static ItemStack write(final Roll roll) {
        Item item = BuiltInRegistries.ITEM.getOptional(roll.spell().school().scrollItemId()).orElse(null);
        if (item == null) {
            return ItemStack.EMPTY;
        }
        return ScrollItem.attune(new ItemStack(item), roll.spell(), roll.level());
    }
}
