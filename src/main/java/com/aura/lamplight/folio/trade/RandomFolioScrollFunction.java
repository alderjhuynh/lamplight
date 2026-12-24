package com.aura.lamplight.folio.trade;

import com.aura.lamplight.folio.item.ScrollItem;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.folio.spell.SpellType;
import com.aura.lamplight.folio.spell.Spells;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;

public final class RandomFolioScrollFunction implements LootItemFunction {

    public static final MapCodec<RandomFolioScrollFunction> MAP_CODEC = RecordCodecBuilder.<RandomFolioScrollFunction>mapCodec(
        instance -> instance.group(
            SpellSchool.CODEC.optionalFieldOf("school").forGetter(RandomFolioScrollFunction::school)
        ).apply(instance, RandomFolioScrollFunction::new)
    );

    private final Optional<SpellSchool> school;

    private RandomFolioScrollFunction(final Optional<SpellSchool> school) {
        this.school = school;
    }

    private Optional<SpellSchool> school() {
        return school;
    }

    @Override
    public MapCodec<? extends LootItemFunction> codec() {
        return MAP_CODEC;
    }

    @Override
    public ItemStack apply(final ItemStack stack, final LootContext context) {
        Optional<SpellSchool> requested = school;
        if (requested.isEmpty() && stack.getItem() instanceof ScrollItem input) {
            requested = Optional.of(input.school());
        }
        final SpellSchool filter = requested.orElse(null);
        List<ScrollItem> scrolls = new ArrayList<>(BuiltInRegistries.ITEM.stream()
            .filter(ScrollItem.class::isInstance)
            .map(ScrollItem.class::cast)
            .filter(scroll -> filter == null || filter == scroll.school())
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
            int maxLevel = Math.max(1, spell.maxLevel());
            int level = 1 + Math.min(random.nextInt(maxLevel), random.nextInt(maxLevel));
            return ScrollItem.attune(new ItemStack(scroll), spell, level);
        }

        return ItemStack.EMPTY;
    }
}
