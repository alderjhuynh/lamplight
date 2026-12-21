package com.aura.lamplight.ambrosia.stations.api.client;

import net.minecraft.resources.Identifier;

public record LiquidLook(int color, Identifier sprite, boolean emissive, float viscosity) {
   public static final Identifier LIQUID_SPRITE = Identifier.fromNamespaceAndPath("lamplight", "block/liquid");
   public static final Identifier WATER_SPRITE = Identifier.withDefaultNamespace("block/water_still");
   public static final Identifier LAVA_SPRITE = Identifier.withDefaultNamespace("block/lava_still");

   public LiquidLook(int color, Identifier sprite, boolean emissive) {
      this(color, sprite, emissive, 0.0F);
   }

   public static LiquidLook of(int argb) {
      return new LiquidLook(argb, LIQUID_SPRITE, false);
   }

   public LiquidLook glowing() {
      return new LiquidLook(this.color, this.sprite, true, this.viscosity);
   }

   public LiquidLook thick(float amount) {
      return new LiquidLook(this.color, this.sprite, this.emissive, Math.max(0.0F, Math.min(1.0F, amount)));
   }
}
