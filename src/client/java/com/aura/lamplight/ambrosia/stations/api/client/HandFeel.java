package com.aura.lamplight.ambrosia.stations.api.client;

public enum HandFeel {
   TICK(0.012F, 320.0F, 0.3F),
   POP(0.03F, 170.0F, 0.6F),
   THUD(0.06F, 70.0F, 0.75F),
   CLICK(0.012F, 420.0F, 0.65F),
   KNOCK(0.05F, 110.0F, 1.0F),
   GRIND(0.05F, 230.0F, 0.45F),
   THICK(0.02F, 90.0F, 0.5F),
   WARMTH(0.18F, 40.0F, 0.14F),
   BUMP(0.025F, 130.0F, 0.45F);

   private final float seconds;
   private final float frequency;
   private final float strength;

   HandFeel(float seconds, float frequency, float strength) {
      this.seconds = seconds;
      this.frequency = frequency;
      this.strength = strength;
   }

   public float seconds() {
      return this.seconds;
   }

   public float frequency() {
      return this.frequency;
   }

   public float strength() {
      return this.strength;
   }
}
