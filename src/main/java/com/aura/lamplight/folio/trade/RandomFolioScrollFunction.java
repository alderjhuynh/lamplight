package com.aura.lamplight.folio.trade;

import com.aura.lamplight.folio.item.ScrollItem;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellType;
import com.aura.lamplight.folio.spell.Spells;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;

public final class RandomFolioScrollFunction implements LootItemFunction {

    public static final RandomFolioScrollFunction INSTANCE = new RandomFolioScrollFunction();
    public static final MapCodec<RandomFolioScrollFunction> MAP_CODEC = MapCodec.unit(INSTANCE);

    private RandomFolioScrollFunction() {}

    @Override
    public MapCodec<? extends LootItemFunction> codec() {
        return MAP_CODEC;
    }

    @Override
    public ItemStack apply(final ItemStack stack, final LootContext context) {
        List<ScrollItem> scrolls = new ArrayList<>(BuiltInRegistries.ITEM.stream()
            .filter(ScrollItem.class::isInstance)
            .map(ScrollItem.class::cast)
            .toList());
        RandomSource random = context.getRandom();

        while (!scrolls.isEmpty()) {
            ScrollItem scroll = scrolls.remove(random.nextInt(scrolls.size()));
            List<Spell> spells = Spells.all().stream()
                .filter(spell -> spell.school() == scroll.school())
                .filter(spell -> spell.type() != SpellType.MULTICAST)
                .toList();
            if (spells.isEmpty()) {
                continue;
            }

            Spell spell = spells.get(random.nextInt(spells.size()));
            return ScrollItem.attune(new ItemStack(scroll), spell, spell.defaultLevel());
        }

        return ItemStack.EMPTY;
    }
}