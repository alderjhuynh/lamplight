package com.aura.lamplight.cairn;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.Set;

public final class BandLoot {
	public static final ResourceKey<LootTable> ELITE_DROP = ResourceKey.create(Registries.LOOT_TABLE, Cairn.id("cairn/band_elite"));

	public record BandCondition(int min, int max) implements LootItemCondition {
		public static final MapCodec<BandCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.intRange(BandMath.MIN_BAND, BandMath.MAX_BAND).optionalFieldOf("min", BandMath.MIN_BAND).forGetter(BandCondition::min),
			Codec.intRange(BandMath.MIN_BAND, BandMath.MAX_BAND).optionalFieldOf("max", BandMath.MAX_BAND).forGetter(BandCondition::max)
		).apply(i, BandCondition::new));

		@Override
		public MapCodec<BandCondition> codec() {
			return CODEC;
		}

		@Override
		public Set<ContextKey<?>> getReferencedContextParams() {
			return Set.of(LootContextParams.THIS_ENTITY);
		}

		@Override
		public boolean test(LootContext context) {
			Entity entity = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
			if (entity == null || !Bands.hasBand(entity)) {
				return false;
			}
			int band = Bands.getBand(entity);
			return band >= min && band <= max;
		}
	}

	private BandLoot() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, Cairn.id("cairn_band"), BandCondition.CODEC);
		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			if (key.identifier().getPath().startsWith("entities/")) {
				tableBuilder.withPool(LootPool.lootPool()
					.setRolls(ConstantValue.exactly(1.0F))
					.add(NestedLootTable.lootTableReference(ELITE_DROP)));
			}
		});
	}
}
