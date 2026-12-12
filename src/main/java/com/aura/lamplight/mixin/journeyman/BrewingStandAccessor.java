package com.aura.lamplight.mixin.journeyman;

import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BrewingStandBlockEntity.class)
public interface BrewingStandAccessor {
	@Accessor("brewTime")
	int lamplight$getBrewTime();

	@Accessor("brewTime")
	void lamplight$setBrewTime(int ticks);
}
