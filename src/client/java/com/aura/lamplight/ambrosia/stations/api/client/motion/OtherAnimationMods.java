package com.aura.lamplight.ambrosia.stations.api.client.motion;

import com.aura.lamplight.ambrosia.stations.impl.client.body.OtherAnimations;
import java.util.Collection;
import java.util.List;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public final class OtherAnimationMods {
   private OtherAnimationMods() {
   }

   public static void giveWayTo(String addon, Collection<String> modIds) {
      OtherAnimations.giveWayTo(addon, modIds);
   }

   public static List<String> installed() {
      return OtherAnimations.installed();
   }
}
