package com.aura.lamplight.ambrosia.stations.impl;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.stations.api.station.StationListener;
import com.aura.lamplight.ambrosia.stations.api.station.StationLogic;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class Listeners {
   private static final List<StationListener> ALL = new CopyOnWriteArrayList<>();
   private static final Map<Identifier, List<StationListener>> BY_STATION = new ConcurrentHashMap<>();
   private static final Set<StationListener> FAILED = ConcurrentHashMap.newKeySet();
   private static final StationListener[] NONE = new StationListener[0];

   private Listeners() {
   }

   public static void add(StationListener listener) {
      ALL.add(listener);
   }

   public static void add(Identifier station, StationListener listener) {
      BY_STATION.computeIfAbsent(station, key -> new CopyOnWriteArrayList<>()).add(listener);
   }

   public static StationListener[] of(Identifier station) {
      List<StationListener> own = BY_STATION.get(station);
      if ((own == null || own.isEmpty()) && ALL.isEmpty()) {
         return NONE;
      }

      List<StationListener> listeners = new ArrayList<>();
      if (own != null) {
         listeners.addAll(own);
      }

      listeners.addAll(ALL);
      return listeners.toArray(NONE);
   }

   public static StationLogic wrap(Identifier station, StationLogic logic) {
      StationListener[] listeners = of(station);
      return listeners.length == 0 ? logic : new Listeners.Listened(logic, listeners);
   }

   public static void effect(StationLogic logic, StationContext station, Identifier effect, String node, CompoundTag data) {
      if (logic instanceof Listeners.Listened listened) {
         for (StationListener listener : listened.listeners) {
            run(listener, () -> listener.onEffect(station, effect, node, data));
         }
      }
   }

   private static void run(StationListener listener, Runnable call) {
      try {
         call.run();
      } catch (RuntimeException e) {
         failed(listener, e);
      }
   }

   private static boolean ask(StationListener listener, BooleanSupplier call) {
      try {
         return call.getAsBoolean();
      } catch (RuntimeException e) {
         failed(listener, e);
         return true;
      }
   }

   private static void failed(StationListener listener, RuntimeException e) {
      if (FAILED.add(listener)) {
         StationsMod.LOGGER.error("Station listener {} failed (logged once; it is still called)", listener.getClass().getName(), e);
      }
   }

   private static final class Listened implements StationLogic {
      private final StationLogic logic;
      private final StationListener[] listeners;

      Listened(StationLogic logic, StationListener[] listeners) {
         this.logic = logic;
         this.listeners = listeners;
      }

      @Override
      public void onOpen(StationContext station, Player player) {
         this.logic.onOpen(station, player);

         for (StationListener listener : this.listeners) {
            Listeners.run(listener, () -> listener.onOpen(station, player));
         }
      }

      @Override
      public void onClose(StationContext station, Player player) {
         this.logic.onClose(station, player);

         for (StationListener listener : this.listeners) {
            Listeners.run(listener, () -> listener.onClose(station, player));
         }
      }

      @Override
      public boolean mayPlace(StationContext station, Player player, SlotRef slot, ItemStack stack) {
         if (!this.logic.mayPlace(station, player, slot, stack)) {
            return false;
         }

         for (StationListener listener : this.listeners) {
            if (!Listeners.ask(listener, () -> listener.mayPlace(station, player, slot, stack))) {
               return false;
            }
         }

         return true;
      }

      @Override
      public boolean mayTake(StationContext station, Player player, SlotRef slot) {
         if (!this.logic.mayTake(station, player, slot)) {
            return false;
         }

         for (StationListener listener : this.listeners) {
            if (!Listeners.ask(listener, () -> listener.mayTake(station, player, slot))) {
               return false;
            }
         }

         return true;
      }

      @Override
      public boolean mayPour(StationContext station, Player player, String from, String to, TankContents liquid) {
         if (!this.logic.mayPour(station, player, from, to, liquid)) {
            return false;
         }

         for (StationListener listener : this.listeners) {
            if (!Listeners.ask(listener, () -> listener.mayPour(station, player, from, to, liquid))) {
               return false;
            }
         }

         return true;
      }

      @Override
      public void updateOutputs(StationContext station) {
         this.logic.updateOutputs(station);
      }

      @Override
      public ItemStack takeOutput(StationContext station, Player player, String output) {
         return this.logic.takeOutput(station, player, output);
      }

      @Override
      public void onTaken(StationContext station, Player player, SlotRef slot, ItemStack stack) {
         this.logic.onTaken(station, player, slot, stack);

         for (StationListener listener : this.listeners) {
            Listeners.run(listener, () -> listener.onTaken(station, player, slot, stack));
         }
      }

      @Override
      public void onSlotChanged(StationContext station, SlotRef slot) {
         this.logic.onSlotChanged(station, slot);

         for (StationListener listener : this.listeners) {
            Listeners.run(listener, () -> listener.onSlotChanged(station, slot));
         }
      }

      @Override
      public void onPoseChanged(StationContext station, Player player, SlotRef slot, ItemPose pose) {
         this.logic.onPoseChanged(station, player, slot, pose);

         for (StationListener listener : this.listeners) {
            Listeners.run(listener, () -> listener.onPoseChanged(station, player, slot, pose));
         }
      }

      @Override
      public void onControlChanged(StationContext station, Player player, String control, float value) {
         this.logic.onControlChanged(station, player, control, value);

         for (StationListener listener : this.listeners) {
            Listeners.run(listener, () -> listener.onControlChanged(station, player, control, value));
         }
      }

      @Override
      public void onButton(StationContext station, Player player, String control) {
         this.logic.onButton(station, player, control);

         for (StationListener listener : this.listeners) {
            Listeners.run(listener, () -> listener.onButton(station, player, control));
         }
      }

      @Override
      public void onPoured(StationContext station, Player player, String from, String to, TankContents poured) {
         this.logic.onPoured(station, player, from, to, poured);

         for (StationListener listener : this.listeners) {
            Listeners.run(listener, () -> listener.onPoured(station, player, from, to, poured));
         }
      }

      @Override
      public void onCustomAction(StationContext station, Player player, String action, CompoundTag data) {
         this.logic.onCustomAction(station, player, action, data);
         if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            com.aura.lamplight.puppeteer.KitchenAnimations.act(serverPlayer, action);
         }

         for (StationListener listener : this.listeners) {
            Listeners.run(listener, () -> listener.onCustomAction(station, player, action, data));
         }
      }

      @Override
      public void tick(StationContext station) {
         this.logic.tick(station);
      }
   }
}
