package com.aura.lamplight.ambrosia.stations.api.station;

import com.aura.lamplight.mixin.ambrosia.stations.MountMenuAccessor;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

public final class MenuBinding {
   public static final int DEFAULT_OPEN_TIMEOUT = 30;
   public static final int DEFAULT_AUTO_DELAY = 3;
   private final List<MenuType<?>> accepted;
   private final Set<Identifier> acceptedNames;
   private final Map<String, MenuBinding.SlotRange> slots;
   private final Map<String, Integer> outputs;
   private final Map<String, Integer> mountExtras;
   private final Function<AbstractContainerMenu, List<Integer>> mountPlaces;
   private final int openTimeoutTicks;
   private final int autoDelayTicks;
   private final boolean mount;

   private MenuBinding(MenuBinding.Builder builder) {
      this.accepted = List.copyOf(builder.accepted);
      this.acceptedNames = Set.copyOf(builder.acceptedNames);
      this.slots = Map.copyOf(builder.slots);
      this.outputs = Map.copyOf(builder.outputs);
      this.mountExtras = Map.copyOf(builder.mountExtras);
      this.mountPlaces = builder.mountPlaces;
      this.openTimeoutTicks = builder.openTimeoutTicks;
      this.autoDelayTicks = builder.autoDelayTicks;
      this.mount = builder.mount;
   }

   public static MenuBinding.Builder of(MenuType<?>... accepted) {
      if (accepted.length == 0) {
         throw new IllegalArgumentException("A menu binding needs at least one menu type");
      } else {
         return new MenuBinding.Builder(List.of(accepted));
      }
   }

   public static MenuBinding.Builder named(Identifier... names) {
      if (names.length == 0) {
         throw new IllegalArgumentException("A menu binding needs at least one menu type");
      } else {
         return new MenuBinding.Builder(List.of()).alsoAccepts(names);
      }
   }

   public static MenuBinding.Builder mount() {
      MenuBinding.Builder builder = new MenuBinding.Builder(List.of());
      builder.mount = true;
      return builder;
   }

   public boolean acceptsMount() {
      return this.mount;
   }

   public boolean accepts(MenuType<?> type) {
      return type != null
         && (this.accepted.contains(type) || !this.acceptedNames.isEmpty() && this.acceptedNames.contains(BuiltInRegistries.MENU.getKey(type)));
   }

   public Set<Identifier> acceptedNames() {
      return this.acceptedNames;
   }

   public List<MenuType<?>> accepted() {
      return this.accepted;
   }

   public Map<String, MenuBinding.SlotRange> slots() {
      return this.slots;
   }

   public Map<String, Integer> mountExtras() {
      return this.mountExtras;
   }

   public int groupSize(String group) {
      MenuBinding.SlotRange range = this.slots.get(group);
      return range != null ? range.count() : this.mountExtras.getOrDefault(group, 0);
   }

   public int menuSlot(AbstractContainerMenu menu, String group, int index) {
      MenuBinding.SlotRange range = this.slots.get(group);
      if (range == null) {
         Integer count = this.mountExtras.get(group);
         if (count != null && index >= 0 && index < count && menu != null) {
            List<Integer> added = this.mountPlaces(menu);
            return index < added.size() ? added.get(index) : -1;
         } else {
            return -1;
         }
      } else {
         return index >= 0 && index < range.count() ? range.first() + index : -1;
      }
   }

   public List<Integer> mountPlaces(AbstractContainerMenu menu) {
      if (menu == null) {
         return List.of();
      }

      List<Integer> places = this.mountPlaces.apply(menu);
      return places == null ? List.of() : places;
   }

   public static List<Integer> addedMountSlots(AbstractContainerMenu menu) {
      List<Integer> added = new ArrayList<>();
      if (menu != null && !menu.slots.isEmpty()) {
         Container animals = menu instanceof AbstractMountInventoryMenu mount
            ? ((MountMenuAccessor)mount).stations$mountContainer()
            : ((Slot)menu.slots.get(0)).container;

         for (int i = 2; i < menu.slots.size(); i++) {
            Slot slot = (Slot)menu.slots.get(i);
            boolean chest = slot.getClass() == Slot.class && slot.container == animals;
            if (!(slot.container instanceof Inventory) && !chest) {
               added.add(i);
            }
         }

         return added;
      } else {
         return added;
      }
   }

   public Map<String, Integer> outputs() {
      return this.outputs;
   }

   public int openTimeoutTicks() {
      return this.openTimeoutTicks;
   }

   public int autoDelayTicks() {
      return this.autoDelayTicks;
   }

   public static final class Builder {
      private final List<MenuType<?>> accepted;
      private final Set<Identifier> acceptedNames = new LinkedHashSet<>();
      private final Map<String, MenuBinding.SlotRange> slots = new LinkedHashMap<>();
      private final Map<String, Integer> outputs = new LinkedHashMap<>();
      private final Map<String, Integer> mountExtras = new LinkedHashMap<>();
      private Function<AbstractContainerMenu, List<Integer>> mountPlaces = MenuBinding::addedMountSlots;
      private int openTimeoutTicks = 30;
      private int autoDelayTicks = 3;
      private boolean mount;

      private Builder(List<MenuType<?>> accepted) {
         this.accepted = accepted;
      }

      public MenuBinding.Builder alsoAccepts(Identifier... names) {
         for (Identifier name : names) {
            this.acceptedNames.add(Objects.requireNonNull(name));
         }

         return this;
      }

      public MenuBinding.Builder slots(String group, int firstMenuSlot, int count) {
         if (firstMenuSlot >= 0 && count > 0) {
            this.slots.put(Objects.requireNonNull(group), new MenuBinding.SlotRange(firstMenuSlot, count));
            return this;
         } else {
            throw new IllegalArgumentException("Bad menu slots for " + group + ": " + firstMenuSlot + " + " + count);
         }
      }

      public MenuBinding.Builder mountExtras(String group, int count) {
         if (!this.mount) {
            throw new IllegalStateException("mountExtras(" + group + ") needs MenuBinding.mount()");
         }

         if (count <= 0) {
            throw new IllegalArgumentException("Bad count for " + group + ": " + count);
         }

         this.mountExtras.put(Objects.requireNonNull(group), count);
         return this;
      }

      public MenuBinding.Builder mountPlaces(Function<AbstractContainerMenu, List<Integer>> places) {
         if (!this.mount) {
            throw new IllegalStateException("mountPlaces needs MenuBinding.mount()");
         }

         this.mountPlaces = Objects.requireNonNull(places);
         return this;
      }

      public MenuBinding.Builder output(String name, int menuSlot) {
         if (menuSlot < 0) {
            throw new IllegalArgumentException("Bad menu slot for " + name + ": " + menuSlot);
         }

         this.outputs.put(Objects.requireNonNull(name), menuSlot);
         return this;
      }

      public MenuBinding.Builder openTimeoutTicks(int ticks) {
         this.openTimeoutTicks = Math.max(1, ticks);
         return this;
      }

      public MenuBinding.Builder autoDelayTicks(int ticks) {
         this.autoDelayTicks = Math.max(2, ticks);
         return this;
      }

      public MenuBinding build() {
         return new MenuBinding(this);
      }
   }

   public record SlotRange(int first, int count) {
   }
}
