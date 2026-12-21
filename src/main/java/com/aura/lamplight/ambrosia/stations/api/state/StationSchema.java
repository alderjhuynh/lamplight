package com.aura.lamplight.ambrosia.stations.api.state;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class StationSchema {
   public static final StationSchema EMPTY = builder().build();
   private final Map<String, StationSchema.SlotGroup> slotGroups;
   private final Map<String, ControlSpec> controls;
   private final Set<String> outputs;
   private final Map<String, TankSpec> tanks;

   private StationSchema(StationSchema.Builder builder) {
      this.slotGroups = Collections.unmodifiableMap(new LinkedHashMap<>(builder.slotGroups));
      this.controls = Collections.unmodifiableMap(new LinkedHashMap<>(builder.controls));
      this.outputs = Collections.unmodifiableSet(new LinkedHashSet<>(builder.outputs));
      this.tanks = Collections.unmodifiableMap(new LinkedHashMap<>(builder.tanks));
   }

   public static StationSchema.Builder builder() {
      return new StationSchema.Builder();
   }

   public Map<String, StationSchema.SlotGroup> slotGroups() {
      return this.slotGroups;
   }

   public Map<String, ControlSpec> controls() {
      return this.controls;
   }

   public Set<String> outputs() {
      return this.outputs;
   }

   public Map<String, TankSpec> tanks() {
      return this.tanks;
   }

   public boolean hasSlot(SlotRef ref) {
      StationSchema.SlotGroup group = this.slotGroups.get(ref.group());
      return group != null && ref.index() < group.size();
   }

   public boolean hasItems() {
      return !this.slotGroups.isEmpty() || !this.outputs.isEmpty();
   }

   public boolean keepsItems() {
      return this.slotGroups.values().stream().anyMatch(group -> !group.rules().returnOnClose()) || this.tanks.values().stream().anyMatch(TankSpec::keep);
   }

   public static final class Builder {
      private final Map<String, StationSchema.SlotGroup> slotGroups = new LinkedHashMap<>();
      private final Map<String, ControlSpec> controls = new LinkedHashMap<>();
      private final Set<String> outputs = new LinkedHashSet<>();
      private final Map<String, TankSpec> tanks = new LinkedHashMap<>();

      private Builder() {
      }

      public StationSchema.Builder tank(String name, TankSpec spec) {
         this.checkName(name);
         this.tanks.put(name, spec);
         return this;
      }

      public StationSchema.Builder slots(String name, int count) {
         return this.slots(name, count, SlotRules.DEFAULT);
      }

      public StationSchema.Builder slots(String name, int count, SlotRules rules) {
         this.checkName(name);
         this.slotGroups.put(name, new StationSchema.SlotGroup(name, count, rules));
         return this;
      }

      public StationSchema.Builder control(String name, ControlSpec spec) {
         this.checkName(name);
         this.controls.put(name, spec);
         return this;
      }

      public StationSchema.Builder output(String name) {
         this.checkName(name);
         this.outputs.add(name);
         return this;
      }

      public StationSchema build() {
         return new StationSchema(this);
      }

      private void checkName(String name) {
         if (!name.matches("[a-z0-9_]+")) {
            throw new IllegalArgumentException("Names are lower case letters, digits and _: " + name);
         } else if (this.slotGroups.containsKey(name) || this.controls.containsKey(name) || this.outputs.contains(name) || this.tanks.containsKey(name)) {
            throw new IllegalArgumentException("Name used twice: " + name);
         }
      }
   }

   public record SlotGroup(String name, int size, SlotRules rules) {
      public SlotGroup(String name, int size, SlotRules rules) {
         if (size >= 1 && size <= 256) {
            this.name = name;
            this.size = size;
            this.rules = rules;
         } else {
            throw new IllegalArgumentException("Slot group \"" + name + "\" must have 1..256 slots, got " + size);
         }
      }

      public SlotRef ref(int index) {
         return new SlotRef(this.name, index);
      }
   }
}
