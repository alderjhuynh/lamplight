package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import net.minecraft.world.InteractionHand;

public interface HandSource {
   boolean isTracking();

   default boolean isVr() {
      return this.isTracking();
   }

   HandPose pose(InteractionHand var1);

   default void pulse(InteractionHand hand, float seconds, float strength) {
   }

   default void pulse(InteractionHand hand, float seconds, float frequency, float strength) {
      this.pulse(hand, seconds, strength);
   }

   default void feel(InteractionHand hand, HandFeel feel, float share) {
      this.pulse(hand, feel.seconds(), feel.frequency(), feel.strength() * share);
   }
}
