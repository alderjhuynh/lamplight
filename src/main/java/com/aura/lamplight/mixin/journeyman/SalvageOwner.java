package com.aura.lamplight.mixin.journeyman;

import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public interface SalvageOwner {
	@Nullable Player lamplight$player();
}
