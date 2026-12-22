package com.aura.lamplight.picturesque.tpcam.api.client;

public enum CeilingSize {
   SIZE_3X3(1),
   SIZE_5X5(2);

   private final int radius;

   CeilingSize(int radius) {
      this.radius = radius;
   }

   public int getRadius() {
      return this.radius;
   }
}
