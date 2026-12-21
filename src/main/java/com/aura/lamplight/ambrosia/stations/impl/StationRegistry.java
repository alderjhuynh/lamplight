package com.aura.lamplight.ambrosia.stations.impl;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.station.StationTags;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class StationRegistry {
   private static final Map<Identifier, StationType> BY_ID = new ConcurrentHashMap<>();
   private static final Map<Block, List<StationType>> BY_BLOCK = new ConcurrentHashMap<>();
   private static final List<StationType> BY_TAG = new CopyOnWriteArrayList<>();
   private static final List<StationType> HELD = new CopyOnWriteArrayList<>();
   private static final List<StationType> ENTITY = new CopyOnWriteArrayList<>();

   private StationRegistry() {
   }

   public static StationType register(StationType type) {
      StationType previous = BY_ID.putIfAbsent(type.id(), type);
      if (previous != null) {
         throw new IllegalStateException("Station " + type.id() + " is registered twice");
      }

      type.blocks().forEach(block -> BY_BLOCK.computeIfAbsent(block, key -> new CopyOnWriteArrayList<>()).add(type));
      if (type.isHeld()) {
         HELD.add(type);
      } else if (type.isEntity()) {
         ENTITY.add(type);
      } else if (!type.tags().isEmpty() || type.hasLateBlocks()) {
         BY_TAG.add(type);
      }

      StationsMod.LOGGER.debug("Registered station {}", type.id());
      return type;
   }

   public static Optional<StationType> byId(Identifier id) {
      return Optional.ofNullable(BY_ID.get(id));
   }

   public static Optional<StationType> find(BlockState state) {
      List<StationType> direct = BY_BLOCK.get(state.getBlock());
      if (direct != null) {
         for (StationType type : direct) {
            if (type.matches(state)) {
               return Optional.of(type);
            }
         }
      }

      for (StationType type : BY_TAG) {
         if (type.matches(state)) {
            return Optional.of(type);
         }
      }

      return Optional.empty();
   }

   public static Optional<StationType> findHeld(ItemStack stack) {
      if (stack.isEmpty()) {
         return Optional.empty();
      }

      for (StationType type : HELD) {
         if (type.matchesHeld(stack)) {
            return Optional.of(type);
         }
      }

      return Optional.empty();
   }

   public static boolean hasHeld() {
      return !HELD.isEmpty();
   }

   public static Optional<StationType> findEntity(Player player, Entity entity, BiConsumer<StationType, RuntimeException> failed) {
      return findEntity(player, entity, false, failed);
   }

   public static Optional<StationType> findMount(Player player, Entity entity, BiConsumer<StationType, RuntimeException> failed) {
      return findEntity(player, entity, true, failed);
   }

   public static boolean hasMount(Entity entity) {
      for (StationType type : ENTITY) {
         try {
            if (type.menuBinding() != null && type.menuBinding().acceptsMount() && type.matchesEntity(entity)) {
               return true;
            }
         } catch (RuntimeException var4) {
         }
      }

      return false;
   }

   private static Optional<StationType> findEntity(Player player, Entity entity, boolean mount, BiConsumer<StationType, RuntimeException> failed) {
      if (!mount && StationTags.keepsStationsClosed(player)) {
         return Optional.empty();
      }

      for (StationType type : ENTITY) {
         boolean takesMount = type.menuBinding() != null && type.menuBinding().acceptsMount();
         if (takesMount == mount) {
            try {
               if (type.matchesEntity(entity) && type.entityOpenCondition().test(player, entity)) {
                  return Optional.of(type);
               }
            } catch (RuntimeException e) {
               failed.accept(type, e);
            }
         }
      }

      return Optional.empty();
   }

   public static List<StationType> entityStations() {
      return Collections.unmodifiableList(ENTITY);
   }

   public static boolean hasEntity() {
      return !ENTITY.isEmpty();
   }

   public static boolean isEmpty() {
      return BY_ID.isEmpty();
   }

   public static Collection<StationType> all() {
      return BY_ID.values();
   }
}
