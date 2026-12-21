package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.stations.api.Stations;
import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnimsConfig;
import com.aura.lamplight.ambrosia.cookinganims.ItemNbt;
import com.aura.lamplight.ambrosia.cookinganims.KitchenTags;
import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import com.aura.lamplight.ambrosia.food.PanFriedFoods;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.aura.lamplight.ambrosia.cookinganims.delight.SkilletBlock;
import com.aura.lamplight.ambrosia.cookinganims.delight.SkilletBlockEntity;

public final class SkilletCooking {
   public static final int BATCH = 16;
   private static final float PACE = 1.5F;
   private static final int TURN_GAP = 8;

   private SkilletCooking() {
   }

   public static boolean fries(Level level, ItemStack stack) {
      return level != null && !stack.isEmpty() && PanFriedFoods.isUncookedFood(level, stack);
   }

   public static int sideTicks(int skilletTicks, int batch, float times) {
      return Math.max(1, Math.round(skilletTicks * times * (float)Math.sqrt(Math.max(1, batch)) / 1.5F / 2.0F));
   }

   public static int skilletTicks(Level level, ItemStack stack) {
      return fries(level, stack) ? SkilletBlock.getSkilletCookingTime(600, 0) : 0;
   }

   public static Frying frying(SkilletBlockEntity skillet) {
      return ((FryingPan)skillet).cookinganims$frying();
   }

   public static boolean fry(SkilletBlockEntity skillet, ItemStack stack) {
      Frying frying = frying(skillet);
      Level level = skillet.getLevel();
      if (!frying.byHand() || level == null) {
         return false;
      }

      if (frying.ready()) {
         return true;
      }

      if (fries(level, stack)) {
         frying.batch(Math.min(stack.getCount(), 16));
         int ticks = skilletTicks(level, stack);
         if (isOneSided(stack)) {
            frying.fryThrough(0.5F / sideTicks(ticks, frying.batch(), CookingAnimsConfig.skilletTime()));
         } else {
            frying.fry(1.0F / sideTicks(ticks, frying.batch(), CookingAnimsConfig.skilletTime()));
         }

         if (frying.down() >= 1.0F && frying.up() >= 1.0F) {
            finish(skillet, frying, stack);
         }
      }

      send(skillet, false);
      return true;
   }

   public static void check(SkilletBlockEntity skillet) {
      Frying frying = frying(skillet);
      if (skillet.getStoredStack().isEmpty() && (frying.byHand() || frying.down() > 0.0F || frying.up() > 0.0F)) {
         frying.farmersDelightsWay();
         send(skillet, true);
      }
   }

   public static boolean place(SkilletBlockEntity skillet, Player player, ItemStack carried, boolean one) {
      if (!takes(skillet, carried)) {
         return false;
      }

      ItemStack inPan = skillet.getStoredStack();
      int moved = Math.min(one ? 1 : carried.getCount(), Math.min(16, carried.getMaxStackSize()) - inPan.getCount());
      if (moved <= 0) {
         return false;
      }

      frying(skillet).byHand(player.getUUID());
      Platform.INSTANCE.setItem(skillet, inPan.isEmpty() ? carried.copyWithCount(moved) : inPan.copyWithCount(inPan.getCount() + moved));
      carried.shrink(moved);
      send(skillet, true);
      return true;
   }

   public static boolean takes(SkilletBlockEntity skillet, ItemStack stack) {
      ItemStack inPan = skillet.getStoredStack();
      return !stack.isEmpty()
            && !frying(skillet).ready()
            && fries(skillet.getLevel(), stack)
         ? inPan.isEmpty() || ItemStack.isSameItemSameComponents(inPan, stack) && inPan.getCount() < Math.min(16, stack.getMaxStackSize())
         : false;
   }

   public static boolean turn(SkilletBlockEntity skillet, Player player) {
      Level level = skillet.getLevel();
      Frying frying = frying(skillet);
      if (level != null
         && !skillet.getStoredStack().isEmpty()
         && !frying.ready()
         && level.getGameTime() - frying.turnedAt() >= 8L
         && fries(level, skillet.getStoredStack())) {
         if (!frying.byHand()) {
            frying.reset();
         }

         frying.byHand(player.getUUID());
         frying.turn(level.getGameTime());
         send(skillet, true);
         return true;
      } else {
         return false;
      }
   }

   public static ItemStack take(SkilletBlockEntity skillet) {
      ItemStack inPan = skillet.getStoredStack().copy();
      Platform.INSTANCE.setItem(skillet, ItemStack.EMPTY);
      frying(skillet).farmersDelightsWay();
      send(skillet, true);
      return inPan;
   }

   public static boolean isOneSided(ItemStack stack) {
      return stack.is(KitchenTags.ONE_SIDED);
   }

   public static boolean isDone(Level level, ItemStack stack, boolean ready) {
      return !stack.isEmpty() && (ready || !fries(level, stack));
   }

   private static void finish(SkilletBlockEntity skillet, Frying frying, ItemStack stack) {
      Level level = skillet.getLevel();
      int count = Math.min(frying.batch(), stack.getCount());
      ItemStack raw = stack.copyWithCount(1);
      List<ItemStack> made = new ArrayList<>();
      ItemStack fried = PanFriedFoods.panFry(level, raw).orElse(raw);
      made.add(fried.copyWithCount(fried.getCount() * count));
      ItemStack had = skillet.getStoredStack();
      Platform.INSTANCE.setItem(skillet, had.copyWithCount(Math.max(0, had.getCount() - count)));

      List<ItemStack> done = merged(made);
      ItemStack left = skillet.getStoredStack().copy();
      Optional<StationContext> station = level instanceof ServerLevel server ? Stations.activeStation(server, skillet.getBlockPos()) : Optional.empty();
      if (left.isEmpty() && done.size() == 1 && done.get(0).getCount() <= done.get(0).getMaxStackSize()) {
         Platform.INSTANCE.setItem(skillet, done.get(0));
         frying.serve();
         CompoundTag ready = new CompoundTag();
         ready.put("stack", ItemNbt.save(done.get(0), level.registryAccess()));
         ready.putBoolean("in_pan", true);
         station.ifPresent(at -> at.effect(SkilletStation.EFFECT_FRIED, "pan", ready));
      } else {
         Platform.INSTANCE.setItem(skillet, left);
         frying.reset();
         if (left.isEmpty()) {
            frying.farmersDelightsWay();
         }

         if (!done.isEmpty()) {
            Optional<Player> cook = station.flatMap(
               at -> at.users()
                  .stream()
                  .map(player -> (Player)player)
                  .min((a, b) -> Boolean.compare(!a.getUUID().equals(frying.cook()), !b.getUUID().equals(frying.cook())))
            );
            CompoundTag data = new CompoundTag();
            data.put("stack", ItemNbt.save(done.get(0), level.registryAccess()));
            data.putBoolean("to_cook", cook.isPresent());

            for (ItemStack each : done) {
               if (cook.isPresent()) {
                  if (!cook.get().getInventory().add(each)) {
                     cook.get().drop(each, false);
                  }
               } else {
                  jumpOut(skillet, each);
               }
            }

            station.ifPresent(at -> at.effect(SkilletStation.EFFECT_FRIED, "pan", data));
         }
      }
   }

   private static List<ItemStack> merged(List<ItemStack> items) {
      List<ItemStack> stacks = new ArrayList<>();

      for (ItemStack item : items) {
         if (!item.isEmpty()) {
            ItemStack same = stacks.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, item)).findFirst().orElse(null);
            if (same != null) {
               same.grow(item.getCount());
            } else {
               stacks.add(item.copy());
            }
         }
      }

      return stacks;
   }

   private static void jumpOut(SkilletBlockEntity skillet, ItemStack done) {
      Level level = skillet.getLevel();
      BlockPos pos = skillet.getBlockPos();
      Direction side = ((Direction)skillet.getBlockState().getValue(SkilletBlock.FACING)).getClockWise();
      ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, done, side.getStepX() * 0.08, 0.25, side.getStepZ() * 0.08);
      level.addFreshEntity(item);
   }

   private static void send(SkilletBlockEntity skillet, boolean always) {
      Frying frying = frying(skillet);
      boolean due = frying.dueToSend();
      if (always || due) {
         skillet.setChanged();
         Level level = skillet.getLevel();
         if (level != null) {
            level.sendBlockUpdated(skillet.getBlockPos(), skillet.getBlockState(), skillet.getBlockState(), 2);
         }
      }
   }
}
