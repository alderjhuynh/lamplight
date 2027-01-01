package com.aura.lamplight.folio.warlock;

import java.util.Map;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

public final class WarlockLoot {
    private WarlockLoot() {}

    public static void initialize() {
        Map<ResourceKey<LootTable>, Float> chances = Map.of(
            BuiltInLootTables.ANCIENT_CITY, 0.05F,
            BuiltInLootTables.STRONGHOLD_LIBRARY, 0.05F,
            BuiltInLootTables.WOODLAND_MANSION, 0.08F,
            BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS, 0.08F);
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            Float chance = chances.get(key);
            if (chance != null) {
                table.withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .when(LootItemRandomChanceCondition.randomChance(chance))
                    .add(LootItem.lootTableItem(WarlockItems.TARNISHED_IDOL)));
            }
        });
    }
}
