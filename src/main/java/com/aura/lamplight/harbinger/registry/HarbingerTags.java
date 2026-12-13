package com.aura.lamplight.harbinger.registry;

import com.aura.lamplight.harbinger.Harbinger;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public final class HarbingerTags {
	public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, Harbinger.id("bosses"));

	private HarbingerTags() {
	}
}
