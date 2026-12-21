package com.aura.lamplight.ambrosia.stations.impl.client.vr;

import net.minecraft.world.phys.Vec3;

// no
public final class VrSupport {
   private VrSupport() {
   }

   public static void init() {
   }

   public static float worldScale() {
      return 1.0F;
   }

   public static Head head() {
      return null;
   }

   public static void textInput(boolean wanted) {
   }

   public record Head(Vec3 position, Vec3 forward, Vec3 up, double turn) {
   }
}
