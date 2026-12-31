package com.aura.lamplight.folio.loot;

import com.aura.lamplight.folio.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

public final class RuinedBookLoot {
    private RuinedBookLoot() {}

    private record Drop(ResourceKey<LootTable> table, Item book, float chance) {}

    private static final List<Drop> DROPS = new ArrayList<>();

    public static void initialize() {
        add(BuiltInLootTables.SIMPLE_DUNGEON, ModItems.TATTERED_SPELLBOOK, 0.25F);
        add(BuiltInLootTables.ABANDONED_MINESHAFT, ModItems.TATTERED_SPELLBOOK, 0.15F);
        add(BuiltInLootTables.STRONGHOLD_CORRIDOR, ModItems.TATTERED_SPELLBOOK, 0.20F);
        add(BuiltInLootTables.JUNGLE_TEMPLE, ModItems.ROTTING_SPELLBOOK, 0.35F);
        add(BuiltInLootTables.WOODLAND_MANSION, ModItems.ROTTING_SPELLBOOK, 0.15F);
        add(BuiltInLootTables.STRONGHOLD_LIBRARY, ModItems.RAMBLING_NOTES, 0.35F);
        add(BuiltInLootTables.END_CITY_TREASURE, ModItems.RAMBLING_NOTES, 0.20F);
        add(BuiltInLootTables.NETHER_BRIDGE, ModItems.CHARRED_NOTEBOOK, 0.20F);
        add(BuiltInLootTables.RUINED_PORTAL, ModItems.CHARRED_NOTEBOOK, 0.15F);
        add(BuiltInLootTables.VILLAGE_TEMPLE, ModItems.PRISTINE_JOURNAL, 0.30F);
        add(BuiltInLootTables.DESERT_PYRAMID, ModItems.PRISTINE_JOURNAL, 0.20F);
        add(BuiltInLootTables.IGLOO_CHEST, ModItems.FROZEN_FOLIO, 0.60F);
        add(BuiltInLootTables.ANCIENT_CITY_ICE_BOX, ModItems.FROZEN_FOLIO, 0.35F);
        add(BuiltInLootTables.VILLAGE_SNOWY_HOUSE, ModItems.FROZEN_FOLIO, 0.10F);
        add(BuiltInLootTables.SHIPWRECK_SUPPLY, ModItems.SINGED_ALMANAC, 0.15F);
        add(BuiltInLootTables.SHIPWRECK_MAP, ModItems.SINGED_ALMANAC, 0.15F);
        add(BuiltInLootTables.BURIED_TREASURE, ModItems.SINGED_ALMANAC, 0.25F);
        add(BuiltInLootTables.PILLAGER_OUTPOST, ModItems.BLOODSTAINED_DIARY, 0.30F);
        add(BuiltInLootTables.BASTION_TREASURE, ModItems.BLOODSTAINED_DIARY, 0.30F);
        add(BuiltInLootTables.BASTION_OTHER, ModItems.BLOODSTAINED_DIARY, 0.10F);
        add(BuiltInLootTables.TRIAL_CHAMBERS_REWARD, ModItems.WINDSWEPT_PAGES, 0.20F);
        add(BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, ModItems.WINDSWEPT_PAGES, 0.35F);

        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            for (Drop drop : DROPS) {
                if (drop.table().equals(key)) {
                    table.withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .when(LootItemRandomChanceCondition.randomChance(drop.chance()))
                        .add(LootItem.lootTableItem(drop.book())));
                }
            }
        });
    }

    private static void add(final ResourceKey<LootTable> table, final Item book, final float chance) {
        DROPS.add(new Drop(table, book, chance));
    }
}
