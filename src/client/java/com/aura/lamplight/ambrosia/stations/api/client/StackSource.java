package com.aura.lamplight.ambrosia.stations.api.client;

import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public interface StackSource {
   List<ItemStack> stacks(Player var1);

   boolean click(StationView var1, int var2, int var3, boolean var4);
}
