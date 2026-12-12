package com.aura.lamplight.mixin.journeyman;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemCombinerMenu.class)
public interface ItemCombinerPlayerAccessor {
	@Accessor("player")
	Player lamplight$getPlayer();

	@Accessor("access")
	ContainerLevelAccess lamplight$getAccess();
}
