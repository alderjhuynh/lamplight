package com.aura.lamplight.mixin.cairn;

import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Creeper.class)
public interface CreeperAccessor {
	@Accessor("maxSwell")
	void cairn$setMaxSwell(int ticks);

	@Accessor("explosionRadius")
	void cairn$setExplosionRadius(int radius);
}
