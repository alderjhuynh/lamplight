package com.aura.lamplight.ambrosia.stations.api.state;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class StationState {
   private final StationSchema schema;
   private final Map<String, ItemStack[]> slots = new HashMap<>();
   private final Map<String, SlotStorage> storages = new HashMap<>();
   private final Map<String, Float> controls = new HashMap<>();
   private final Map<String, ItemStack> outputs = new HashMap<>();
   private final Map<String, TankContents> tanks = new HashMap<>();
   private final Map<SlotRef, ItemPose> poses = new HashMap<>();
   private final Set<SlotRef> dirtyPoses = new LinkedHashSet<>();
   private final Set<SlotRef> dirtySlots = new LinkedHashSet<>();
   private final Set<String> dirtyTanks = new LinkedHashSet<>();
   private final Set<String> dirtyControls = new LinkedHashSet<>();
   private final Set<String> dirtyOutputs = new LinkedHashSet<>();
   private CompoundTag data = new CompoundTag();
   private boolean dirtyData;
   private Runnable changeListener = () -> {};
   private static final StationState.Changes NO_CHANGES = new StationState.Changes(Set.of(), Set.of(), Set.of(), Set.of(), false, Set.of());

   public StationState(StationSchema schema) {
      this.schema = schema;

      for (StationSchema.SlotGroup group : schema.slotGroups().values()) {
         ItemStack[] stacks = new ItemStack[group.size()];
         Arrays.fill(stacks, ItemStack.EMPTY);
         this.slots.put(group.name(), stacks);
      }

      schema.controls().forEach((name, spec) -> this.controls.put(name, spec.initial()));
      schema.outputs().forEach(name -> this.outputs.put(name, ItemStack.EMPTY));
      schema.tanks().forEach((name, spec) -> this.tanks.put(name, spec.initial()));
   }

   public StationSchema schema() {
      return this.schema;
   }

   public ItemStack getItem(SlotRef ref) {
      ItemStack[] group = this.slots.get(ref.group());
      if (group != null && ref.index() < group.length) {
         SlotStorage storage = this.storages.get(ref.group());
         return storage != null ? storage.get(ref.index()) : group[ref.index()];
      } else {
         return ItemStack.EMPTY;
      }
   }

   public void setItem(SlotRef ref, ItemStack stack) {
      ItemStack[] group = this.slots.get(ref.group());
      if (group != null && ref.index() < group.length) {
         SlotStorage storage = this.storages.get(ref.group());
         if (storage != null) {
            storage.set(ref.index(), stack.isEmpty() ? ItemStack.EMPTY : stack);
            group[ref.index()] = stack.copy();
         } else {
            group[ref.index()] = stack.isEmpty() ? ItemStack.EMPTY : stack;
         }

         this.dirtySlots.add(ref);
         this.changeListener.run();
      } else {
         throw new IllegalArgumentException("No slot " + ref + " in this station");
      }
   }

   public void bindSlots(String group, SlotStorage storage) {
      ItemStack[] stacks = this.slots.get(group);
      if (stacks == null) {
         throw new IllegalArgumentException("No slot group " + group + " in this station");
      }

      if (storage.size() != stacks.length) {
         throw new IllegalArgumentException("Slot group " + group + " has " + stacks.length + " slots, its storage " + storage.size());
      }

      this.storages.put(group, storage);
      this.pollStorages();
   }

   public boolean isBound(String group) {
      return this.storages.containsKey(group);
   }

   public boolean storageAccepts(SlotRef ref, ItemStack stack) {
      SlotStorage storage = this.storages.get(ref.group());
      return storage == null || storage.mayPlace(ref.index(), stack);
   }

   public int storageLimit(SlotRef ref, ItemStack stack) {
      SlotStorage storage = this.storages.get(ref.group());
      return storage == null ? Integer.MAX_VALUE : storage.limit(ref.index(), stack);
   }

   @Internal
   public void pollStorages() {
      this.storages.forEach((name, storage) -> {
         ItemStack[] known = this.slots.get(name);

         for (int i = 0; i < known.length; i++) {
            ItemStack now = storage.get(i);
            if (!ItemStack.matches(known[i], now)) {
               known[i] = now.copy();
               this.dirtySlots.add(new SlotRef(name, i));
               this.changeListener.run();
            }
         }
      });
   }

   public ItemPose getPose(SlotRef ref) {
      return this.poses.get(ref);
   }

   public void setPose(SlotRef ref, ItemPose pose) {
      if (!this.schema.hasSlot(ref)) {
         throw new IllegalArgumentException("No slot " + ref + " in this station");
      }

      if (!Objects.equals(pose == null ? this.poses.remove(ref) : this.poses.put(ref, pose), pose)) {
         this.dirtyPoses.add(ref);
         this.changeListener.run();
      }
   }

   public ItemStack[] getItems(String group) {
      ItemStack[] stacks = this.slots.get(group);
      if (stacks == null) {
         throw new IllegalArgumentException("No slot group " + group + " in this station");
      } else {
         SlotStorage storage = this.storages.get(group);
         if (storage != null) {
            ItemStack[] current = new ItemStack[stacks.length];
            Arrays.setAll(current, storage::get);
            return current;
         } else {
            return (ItemStack[])stacks.clone();
         }
      }
   }

   public float getControl(String name) {
      Float value = this.controls.get(name);
      if (value == null) {
         throw new IllegalArgumentException("No control " + name + " in this station");
      } else {
         return value;
      }
   }

   public void setControl(String name, float value) {
      ControlSpec spec = this.schema.controls().get(name);
      if (spec == null) {
         throw new IllegalArgumentException("No control " + name + " in this station");
      }

      float sanitized = spec.sanitize(value);
      Float previous = this.controls.put(name, sanitized);
      if (previous == null || previous != sanitized) {
         this.dirtyControls.add(name);
         this.changeListener.run();
      }
   }

   public ItemStack getOutput(String name) {
      return this.outputs.getOrDefault(name, ItemStack.EMPTY);
   }

   public void setOutput(String name, ItemStack stack) {
      if (!this.outputs.containsKey(name)) {
         throw new IllegalArgumentException("No output " + name + " in this station");
      }

      if (!ItemStack.matches(this.outputs.get(name), stack)) {
         this.outputs.put(name, stack.isEmpty() ? ItemStack.EMPTY : stack);
         this.dirtyOutputs.add(name);
         this.changeListener.run();
      }
   }

   public TankContents getTank(String name) {
      TankContents contents = this.tanks.get(name);
      if (contents == null) {
         throw new IllegalArgumentException("No tank " + name + " in this station");
      } else {
         return contents;
      }
   }

   public void setTank(String name, TankContents contents) {
      TankSpec spec = this.schema.tanks().get(name);
      if (spec == null) {
         throw new IllegalArgumentException("No tank " + name + " in this station");
      }

      TankContents fitted = contents.amount() > spec.capacity() ? contents.take(spec.capacity()) : contents;
      if (!fitted.equals(this.tanks.put(name, fitted))) {
         this.dirtyTanks.add(name);
         this.changeListener.run();
      }
   }

   public CompoundTag data() {
      return this.data.copy();
   }

   public void setData(CompoundTag value) {
      if (!this.data.equals(value)) {
         this.data = value.copy();
         this.dirtyData = true;
         this.changeListener.run();
      }
   }

   public boolean isEmpty() {
      for (ItemStack[] group : this.slots.values()) {
         for (ItemStack stack : group) {
            if (!stack.isEmpty()) {
               return false;
            }
         }
      }

      return true;
   }

   public CompoundTag save(Provider registries) {
      CompoundTag tag = new CompoundTag();
      CompoundTag slotsTag = new CompoundTag();
      this.slots.forEach((name, stacks) -> {
         if (!this.storages.containsKey(name)) {
            ListTag list = new ListTag();

            for (int i = 0; i < stacks.length; i++) {
               if (!stacks[i].isEmpty()) {
                  CompoundTag entry = new CompoundTag();
                  entry.putInt("Slot", i);
                  list.add((Tag)ItemStack.CODEC.encode(stacks[i], registries.createSerializationContext(NbtOps.INSTANCE), entry).getOrThrow());
               }
            }

            slotsTag.put(name, list);
         }
      });
      tag.put("slots", slotsTag);
      CompoundTag controlsTag = new CompoundTag();
      this.controls.forEach(controlsTag::putFloat);
      tag.put("controls", controlsTag);
      CompoundTag tanksTag = new CompoundTag();
      this.tanks.forEach((name, contents) -> tanksTag.put(name, contents.save()));
      tag.put("tanks", tanksTag);
      tag.put("data", this.data.copy());
      if (!this.poses.isEmpty()) {
         ListTag posesTag = new ListTag();
         this.poses.forEach((ref, pose) -> {
            CompoundTag entry = pose.save();
            entry.putString("Group", ref.group());
            entry.putInt("Slot", ref.index());
            posesTag.add(entry);
         });
         tag.put("poses", posesTag);
      }

      return tag;
   }

   public void load(CompoundTag tag, Provider registries) {
      CompoundTag slotsTag = tag.getCompoundOrEmpty("slots");
      this.slots
         .forEach(
            (name, stacks) -> {
               if (!this.storages.containsKey(name)) {
                  Arrays.fill(stacks, ItemStack.EMPTY);
                  ListTag list = slotsTag.getListOrEmpty(name);

                  for (int ix = 0; ix < list.size(); ix++) {
                     CompoundTag entryx = list.getCompoundOrEmpty(ix);
                     int index = entryx.getIntOr("Slot", 0);
                     if (index >= 0 && index < stacks.length) {
                        if (entryx.get("Count") instanceof ByteTag && !entryx.contains("count")) {
                           entryx.putInt("count", entryx.getByteOr("Count", (byte)0));
                        }

                        stacks[index] = ItemStack.OPTIONAL_CODEC
                           .parse(registries.createSerializationContext(NbtOps.INSTANCE), entryx)
                           .result()
                           .orElse(ItemStack.EMPTY);
                     }
                  }
               }
            }
         );
      CompoundTag controlsTag = tag.getCompoundOrEmpty("controls");
      this.schema.controls().forEach((name, spec) -> this.controls.put(name, controlsTag.getFloat(name).map(spec::sanitize).orElseGet(spec::initial)));
      CompoundTag tanksTag = tag.getCompoundOrEmpty("tanks");
      this.schema.tanks().forEach((name, spec) -> this.tanks.put(name, tanksTag.getCompound(name).map(TankContents::load).orElseGet(spec::initial)));
      this.data = tag.getCompoundOrEmpty("data").copy();
      this.poses.clear();
      ListTag posesTag = tag.getListOrEmpty("poses");

      for (int i = 0; i < posesTag.size(); i++) {
         CompoundTag entry = posesTag.getCompoundOrEmpty(i);
         SlotRef ref = new SlotRef(entry.getStringOr("Group", ""), entry.getIntOr("Slot", 0));
         ItemPose pose = ItemPose.load(entry);
         if (pose != null && this.schema.hasSlot(ref)) {
            this.poses.put(ref, pose);
         }
      }

      this.markAllDirty();
      this.changeListener.run();
   }

   @Internal
   public void setChangeListener(Runnable listener) {
      this.changeListener = listener;
   }

   @Internal
   public boolean isDirty() {
      return !this.dirtySlots.isEmpty()
         || !this.dirtyPoses.isEmpty()
         || !this.dirtyControls.isEmpty()
         || !this.dirtyOutputs.isEmpty()
         || !this.dirtyTanks.isEmpty()
         || this.dirtyData;
   }

   @Internal
   public void markAllDirty() {
      this.slots.forEach((name, stacks) -> {
         for (int i = 0; i < stacks.length; i++) {
            this.dirtySlots.add(new SlotRef(name, i));
         }
      });
      this.dirtyPoses.addAll(this.poses.keySet());
      this.dirtyControls.addAll(this.controls.keySet());
      this.dirtyOutputs.addAll(this.outputs.keySet());
      this.dirtyTanks.addAll(this.tanks.keySet());
      this.dirtyData = true;
   }

   @Internal
   public void writeChanges(RegistryFriendlyByteBuf buf, boolean full) {
      if (full) {
         this.markAllDirty();
      }

      buf.writeVarInt(this.dirtySlots.size());

      for (SlotRef ref : this.dirtySlots) {
         buf.writeUtf(ref.group());
         buf.writeVarInt(ref.index());
         ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, this.getItem(ref));
      }

      buf.writeVarInt(this.dirtyPoses.size());

      for (SlotRef ref : this.dirtyPoses) {
         ItemPose pose = this.poses.get(ref);
         buf.writeUtf(ref.group());
         buf.writeVarInt(ref.index());
         buf.writeBoolean(pose != null);
         if (pose != null) {
            pose.write(buf);
         }
      }

      buf.writeVarInt(this.dirtyControls.size());

      for (String name : this.dirtyControls) {
         buf.writeUtf(name);
         buf.writeFloat(this.controls.get(name));
      }

      buf.writeVarInt(this.dirtyOutputs.size());

      for (String name : this.dirtyOutputs) {
         buf.writeUtf(name);
         ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, this.outputs.get(name));
      }

      buf.writeVarInt(this.dirtyTanks.size());

      for (String name : this.dirtyTanks) {
         buf.writeUtf(name);
         this.tanks.get(name).write(buf);
      }

      buf.writeBoolean(this.dirtyData);
      if (this.dirtyData) {
         buf.writeNbt(this.data);
      }

      this.clearChanges();
   }

   @Internal
   public void readChanges(RegistryFriendlyByteBuf buf) {
      int slotCount = buf.readVarInt();

      for (int i = 0; i < slotCount; i++) {
         SlotRef ref = new SlotRef(buf.readUtf(), buf.readVarInt());
         ItemStack stack = (ItemStack)ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
         ItemStack[] group = this.slots.get(ref.group());
         if (group != null && ref.index() < group.length) {
            group[ref.index()] = stack;
            SlotStorage storage = this.storages.get(ref.group());
            if (storage != null) {
               storage.set(ref.index(), stack.copy());
            }

            this.dirtySlots.add(ref);
         }
      }

      int poseCount = buf.readVarInt();

      for (int i = 0; i < poseCount; i++) {
         SlotRef ref = new SlotRef(buf.readUtf(), buf.readVarInt());
         ItemPose pose = buf.readBoolean() ? ItemPose.read(buf) : null;
         if (this.schema.hasSlot(ref)) {
            if (pose == null) {
               this.poses.remove(ref);
            } else {
               this.poses.put(ref, pose);
            }

            this.dirtyPoses.add(ref);
         }
      }

      int controlCount = buf.readVarInt();

      for (int i = 0; i < controlCount; i++) {
         String name = buf.readUtf();
         float value = buf.readFloat();
         if (this.controls.containsKey(name)) {
            this.controls.put(name, value);
            this.dirtyControls.add(name);
         }
      }

      int outputCount = buf.readVarInt();

      for (int i = 0; i < outputCount; i++) {
         String name = buf.readUtf();
         ItemStack stack = (ItemStack)ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
         if (this.outputs.containsKey(name)) {
            this.outputs.put(name, stack);
            this.dirtyOutputs.add(name);
         }
      }

      int tankCount = buf.readVarInt();

      for (int i = 0; i < tankCount; i++) {
         String name = buf.readUtf();
         TankContents contents = TankContents.read(buf);
         if (this.tanks.containsKey(name)) {
            this.tanks.put(name, contents);
            this.dirtyTanks.add(name);
         }
      }

      if (buf.readBoolean()) {
         CompoundTag received = buf.readNbt();
         this.data = received == null ? new CompoundTag() : received;
         this.dirtyData = true;
      }

      this.changeListener.run();
   }

   @Internal
   public StationState.Changes takeChanges() {
      if (this.dirtySlots.isEmpty()
         && this.dirtyControls.isEmpty()
         && this.dirtyOutputs.isEmpty()
         && this.dirtyTanks.isEmpty()
         && !this.dirtyData
         && this.dirtyPoses.isEmpty()) {
         return NO_CHANGES;
      }

      StationState.Changes changes = new StationState.Changes(
         Set.copyOf(this.dirtySlots),
         Set.copyOf(this.dirtyControls),
         Set.copyOf(this.dirtyOutputs),
         Set.copyOf(this.dirtyTanks),
         this.dirtyData,
         Set.copyOf(this.dirtyPoses)
      );
      this.clearChanges();
      return changes;
   }

   @Internal
   public void copyFrom(StationState other) {
      other.slots.forEach((name, stacks) -> {
         ItemStack[] own = this.slots.get(name);

         for (int i = 0; i < stacks.length; i++) {
            own[i] = stacks[i].copy();
         }
      });
      this.controls.putAll(other.controls);
      other.outputs.forEach((name, stack) -> this.outputs.put(name, stack.copy()));
      this.tanks.putAll(other.tanks);
      this.data = other.data.copy();
      this.poses.clear();
      this.poses.putAll(other.poses);
      this.markAllDirty();
      this.changeListener.run();
   }

   private void clearChanges() {
      this.dirtySlots.clear();
      this.dirtyPoses.clear();
      this.dirtyControls.clear();
      this.dirtyOutputs.clear();
      this.dirtyTanks.clear();
      this.dirtyData = false;
   }

   public record Changes(Set<SlotRef> slots, Set<String> controls, Set<String> outputs, Set<String> tanks, boolean data, Set<SlotRef> poses) {
      public boolean isEmpty() {
         return this.slots.isEmpty() && this.controls.isEmpty() && this.outputs.isEmpty() && this.tanks.isEmpty() && !this.data && this.poses.isEmpty();
      }
   }
}
