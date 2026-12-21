package com.aura.lamplight.ambrosia.stations.api.client.motion;

import com.aura.lamplight.ambrosia.stations.impl.client.motion.Beds;
import java.util.function.BiFunction;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public record BedMotion(boolean model, boolean view, float speed, boolean givesWay) {
   public static void register(BiFunction<AbstractClientPlayer, BlockState, @Nullable BedMotion> rule) {
      Beds.get().add(rule);
   }
}
