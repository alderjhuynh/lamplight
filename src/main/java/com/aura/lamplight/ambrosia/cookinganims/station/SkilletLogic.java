package com.aura.lamplight.ambrosia.cookinganims.station;

import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.SlotStorage;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.stations.api.station.StationLogic;
import com.aura.lamplight.ambrosia.cookinganims.ItemNbt;
import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import com.aura.lamplight.ambrosia.cookinganims.delight.SkilletBlockEntity;

public final class SkilletLogic implements StationLogic {
   private static final float STEP = 0.03125F;
   private final SkilletBlockEntity skillet;

   public SkilletLogic(StationContext station) {
      this.skillet = (SkilletBlockEntity)station.blockEntity();
      station.state().bindSlots("pan", new SlotStorage() {
         public int size() {
            return 1;
         }

         public ItemStack get(int index) {
            return SkilletLogic.this.skillet.getStoredStack();
         }

         public void set(int index, ItemStack stack) {
            Platform.INSTANCE.setItem(SkilletLogic.this.skillet, stack);
         }
      });
   }

   public boolean mayPlace(StationContext station, Player player, SlotRef slot, ItemStack stack) {
      return false;
   }

   public boolean mayTake(StationContext station, Player player, SlotRef slot) {
      return false;
   }

   public void tick(StationContext station) {
      this.publish(station);
   }

   public void onCustomAction(StationContext station, Player player, String action, CompoundTag data) {
      switch (action) {
         case "place":
            this.place(station, player, data.getBooleanOr("one", false), data.contains("from") ? data.getIntOr("from", 0) : -1);
            break;
         case "toss":
            this.toss(station, player, data.getFloatOr("strength", 0.0F));
            break;
         case "take":
            this.take(station, player);
      }

      this.publish(station);
   }

   private void place(StationContext station, Player player, boolean one, int from) {
      if (from < 36) {
         ItemStack carried = from >= 0 ? player.getInventory().getItem(from) : player.inventoryMenu.getCarried();
         if (!carried.isEmpty()) {
            boolean wasEmpty = this.skillet.getStoredStack().isEmpty();
            if (!SkilletCooking.place(this.skillet, player, carried, one)) {
               CompoundTag data = new CompoundTag();
               data.put("stack", ItemNbt.save(carried.copyWithCount(1), station.level().registryAccess()));
               station.effect(SkilletStation.EFFECT_REFUSED, "pan", data);
            } else {
               if (from >= 0) {
                  player.getInventory().setItem(from, carried.isEmpty() ? ItemStack.EMPTY : carried);
               } else {
                  player.inventoryMenu.setCarried(carried);
               }

               CompoundTag data = new CompoundTag();
               data.putBoolean("one", !wasEmpty);
               station.effect(SkilletStation.EFFECT_PLACED, "pan", data);
            }
         }
      }
   }

   private void toss(StationContext station, Player player, float strength) {
      if (SkilletCooking.turn(this.skillet, player)) {
         CompoundTag data = new CompoundTag();
         data.putFloat("strength", Math.max(0.0F, Math.min(1.0F, strength)));
         station.effect(SkilletStation.EFFECT_TOSSED, "pan", data);
      } else if (!this.skillet.getStoredStack().isEmpty()) {
         station.effect(SkilletStation.EFFECT_UNTOSSED, "pan", new CompoundTag());
      }
   }

   private void take(StationContext station, Player player) {
      ItemStack taken = SkilletCooking.take(this.skillet);
      if (!taken.isEmpty()) {
         CompoundTag data = new CompoundTag();
         data.put("stack", ItemNbt.save(taken, station.level().registryAccess()));
         station.effect(SkilletStation.EFFECT_TAKEN, "pan", data);
         if (!player.getInventory().add(taken)) {
            player.drop(taken, false);
         }
      }
   }

   private void publish(StationContext station) {
      StationState state = station.state();
      Frying frying = SkilletCooking.frying(this.skillet);
      CompoundTag data = new CompoundTag();
      if (!this.skillet.getStoredStack().isEmpty()) {
         data.putFloat("down", steps(frying.down()));
         data.putFloat("up", steps(frying.up()));
         data.putInt("batch", Math.max(1, Math.min(this.skillet.getStoredStack().getCount(), 16)));
         data.putBoolean("by_hand", frying.byHand());
         data.putBoolean("ready", frying.ready());
      }

      data.putBoolean("heated", this.skillet.isHeated());
      if (!data.equals(state.data())) {
         state.setData(data);
      }
   }

   private static float steps(float done) {
      return done >= 1.0F ? 1.0F : (float)Math.floor(done / 0.03125F) * 0.03125F;
   }
}
