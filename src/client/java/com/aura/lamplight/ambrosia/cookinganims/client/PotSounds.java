package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import net.minecraft.sounds.SoundEvent;

final class PotSounds {
   static final SoundEvent BODY = event("pot.body");
   static final SoundEvent STIR = event("pot.stir");
   static final SoundEvent PLOP = event("pot.plop");
   static final SoundEvent BURST = event("pot.burst");
   static final SoundEvent BLUB = event("pot.blub");
   static final SoundEvent SCOOP = event("pot.scoop");

   private PotSounds() {
   }

   private static SoundEvent event(String name) {
      return SoundEvent.createVariableRangeEvent(CookingAnims.id(name));
   }
}
