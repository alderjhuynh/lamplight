package com.aura.lamplight.ambrosia.cookinganims.station;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.aura.lamplight.ambrosia.cookinganims.delight.ItemUtils;

public final class CaughtDrops {
   private static final ThreadLocal<List<CaughtDrops.Drop>> CAUGHT = new ThreadLocal<>();
   private static final ThreadLocal<Boolean> QUIET = ThreadLocal.withInitial(() -> false);

   private CaughtDrops() {
   }

   public static List<ItemStack> catching(boolean quiet, BooleanSupplier action) {
      List<CaughtDrops.Drop> previous = CAUGHT.get();
      List<CaughtDrops.Drop> caught = new ArrayList<>();
      CAUGHT.set(caught);
      QUIET.set(quiet);

      try {
         return action.getAsBoolean() ? caught.stream().map(CaughtDrops.Drop::stack).toList() : null;
      } finally {
         CAUGHT.set(previous);
         QUIET.set(false);
      }
   }

   public static void begin() {
      CAUGHT.set(new ArrayList<>());
   }

   public static List<CaughtDrops.Drop> end() {
      List<CaughtDrops.Drop> caught = CAUGHT.get();
      CAUGHT.remove();
      return caught == null ? List.of() : caught;
   }

   public static boolean take(ItemStack stack, double x, double y, double z, double dx, double dy, double dz) {
      List<CaughtDrops.Drop> caught = CAUGHT.get();
      if (caught == null) {
         return false;
      }

      caught.add(new CaughtDrops.Drop(stack.copy(), x, y, z, dx, dy, dz));
      return true;
   }

   public static boolean isQuiet() {
      return QUIET.get();
   }

   public record Drop(ItemStack stack, double x, double y, double z, double dx, double dy, double dz) {
      public void spawn(Level level) {
         ItemUtils.spawnItemEntity(level, this.stack, this.x, this.y, this.z, this.dx, this.dy, this.dz);
      }
   }
}
