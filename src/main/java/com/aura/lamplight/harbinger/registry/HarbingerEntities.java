package com.aura.lamplight.harbinger.registry;

import com.aura.lamplight.harbinger.Harbinger;
import com.aura.lamplight.harbinger.sandworm.SandwormEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

public final class HarbingerEntities {
	public static final EntityType<SandwormEntity> SANDWORM = register("sandworm",
			EntityType.Builder.of(SandwormEntity::new, MobCategory.MONSTER)
					.sized(SandwormEntity.WIDTH, SandwormEntity.HEIGHT)
					.eyeHeight(SandwormEntity.HEAD_RISE)
					.fireImmune()
					.noLootTable() // TODO(loot)
					.clientTrackingRange(16)
					.updateInterval(2));
	public static final Item SANDWORM_SPAWN_EGG = registerEgg("sandworm_spawn_egg", SANDWORM, 0xD9B96A, 0x4A3418);

	private HarbingerEntities() {
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		Identifier id = Harbinger.id(name);
		EntityType<T> type = builder.build(ResourceKey.create(Registries.ENTITY_TYPE, id));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, id, type);
	}

	private static Item registerEgg(String name, EntityType<?> type, int base, int spots) {
		Identifier id = Harbinger.id(name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item egg = new SpawnEggItem(new Item.Properties().setId(key).spawnEgg(type));
		return Registry.register(BuiltInRegistries.ITEM, key, egg);
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(SANDWORM, SandwormEntity.createAttributes().build());
	}
}
