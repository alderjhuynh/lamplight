package com.aura.lamplight.ambrosia.cookinganims;

import net.minecraft.nbt.CompoundTag;

public final class CookingTimes {
   private static final String POT = "cooking_pot";
   private static final String SKILLET = "skillet";
   private static final String STOVE = "stove";
   private static final String KETTLE = "kettle";
   private static volatile CompoundTag received;

   private CookingTimes() {
   }

   public static CompoundTag write() {
      CompoundTag times = new CompoundTag();
      times.putFloat("cooking_pot", CookingAnimsConfig.cookingPotTime());
      times.putFloat("skillet", CookingAnimsConfig.skilletTime());
      times.putFloat("stove", CookingAnimsConfig.stoveTime());
      times.putFloat("kettle", CookingAnimsConfig.kettleTime());
      return times;
   }

   public static void receive(CompoundTag times) {
      received = times;
   }

   public static void clear() {
      received = null;
   }

   public static float cookingPot() {
      return read("cooking_pot", CookingAnimsConfig.cookingPotTime());
   }

   public static float skillet() {
      return read("skillet", CookingAnimsConfig.skilletTime());
   }

   public static float stove() {
      return read("stove", CookingAnimsConfig.stoveTime());
   }

   public static float kettle() {
      return read("kettle", CookingAnimsConfig.kettleTime());
   }

   private static float read(String key, float own) {
      CompoundTag times = received;
      if (times == null) {
         return own;
      } else {
         return times.contains(key) ? times.getFloatOr(key, 0.0F) : 1.0F;
      }
   }
}
