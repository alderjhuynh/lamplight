package com.aura.lamplight.ambrosia.stations.impl.server;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.state.EntityStations;
import com.aura.lamplight.ambrosia.stations.api.state.HeldStations;
import com.aura.lamplight.ambrosia.stations.api.state.StationHost;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.state.TankSpec;
import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.stations.api.station.StationLogic;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.EntityData;
import com.aura.lamplight.ambrosia.stations.impl.EntityFrame;
import com.aura.lamplight.ambrosia.stations.impl.HeldFrame;
import com.aura.lamplight.ambrosia.stations.impl.HeldSlotStorage;
import com.aura.lamplight.ambrosia.stations.impl.Listeners;
import com.aura.lamplight.ambrosia.stations.impl.SubLevels;
import com.aura.lamplight.ambrosia.stations.impl.action.ActionHandler;
import com.aura.lamplight.ambrosia.stations.impl.network.BodyState;
import com.aura.lamplight.ambrosia.stations.impl.network.StationsNetwork;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.impl.network.Presence;
import com.aura.lamplight.ambrosia.stations.platform.Platform;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class ActiveStation implements StationContext {
   static final double WATCH_RANGE = 32.0;
   private static final int WATCH_REFRESH_TICKS = 10;
   private final StationType type;
   private final ServerLevel level;
   private final BlockPos pos;
   private final Direction facing;
   private final StationState state;
   private final boolean hosted;
   private final StationLogic logic;
   private final List<ServerPlayer> users = new ArrayList<>();
   private final Set<UUID> subscribers = new HashSet<>();
   private final List<ServerPlayer> watchers = new ArrayList<>();
   private final Map<UUID, String> seats = new HashMap<>();
   private final Map<UUID, SeatMount> mounts = new HashMap<>();
   private final Map<UUID, BodyState> bodies = new HashMap<>();
   private int age;
   private final HeldFrame held;
   private final ItemStack heldStack;
   private final Vec3 heldEyes;
   private CompoundTag heldSaved;
   static final double HELD_DRIFT = 1.5;
   private final EntityFrame entityFrame;
   private final Entity entity;
   private CompoundTag entitySaved;

   ActiveStation(StationType type, ServerLevel level, BlockPos pos, Direction facing) {
      this(type, level, pos, facing, null, null, null, null);
   }

   ActiveStation(StationType type, ServerLevel level, BlockPos pos, EntityFrame frame, Entity entity) {
      this(type, level, pos, frame.facing(), null, null, frame, entity);
   }

   ActiveStation(StationType type, ServerLevel level, BlockPos pos, HeldFrame frame, ServerPlayer holder) {
      this(type, level, pos, frame.facing(), frame, holder, null, null);
   }

   private ActiveStation(
      StationType type, ServerLevel level, BlockPos pos, Direction facing, HeldFrame frame, ServerPlayer holder, EntityFrame entityFrame, Entity entity
   ) {
      this.type = type;
      this.level = level;
      this.pos = pos.immutable();
      this.facing = facing;
      this.held = frame;
      this.heldStack = holder != null ? holder.getItemInHand(frame.hand()) : null;
      this.heldEyes = holder != null ? holder.getEyePosition() : null;
      this.entityFrame = entityFrame;
      this.entity = entity;
      StationState hostState = null;
      if ((entity != null ? entity : (this.held == null ? level.getBlockEntity(pos) : null)) instanceof StationHost stationHost) {
         hostState = stationHost.stationState();
         if (hostState.schema() != type.schema()) {
            StationsMod.LOGGER
               .warn("{} keeps a state of another schema than station {}; using a temporary one", entity != null ? entity : "Block entity at " + pos, type.id());
            hostState = null;
         }
      }

      this.hosted = hostState != null;
      this.state = this.hosted ? hostState : new StationState(type.schema());
      if (this.heldStack != null) {
         HeldStations.load(this.heldStack, this.state, level.registryAccess());
         HeldSlotStorage.bind(type, this.state, () -> this.heldStack);
         this.heldSaved = this.state.save(level.registryAccess());
      }

      if (entity != null && !this.hosted) {
         EntityStations.load(entity, type, this.state);
         this.entitySaved = this.state.save(level.registryAccess());
      }

      this.logic = Listeners.wrap(type.id(), type.logic().create(this));
      if (!this.hosted && this.held == null && entity == null && this.keepsLooseItems()) {
         StationsMod.LOGGER
            .warn("Station {} keeps items but the block entity at {} is not a StationHost and no storage is bound: they are lost on close", type.id(), pos);
      }
   }

   private boolean keepsLooseItems() {
      return this.type.schema().slotGroups().values().stream().anyMatch(group -> !group.rules().returnOnClose() && !this.state.isBound(group.name()))
         || this.type.schema().tanks().values().stream().anyMatch(TankSpec::keep);
   }

   @Override
   public StationType type() {
      return this.type;
   }

   @Override
   public Level level() {
      return this.level;
   }

   ServerLevel serverLevel() {
      return this.level;
   }

   @Override
   public BlockPos pos() {
      return this.pos;
   }

   @Override
   public BlockState blockState() {
      return this.level.getBlockState(this.pos);
   }

   @Override
   public Direction facing() {
      return this.facing;
   }

   @Override
   public StationState state() {
      return this.state;
   }

   @Override
   public Optional<InteractionHand> heldHand() {
      return this.held == null ? Optional.empty() : Optional.of(this.held.hand());
   }

   @Override
   public ItemStack heldStack() {
      return this.heldStack == null ? ItemStack.EMPTY : this.heldStack;
   }

   HeldFrame heldFrame() {
      return this.held;
   }

   int lockedSlot(Player player) {
      return this.held == null ? -1 : HeldFrame.inventorySlot(player, this.held.hand());
   }

   @Override
   public Optional<Entity> entity() {
      return Optional.ofNullable(this.entity);
   }

   EntityFrame entityFrame() {
      return this.entityFrame;
   }

   private void saveEntity() {
      if (this.entity != null && !this.hosted) {
         CompoundTag saved = this.state.save(this.level.registryAccess());
         if (!saved.equals(this.entitySaved)) {
            this.entitySaved = saved;
            EntityStations.save(this.entity, this.type, this.state);
         }
      }
   }

   private void holdEntity(Player worker) {
      if (this.entity instanceof Mob && this.type.holdsEntityStill()) {
         EntityData.of(this.entity).stations$setHoldYaw(this.entityFrame.yaw() - 180.0F);
         EntityData.of(this.entity).stations$setWorker(worker);
      }
   }

   private void saveHeld() {
      if (this.heldStack != null) {
         CompoundTag saved = this.state.save(this.level.registryAccess());
         if (!saved.equals(this.heldSaved)) {
            this.heldSaved = saved;
            CustomData.update(DataComponents.CUSTOM_DATA, this.heldStack, tag -> tag.put("lamplight:station", saved.copy()));
         }
      }
   }

   private void sendPlace(ServerPlayer player) {
      if (this.held != null) {
         Platform.INSTANCE.send(player, new Packets.HeldPlace(this.pos, this.type.id(), this.held));
      }

      if (this.entityFrame != null) {
         Platform.INSTANCE.send(player, new Packets.EntityPlace(this.pos, this.type.id(), this.entityFrame));
      }
   }

   @Override
   public Collection<ServerPlayer> users() {
      return Collections.unmodifiableList(this.users);
   }

   @Override
   public Optional<String> seatOf(Player player) {
      return Optional.ofNullable(this.seats.get(player.getUUID()));
   }

   StationLogic logic() {
      return this.logic;
   }

   private void takeSeat(ServerPlayer player) {
      this.type.nearestSeat(this.pos, this.facing, player.position(), seat -> !this.seats.containsValue(seat.id())).ifPresent(seat -> {
         this.seats.put(player.getUUID(), seat.id());
         if (seat.sit()) {
            SeatMount mount = SeatMount.sit(this.level, player, seat.worldPosition(this.pos, this.facing));
            if (mount != null) {
               this.mounts.put(player.getUUID(), mount);
            }
         }
      });
   }

   private void leaveSeat(ServerPlayer player) {
      this.seats.remove(player.getUUID());
      SeatMount mount = this.mounts.remove(player.getUUID());
      if (mount != null) {
         mount.leave(player);
      }
   }

   boolean isEmpty() {
      return this.users.isEmpty();
   }

   @Override
   public void effect(Identifier effect, String node, CompoundTag data) {
      Packets.Effect packet = new Packets.Effect(this.pos, effect, node == null ? "" : node, data);
      this.forEachRecipient(player -> Platform.INSTANCE.send(player, packet));
      Listeners.effect(this.logic, this, effect, node != null && !node.isEmpty() ? node : null, data);
   }

   void relayEffect(ServerPlayer from, Identifier effect, String node, CompoundTag data) {
      Packets.Effect packet = new Packets.Effect(this.pos, effect, node == null ? "" : node, data);
      this.forEachRecipient(player -> {
         if (player != from) {
            Platform.INSTANCE.send(player, packet);
         }
      });
      Listeners.effect(this.logic, this, effect, node != null && !node.isEmpty() ? node : null, data);
   }

   void addUser(ServerPlayer player) {
      boolean first = this.users.isEmpty();
      this.users.add(player);
      if (first) {
         this.holdEntity(player);
      }

      this.takeSeat(player);
      if (first) {
         this.logic.updateOutputs(this);
      }

      this.logic.onOpen(this, player);
      this.subscribers.add(player.getUUID());
      this.flush();
      byte[] full = this.encodeState(player, true);
      this.sendPlace(player);
      Platform.INSTANCE.send(player, new Packets.Opened(this.pos, this.type.id(), this.facing, full, this.seats.getOrDefault(player.getUUID(), "")));
      this.sendBodies(player);
      this.refreshWatchers();
   }

   boolean removeUser(ServerPlayer player, boolean notify) {
      if (!this.users.remove(player)) {
         return this.users.isEmpty();
      }

      this.relayPresence(player, Presence.NONE);
      if (this.bodies.containsKey(player.getUUID())) {
         this.relayBody(player, BodyState.NONE);
      }

      this.logic.onClose(this, player);
      this.leaveSeat(player);
      ActionHandler.returnItems(this, this.logic, player, this.users.isEmpty());
      player.inventoryMenu.broadcastChanges();
      this.flush();
      if (this.held != null) {
         this.saveHeld();
         player.inventoryMenu.broadcastChanges();
      }

      this.saveEntity();
      if (this.entity != null) {
         this.holdEntity(this.users.isEmpty() ? null : (Player)this.users.get(0));
      }

      if (notify && Platform.INSTANCE.hasChannel(player)) {
         Platform.INSTANCE.send(player, new Packets.Closed(this.pos));
      }

      return this.users.isEmpty();
   }

   void end() {
      Packets.Closed closed = new Packets.Closed(this.pos);

      for (ServerPlayer watcher : this.watchers) {
         if (!this.users.contains(watcher)) {
            Platform.INSTANCE.send(watcher, closed);
         }
      }

      this.subscribers.clear();
      this.watchers.clear();
      this.holdEntity(null);
   }

   void tick() {
      this.age++;
      this.logic.tick(this);
      if (this.age % 10 == 0) {
         this.refreshWatchers();
      }

      this.flush();
   }

   void flush() {
      this.state.pollStorages();
      boolean dirty = this.state.isDirty();
      if (dirty) {
         List<ServerPlayer> subscribed = new ArrayList<>();
         this.forEachRecipient(playerx -> {
            if (this.subscribers.contains(playerx.getUUID())) {
               subscribed.add(playerx);
            }
         });
         if (subscribed.isEmpty()) {
            this.state.takeChanges();
         } else {
            Packets.StateSync packet = new Packets.StateSync(this.pos, this.type.id(), this.facing, false, this.encodeState(subscribed.get(0), false));

            for (ServerPlayer player : subscribed) {
               Platform.INSTANCE.send(player, packet);
            }
         }

         this.saveHeld();
         this.saveEntity();
         if (this.hosted && this.entity == null) {
            BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
            if (blockEntity != null) {
               blockEntity.setChanged();
               BlockState blockState = blockEntity.getBlockState();
               this.level.sendBlockUpdated(this.pos, blockState, blockState, 2);
            }
         }
      }

      List<ServerPlayer> newcomers = new ArrayList<>();
      this.forEachRecipient(playerx -> {
         if (!this.subscribers.contains(playerx.getUUID())) {
            newcomers.add(playerx);
         }
      });
      if (!newcomers.isEmpty()) {
         Packets.StateSync packet = new Packets.StateSync(this.pos, this.type.id(), this.facing, true, this.encodeState(newcomers.get(0), true));

         for (ServerPlayer player : newcomers) {
            this.subscribers.add(player.getUUID());
            this.sendPlace(player);
            Platform.INSTANCE.send(player, packet);
            this.sendBodies(player);
         }
      }
   }

   private byte[] encodeState(ServerPlayer player, boolean full) {
      return Platform.INSTANCE.encodeFor(player, () -> StationsNetwork.toBytes(this.level.registryAccess(), buf -> this.state.writeChanges(buf, full)));
   }

   void relayPresence(ServerPlayer from, Presence presence) {
      Packets.PresenceRelay packet = new Packets.PresenceRelay(this.pos, from.getUUID(), presence);
      this.forEachRecipient(player -> {
         if (player != from) {
            Platform.INSTANCE.send(player, packet);
         }
      });
   }

   void relayBody(ServerPlayer from, BodyState body) {
      if (body.active()) {
         this.bodies.put(from.getUUID(), body);
      } else {
         this.bodies.remove(from.getUUID());
      }

      StationManager manager = StationManager.get(this.level.getServer());
      Packets.BodyRelay packet = new Packets.BodyRelay(this.pos, from.getUUID(), body);
      this.forEachRecipient(player -> {
         if (player != from && manager.hasFeature(player, 1)) {
            Platform.INSTANCE.send(player, manager.forViewer(player, packet));
         }
      });
   }

   private void sendBodies(ServerPlayer to) {
      if (!this.bodies.isEmpty() && StationManager.get(this.level.getServer()).hasFeature(to, 1)) {
         this.bodies.forEach((user, body) -> {
            if (!user.equals(to.getUUID())) {
               Platform.INSTANCE.send(to, StationManager.get(this.level.getServer()).forViewer(to, new Packets.BodyRelay(this.pos, user, body)));
            }
         });
      }
   }

   Map<UUID, BodyState> bodies() {
      return Collections.unmodifiableMap(this.bodies);
   }

   boolean canStay(ServerPlayer player) {
      if (this.type.leavesWhenHurt() && player.invulnerableTime > 10) {
         return false;
      }

      if (this.entity != null) {
         double reach = this.type.reach() + 1.5;
         return player.isAlive()
            && !player.hasDisconnected()
            && player.level() == this.level
            && !player.isSpectator()
            && this.entity.level() == this.level
            && this.entityFrame.holds(this.entity, this.pos, this.type.followsEntity())
            && this.type.matchesEntity(this.entity)
            && player.getEyePosition().distanceToSqr(this.entity.getBoundingBox().getCenter()) <= reach * reach;
      }

      if (this.held != null) {
         return player.isAlive()
            && !player.hasDisconnected()
            && player.level() == this.level
            && !player.isSpectator()
            && player.getItemInHand(this.held.hand()) == this.heldStack
            && !this.heldStack.isEmpty()
            && player.getEyePosition().distanceToSqr(this.heldEyes) <= 2.25;
      }

      double reach = this.type.reach() + 1.5;
      return player.isAlive()
         && !player.hasDisconnected()
         && player.level() == this.level
         && !player.isSpectator()
         && SubLevels.distanceSqr(this.level, this.pos, player.getEyePosition()) <= reach * reach
         && this.type.matches(this.level.getBlockState(this.pos));
   }

   List<ServerPlayer> invalidUsers() {
      List<ServerPlayer> invalid = new ArrayList<>();

      for (ServerPlayer player : this.users) {
         if (!this.canStay(player)) {
            invalid.add(player);
         }
      }

      return invalid;
   }

   private void refreshWatchers() {
      this.watchers.clear();
      double rangeSq = 1024.0;
      Vec3 center = SubLevels.center(this.level, this.pos, false);

      for (ServerPlayer player : this.level.players()) {
         if (!this.users.contains(player)
            && player.distanceToSqr(center) <= rangeSq
            && Platform.INSTANCE.hasChannel(player)
            && (this.entity == null || StationManager.get(this.level.getServer()).hasFeature(player, 16))) {
            this.watchers.add(player);
         }
      }

      this.subscribers.removeIf(uuid -> {
         boolean gone = this.users.stream().noneMatch(p -> p.getUUID().equals(uuid)) && this.watchers.stream().noneMatch(p -> p.getUUID().equals(uuid));
         if (gone) {
            this.forgetBodies(uuid);
         }

         return gone;
      });
   }

   private void forgetBodies(UUID watcher) {
      if (!this.bodies.isEmpty()) {
         ServerPlayer player = this.level.getServer().getPlayerList().getPlayer(watcher);
         if (player != null && !player.hasDisconnected() && StationManager.get(this.level.getServer()).hasFeature(player, 1)) {
            for (UUID user : this.bodies.keySet()) {
               Platform.INSTANCE.send(player, new Packets.BodyRelay(this.pos, user, BodyState.NONE));
            }
         }
      }
   }

   private void forEachRecipient(Consumer<ServerPlayer> action) {
      for (ServerPlayer user : this.users) {
         action.accept(user);
      }

      for (ServerPlayer watcher : this.watchers) {
         if (!this.users.contains(watcher) && !watcher.hasDisconnected()) {
            action.accept(watcher);
         }
      }
   }

   @Override
   public String toString() {
      return "ActiveStation[" + this.type.id() + " at " + this.pos + ", " + this.users.size() + " users]";
   }

   static boolean isUser(ActiveStation station, Player player) {
      return station.users.contains(player);
   }
}
