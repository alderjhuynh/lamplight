package com.aura.lamplight.ambrosia.stations.api;

import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.stations.api.station.StationListener;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.Listeners;
import com.aura.lamplight.ambrosia.stations.impl.StationRegistry;
import com.aura.lamplight.ambrosia.stations.impl.server.StationManager;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.ApiStatus.Experimental;

public final class Stations {
   public static final String MOD_ID = "lamplight";

   private Stations() {
   }

   public static StationType.Builder station(Identifier id) {
      return StationType.builder(id);
   }

   public static StationType register(StationType type) {
      return StationRegistry.register(type);
   }

   public static Optional<StationType> stationType(Identifier id) {
      return StationRegistry.byId(id);
   }

   public static Optional<StationType> stationFor(BlockState state) {
      return StationRegistry.find(state);
   }

   public static boolean open(ServerPlayer player, BlockPos pos) {
      return StationManager.get(player.level().getServer()).open(player, pos);
   }

   public static boolean openHeld(ServerPlayer player, InteractionHand hand) {
      return StationManager.get(player.level().getServer()).offerHeld(player, hand);
   }

   public static boolean openEntity(ServerPlayer player, Entity entity, Identifier type) {
      return StationManager.get(player.level().getServer()).offerEntity(player, entity, type);
   }

   public static Optional<StationContext> activeStation(Entity entity) {
      return entity.level() instanceof ServerLevel level ? StationManager.get(level.getServer()).active(entity) : Optional.empty();
   }

   public static void close(ServerPlayer player) {
      StationManager.get(player.level().getServer()).close(player, true);
   }

   @Experimental
   public static void addListener(Identifier station, StationListener listener) {
      Listeners.add(Objects.requireNonNull(station, "station"), listener);
   }

   @Experimental
   public static void addListener(StationListener listener) {
      Listeners.add(listener);
   }

   public static Optional<StationContext> activeStation(ServerLevel level, BlockPos pos) {
      return StationManager.get(level.getServer()).active(level, pos);
   }
}
