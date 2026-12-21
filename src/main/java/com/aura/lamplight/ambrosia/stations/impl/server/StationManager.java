package com.aura.lamplight.ambrosia.stations.impl.server;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.state.TankSpec;
import com.aura.lamplight.ambrosia.stations.api.station.Authority;
import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.stations.api.station.StationTags;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.EntityData;
import com.aura.lamplight.ambrosia.stations.impl.EntityFrame;
import com.aura.lamplight.ambrosia.stations.impl.HeldFrame;
import com.aura.lamplight.ambrosia.stations.impl.StationRegistry;
import com.aura.lamplight.ambrosia.stations.impl.SubLevels;
import com.aura.lamplight.ambrosia.stations.impl.action.ActionHandler;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.network.BodyState;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.impl.network.Presence;
import com.aura.lamplight.ambrosia.stations.platform.Platform;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.joml.Vector3f;

public final class StationManager {
   private static final int ACTION_BUDGET_PER_SECOND = 40;
   private static final int EFFECT_BUDGET_PER_SECOND = 10;
   private static final int PRESENCE_BUDGET_PER_SECOND = 25;
   private static final int BODY_BUDGET_PER_SECOND = 20;
   private static final double OWN_BODY_RANGE = 8.0;
   private static final int OWN_BODY_WATCH_TICKS = 10;
   private static StationManager instance;
   private final MinecraftServer server;
   private final Map<StationManager.Key, ActiveStation> stations = new HashMap<>();
   private final Map<UUID, List<ActiveStation>> byPlayer = new HashMap<>();
   private final Map<UUID, StationManager.RateLimit> actionLimits = new HashMap<>();
   private final Map<UUID, StationManager.RateLimit> effectLimits = new HashMap<>();
   private final Map<UUID, StationManager.RateLimit> presenceLimits = new HashMap<>();
   private final Map<UUID, StationManager.RateLimit> bodyLimits = new HashMap<>();
   private final Map<UUID, StationManager.OwnBody> ownBodies = new HashMap<>();
   private final Map<UUID, Integer> features = new HashMap<>();
   private final Map<UUID, StationManager.PourBudget> pourBudgets = new HashMap<>();
   private final Map<UUID, StationManager.Offer> offers = new HashMap<>();
   private final Map<UUID, StationManager.EntityOffer> entityOffers = new HashMap<>();
   private final Map<UUID, ActiveStation> byEntity = new HashMap<>();
   private final Map<UUID, StationManager.ClientHold> clientHolds = new HashMap<>();
   private static final int OFFER_TICKS = 100;
   private static final double CUE_FROM = 16.0;
   private static final double CUE_TO = 64.0;
   private static final double ENTITY_KEY_REACH = 2.5;
   private static final double DROP_WITHIN = 10.0;

   private StationManager(MinecraftServer server) {
      this.server = server;
   }

   public static synchronized StationManager get(MinecraftServer server) {
      if (instance == null || instance.server != server) {
         instance = new StationManager(server);
      }

      return instance;
   }

   public static synchronized void onServerStopped(MinecraftServer server) {
      if (instance != null && instance.server == server) {
         instance = null;
      }
   }

   public Optional<StationContext> active(ServerLevel level, BlockPos pos) {
      return Optional.ofNullable(this.stations.get(new StationManager.Key(level.dimension(), pos)));
   }

   public Optional<StationContext> active(Entity entity) {
      ActiveStation station = this.byEntity.get(entity.getUUID());
      return station != null && station.level() == entity.level() ? Optional.of(station) : Optional.empty();
   }

   public void handle(ServerPlayer player, Packets.ClientPacket packet) {
      if (packet instanceof Packets.Open open) {
         if (!this.open(player, open.pos())) {
            Platform.INSTANCE.send(player, new Packets.Denied(open.pos()));
         }
      } else if (packet instanceof Packets.OpenHeld open) {
         if (!this.openHeld(player, open.frame().hand(), open.pos(), open.frame())) {
            Platform.INSTANCE.send(player, new Packets.Denied(open.pos()));
         }
      } else if (packet instanceof Packets.OpenEntity open) {
         if (!this.openEntity(player, open.type(), open.entity(), open.pos())) {
            Platform.INSTANCE.send(player, new Packets.Denied(open.pos()));
         }
      } else if (packet instanceof Packets.Close) {
         this.close(player, false);
      } else if (packet instanceof Packets.Join join) {
         if (!Platform.INSTANCE.hasChannel(player) || !this.openAt(player, join.pos(), true)) {
            Platform.INSTANCE.send(player, new Packets.Denied(join.pos()));
         }
      } else if (packet instanceof Packets.Leave leave) {
         this.leave(player, leave.pos(), false);
      } else if (packet instanceof Packets.Action action) {
         this.handleAction(player, action);
      } else if (packet instanceof Packets.PresenceUpdate update) {
         this.handlePresence(player, update);
      } else if (packet instanceof Packets.Hello hello) {
         this.features.put(player.getUUID(), hello.features());
      } else if (packet instanceof Packets.BodyUpdate update) {
         this.handleBody(player, update);
      } else if (packet instanceof Packets.DropAt drop) {
         this.dropAt(player, drop);
      } else if (packet instanceof Packets.HoldEntity hold) {
         this.holdForClient(player, hold);
      } else if (packet instanceof Packets.EntityCue cue) {
         this.relayCue(player, cue);
      }
   }

   public boolean hasFeature(ServerPlayer player, int feature) {
      return (this.features.getOrDefault(player.getUUID(), 0) & feature) != 0;
   }

   public Packets.BodyRelay forViewer(ServerPlayer viewer, Packets.BodyRelay packet) {
      return packet.body().hands().any() && !this.hasFeature(viewer, 4)
         ? new Packets.BodyRelay(packet.pos(), packet.player(), packet.facing(), packet.turn(), packet.body().withHands(BodyState.Hands.NONE))
         : packet;
   }

   public boolean open(ServerPlayer player, BlockPos pos) {
      return Platform.INSTANCE.hasChannel(player) && this.openWithoutChannelCheck(player, pos);
   }

   @Internal
   public boolean openWithoutChannelCheck(ServerPlayer player, BlockPos pos) {
      return this.openAt(player, pos, false);
   }

   @Internal
   public boolean openAt(ServerPlayer player, BlockPos pos, boolean keep) {
      try {
         return this.openAtUnguarded(player, pos, keep);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Opening the station at {} for {} failed", new Object[]{pos, player.getScoreboardName(), e});

         try {
            this.leave(player, pos, false);
         } catch (RuntimeException var6) {
         }

         return false;
      }
   }

   private boolean openAtUnguarded(ServerPlayer player, BlockPos pos, boolean keep) {
      ServerLevel level = player.level();
      if (level.isLoaded(pos) && !player.isSpectator()) {
         BlockState blockState = level.getBlockState(pos);
         StationType type = StationRegistry.find(blockState).orElse(null);
         if (type != null
            && type.authority() == Authority.SERVER
            && !StationTags.keepsStationsClosed(player)
            && !StationTags.lightsBlock(player, blockState)
            && type.openCondition().test(player, pos, blockState)
            && type.anchor().resolve(level, pos, blockState).equals(pos)) {
            double reach = type.reach();
            if (SubLevels.distanceSqr(level, pos, player.getEyePosition()) > reach * reach) {
               return false;
            }

            StationManager.Key key = new StationManager.Key(level.dimension(), pos.immutable());
            ActiveStation station = this.stations.get(key);
            if (station != null && this.mine(player.getUUID()).contains(station)) {
               return true;
            }

            if (level.mayInteract(player, pos) && Platform.INSTANCE.mayUseBlock(player, pos)) {
               if (station == null || station.type() == type && (type.shared() || station.isEmpty())) {
                  if (keep) {
                     for (ActiveStation other : List.copyOf(this.mine(player.getUUID()))) {
                        if (other.heldFrame() != null || other.entityFrame() != null) {
                           this.leave(player, other.pos(), true);
                        }
                     }
                  } else {
                     this.close(player, true);
                  }

                  if (station == null) {
                     Vec3 from = SubLevels.toLevel(level, pos, player.position(), false);
                     Direction towardsPlayer = Direction.getApproximateNearest(from.x - pos.getX() - 0.5, 0.0, from.z - pos.getZ() - 0.5);
                     if (!towardsPlayer.getAxis().isHorizontal()) {
                        towardsPlayer = player.getDirection().getOpposite();
                     }

                     station = new ActiveStation(type, level, key.pos(), type.orientation().resolve(blockState, towardsPlayer));
                     this.stations.put(key, station);
                  }

                  this.byPlayer.computeIfAbsent(player.getUUID(), uuid -> new ArrayList<>()).add(station);
                  station.addUser(player);
                  return true;
               } else {
                  return false;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private List<ActiveStation> mine(UUID player) {
      return this.byPlayer.getOrDefault(player, List.of());
   }

   private ActiveStation mineAt(UUID player, BlockPos pos) {
      for (ActiveStation station : this.mine(player)) {
         if (station.pos().equals(pos)) {
            return station;
         }
      }

      return null;
   }

   private ActiveStation latest(UUID player) {
      List<ActiveStation> list = this.mine(player);
      return list.isEmpty() ? null : list.get(list.size() - 1);
   }

   public boolean openHeld(ServerPlayer player, InteractionHand hand, BlockPos pos, HeldFrame frame) {
      return Platform.INSTANCE.hasChannel(player) && this.openHeldWithoutChannelCheck(player, hand, pos, frame);
   }

   @Internal
   public boolean openHeldWithoutChannelCheck(ServerPlayer player, InteractionHand hand, BlockPos pos, HeldFrame frame) {
      ServerLevel level = player.level();
      if (level.isLoaded(pos) && !player.isSpectator() && frame != null && frame.isFinite() && frame.hand() == hand) {
         ItemStack stack = player.getItemInHand(hand);
         StationType type = StationRegistry.findHeld(stack).orElse(null);
         if (type != null && type.authority() == Authority.SERVER) {
            StationManager.Offer offer = this.offers.remove(player.getUUID());
            boolean offered = offer != null && offer.hand() == hand && this.server.getTickCount() - offer.tick() <= 100;
            if (!offered && !type.heldOpenCondition().test(player, hand, stack)) {
               return false;
            } else {
               HeldFrame placed = new HeldFrame(player.getId(), hand, frame.x(), frame.y(), frame.z(), frame.yaw());
               double far = 3.0;
               if (placed.toWorld(pos, new Vector3f(8.0F, 8.0F, 8.0F)).distanceToSqr(player.getEyePosition()) > far * far) {
                  return false;
               } else {
                  StationManager.Key key = new StationManager.Key(level.dimension(), pos.immutable());
                  ActiveStation mine = this.latest(player.getUUID());
                  if (mine != null && mine.heldFrame() != null && mine.heldStack() == stack) {
                     return mine.pos().equals(pos);
                  } else if (!this.stations.containsKey(key) && !StationRegistry.find(level.getBlockState(pos)).isPresent()) {
                     this.close(player, true);
                     ActiveStation station = new ActiveStation(type, level, key.pos(), placed, player);
                     this.stations.put(key, station);
                     this.byPlayer.computeIfAbsent(player.getUUID(), uuid -> new ArrayList<>()).add(station);
                     station.addUser(player);
                     return true;
                  } else {
                     return false;
                  }
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean offerHeld(ServerPlayer player, InteractionHand hand) {
      StationType type = StationRegistry.findHeld(player.getItemInHand(hand)).orElse(null);
      if (type != null && type.authority() == Authority.SERVER && Platform.INSTANCE.hasChannel(player) && !player.isSpectator()) {
         this.offers.put(player.getUUID(), new StationManager.Offer(hand, this.server.getTickCount()));
         Platform.INSTANCE.send(player, new Packets.OfferHeld(hand));
         return true;
      } else {
         return false;
      }
   }

   public boolean openEntity(ServerPlayer player, Identifier typeId, int entityId, BlockPos pos) {
      return Platform.INSTANCE.hasChannel(player) && this.openEntityWithoutChannelCheck(player, typeId, entityId, pos);
   }

   @Internal
   public boolean openEntityWithoutChannelCheck(ServerPlayer player, Identifier typeId, int entityId, BlockPos pos) {
      ServerLevel level = player.level();
      Entity entity = level.getEntity(entityId);
      StationType type = StationRegistry.byId(typeId).orElse(null);
      if (entity != null
         && type != null
         && type.isEntity()
         && type.authority() == Authority.SERVER
         && !player.isSpectator()
         && level.isLoaded(pos)
         && type.matchesEntity(entity)) {
         StationManager.EntityOffer offer = this.entityOffers.remove(player.getUUID());
         boolean offered = offer != null && offer.entity() == entityId && offer.type().equals(typeId) && this.server.getTickCount() - offer.tick() <= 100;
         if (offered || !StationTags.keepsStationsClosed(player) && type.entityOpenCondition().test(player, entity)) {
            double reach = type.reach();
            if (player.getEyePosition().distanceToSqr(entity.getBoundingBox().getCenter()) > reach * reach) {
               return false;
            }

            if (Vec3.atBottomCenterOf(pos).distanceToSqr(entity.position()) > 6.25) {
               return false;
            }

            ActiveStation station = this.byEntity.get(entity.getUUID());
            if (station != null && station.level() == level) {
               if (this.mine(player.getUUID()).contains(station)) {
                  return station.pos().equals(pos);
               }

               if (station.type() != type || !type.shared() && !station.isEmpty() || !station.pos().equals(pos)) {
                  return false;
               }
            }

            if (level.mayInteract(player, entity.blockPosition()) && Platform.INSTANCE.mayUseEntity(player, entity)) {
               StationManager.Key key = new StationManager.Key(level.dimension(), pos.immutable());
               if (station != null || !this.stations.containsKey(key) && !StationRegistry.find(level.getBlockState(pos)).isPresent()) {
                  this.close(player, true);
                  if (station == null) {
                     station = new ActiveStation(type, level, key.pos(), EntityFrame.of(entity, key.pos()), entity);
                     this.stations.put(key, station);
                     this.byEntity.put(entity.getUUID(), station);
                  }

                  this.byPlayer.computeIfAbsent(player.getUUID(), uuid -> new ArrayList<>()).add(station);
                  station.addUser(player);
                  return true;
               } else {
                  return false;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Internal
   public boolean holdForClient(ServerPlayer player, Packets.HoldEntity hold) {
      this.releaseClientHold(player);
      if (hold.hold() && !player.isSpectator()) {
         ServerLevel level = player.level();
         Entity entity = level.getEntity(hold.entity());
         StationType type = StationRegistry.byId(hold.type()).orElse(null);
         if (entity instanceof Mob mob
            && type != null
            && type.isEntity()
            && (type.authority() == Authority.CLIENT || type.authority() == Authority.MENU)
            && type.holdsEntityStill()
            && type.matchesEntity(entity)
            && Float.isFinite(hold.bodyYaw())
            && !this.byEntity.containsKey(entity.getUUID())
            && nearEntity(player, entity, type)) {
            EntityData data = EntityData.of(mob);
            Entity worker = data.stations$worker();
            if (worker != null && worker != player && worker.isAlive() && !worker.isRemoved()) {
               return false;
            } else if (level.mayInteract(player, entity.blockPosition()) && Platform.INSTANCE.mayUseEntity(player, entity)) {
               data.stations$setHoldYaw(hold.bodyYaw());
               data.stations$setWorker(player);
               this.clientHolds.put(player.getUUID(), new StationManager.ClientHold(entity.getUUID(), type.id(), entity.position()));
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean nearEntity(ServerPlayer player, Entity entity, StationType type) {
      double reach = type.reach() + 1.5;
      return player.getEyePosition().distanceToSqr(entity.getBoundingBox().getCenter()) <= reach * reach;
   }

   private void releaseClientHold(ServerPlayer player) {
      StationManager.ClientHold hold = this.clientHolds.remove(player.getUUID());
      if (hold != null) {
         Entity entity = player.level().getEntity(hold.entity());
         if (entity != null) {
            EntityData data = EntityData.of(entity);
            if (data.stations$worker() == player) {
               data.stations$setWorker(null);
            }
         }
      }
   }

   private void tickClientHolds() {
      if (!this.clientHolds.isEmpty()) {
         for (Entry<UUID, StationManager.ClientHold> entry : List.copyOf(this.clientHolds.entrySet())) {
            ServerPlayer player = this.server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
               this.clientHolds.remove(entry.getKey());
            } else {
               StationManager.ClientHold hold = entry.getValue();
               Entity entity = player.level().getEntity(hold.entity());
               StationType type = StationRegistry.byId(hold.type()).orElse(null);
               boolean keep = entity != null
                  && entity.isAlive()
                  && type != null
                  && player.isAlive()
                  && type.matchesEntity(entity)
                  && nearEntity(player, entity, type)
                  && entity.position().distanceToSqr(hold.at()) <= 2.25
                  && EntityData.of(entity).stations$worker() == player;
               if (!keep) {
                  this.releaseClientHold(player);
               }
            }
         }
      }
   }

   @Internal
   public boolean holdsForClient(ServerPlayer player, Entity entity) {
      StationManager.ClientHold hold = this.clientHolds.get(player.getUUID());
      return hold != null && hold.entity().equals(entity.getUUID());
   }

   private void relayCue(ServerPlayer player, Packets.EntityCue cue) {
      if (this.effectLimits.computeIfAbsent(player.getUUID(), uuid -> new StationManager.RateLimit(10)).take()) {
         ServerLevel level = player.level();
         Entity entity = level.getEntity(cue.entity());
         if (entity != null && !(player.distanceToSqr(entity) > 256.0) && Packets.EntityCue.sizeOf(cue.cue()) <= 2048) {
            Packets.EntityCueRelay relay = new Packets.EntityCueRelay(cue.entity(), cue.cue());

            for (ServerPlayer other : level.players()) {
               if (other != player && other.distanceToSqr(entity) < 4096.0 && Platform.INSTANCE.hasChannel(other) && this.hasFeature(other, 16)) {
                  Platform.INSTANCE.send(other, relay);
               }
            }
         }
      }
   }

   public boolean offerEntity(ServerPlayer player, Entity entity, Identifier typeId) {
      if (Platform.INSTANCE.hasChannel(player) && this.hasFeature(player, 16) && !player.isSpectator() && entity.level() == player.level()) {
         StationType type = null;

         for (StationType candidate : StationRegistry.entityStations()) {
            if ((typeId == null || candidate.id().equals(typeId)) && candidate.authority() == Authority.SERVER && candidate.matchesEntity(entity)) {
               type = candidate;
               break;
            }
         }

         if (type == null) {
            return false;
         }

         ActiveStation busy = this.byEntity.get(entity.getUUID());
         if (busy != null && busy.type() != type) {
            return false;
         }

         double reach = type.reach();
         if (player.getEyePosition().distanceToSqr(entity.getBoundingBox().getCenter()) > reach * reach) {
            return false;
         }

         this.entityOffers.put(player.getUUID(), new StationManager.EntityOffer(entity.getId(), type.id(), this.server.getTickCount()));
         Platform.INSTANCE.send(player, new Packets.OfferEntity(entity.getId(), type.id()));
         return true;
      } else {
         return false;
      }
   }

   public int lockedSlot(Player player) {
      for (ActiveStation station : this.mine(player.getUUID())) {
         int slot = station.lockedSlot(player);
         if (slot >= 0) {
            return slot;
         }
      }

      return -1;
   }

   public void close(ServerPlayer player, boolean notify) {
      List<ActiveStation> list = this.byPlayer.remove(player.getUUID());
      if (list != null) {
         for (ActiveStation station : list) {
            this.removeFrom(station, player, notify);
         }
      }
   }

   public void leave(ServerPlayer player, BlockPos pos, boolean notify) {
      List<ActiveStation> list = this.byPlayer.get(player.getUUID());
      ActiveStation station = this.mineAt(player.getUUID(), pos);
      if (station != null) {
         list.remove(station);
         if (list.isEmpty()) {
            this.byPlayer.remove(player.getUUID());
         }

         this.removeFrom(station, player, notify);
      }
   }

   private void removeFrom(ActiveStation station, ServerPlayer player, boolean notify) {
      if (station.removeUser(player, notify)) {
         station.end();
         this.stations.values().remove(station);
         this.byEntity.values().remove(station);
      }
   }

   public void sendStationTypes(ServerPlayer player) {
      if (Platform.INSTANCE.hasChannel(player)) {
         Platform.INSTANCE.send(player, new Packets.Stations(StationRegistry.all().stream().map(StationType::id).toList()));
         Platform.INSTANCE.send(player, new Packets.Features(31));
      }
   }

   private void dropAt(ServerPlayer player, Packets.DropAt drop) {
      Vec3 at = new Vec3(drop.x(), drop.y(), drop.z());
      if (!player.isSpectator()
         && player.isAlive()
         && drop.slot() >= 0
         && drop.slot() < 36
         && drop.count() > 0
         && at.distanceToSqr(player.position()) <= 100.0
         && player.level().isLoaded(BlockPos.containing(at))) {
         ItemStack taken = player.getInventory().removeItem(drop.slot(), drop.count());
         if (!taken.isEmpty()) {
            ItemEntity entity = new ItemEntity(player.level(), at.x, at.y, at.z, taken, 0.0, 0.0, 0.0);
            entity.setPickUpDelay(40);
            entity.setThrower(player);
            player.level().addFreshEntity(entity);
            player.containerMenu.broadcastChanges();
         }
      }
   }

   public void onLogout(ServerPlayer player) {
      this.close(player, false);
      this.actionLimits.remove(player.getUUID());
      this.effectLimits.remove(player.getUUID());
      this.presenceLimits.remove(player.getUUID());
      this.bodyLimits.remove(player.getUUID());
      StationManager.OwnBody working = this.ownBodies.remove(player.getUUID());
      if (working != null) {
         working.end();
      }

      this.features.remove(player.getUUID());
      this.pourBudgets.remove(player.getUUID());
      this.offers.remove(player.getUUID());
      this.entityOffers.remove(player.getUUID());
      this.releaseClientHold(player);
   }

   public void tick() {
      long second = this.server.getTickCount() / 20L;
      this.actionLimits.values().forEach(limit -> limit.reset(second));
      this.effectLimits.values().forEach(limit -> limit.reset(second));
      this.presenceLimits.values().forEach(limit -> limit.reset(second));
      this.bodyLimits.values().forEach(limit -> limit.reset(second));
      this.tickOwnBodies();
      this.tickClientHolds();

      for (ActiveStation station : this.stations.isEmpty() ? List.<ActiveStation>of() : List.copyOf(this.stations.values())) {
         for (ServerPlayer player : station.invalidUsers()) {
            this.leave(player, station.pos(), true);
         }

         if (this.stations.containsValue(station)) {
            try {
               station.tick();
            } catch (RuntimeException e) {
               StationsMod.LOGGER.error("Station {} failed and was closed", station, e);

               for (ServerPlayer player : new ArrayList<>(station.users())) {
                  this.leave(player, station.pos(), true);
               }
            }
         }
      }
   }

   private void tickOwnBodies() {
      if (!this.ownBodies.isEmpty()) {
         boolean look = this.server.getTickCount() % 10 == 0;
         Iterator<Entry<UUID, StationManager.OwnBody>> iterator = this.ownBodies.entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<UUID, StationManager.OwnBody> entry = iterator.next();
            StationManager.OwnBody body = entry.getValue();
            if (!body.holds() || !this.mine(entry.getKey()).isEmpty()) {
               iterator.remove();
               body.end();
            } else if (look) {
               body.show(body.seeing());
            }
         }
      }
   }

   public Optional<BodyState> bodyOf(ServerPlayer player) {
      ActiveStation station = this.latest(player.getUUID());
      return station == null ? Optional.empty() : Optional.ofNullable(station.bodies().get(player.getUUID()));
   }

   public int activeCount() {
      return this.stations.size();
   }

   private void handleAction(ServerPlayer player, Packets.Action packet) {
      ActiveStation station = this.mineAt(player.getUUID(), packet.pos());
      if (station != null) {
         if (station.canStay(player)) {
            if (this.actionLimits.computeIfAbsent(player.getUUID(), uuid -> new StationManager.RateLimit(40)).take()) {
               StationAction action = packet.action();
               if (action instanceof StationAction.Effect effect) {
                  if (this.effectLimits.computeIfAbsent(player.getUUID(), uuid -> new StationManager.RateLimit(10)).take() && effect.isSmall()) {
                     station.relayEffect(player, effect.effect(), effect.node(), effect.data());
                  }
               } else {
                  if (action instanceof StationAction.Pour pour) {
                     int allowed = this.pourBudget(player, station, pour);
                     if (allowed <= 0) {
                        return;
                     }

                     action = new StationAction.Pour(pour.from(), pour.to(), Math.min(pour.amount(), allowed));
                  }

                  boolean accepted;
                  try {
                     accepted = ActionHandler.apply(station, station.logic(), player, action);
                     if (accepted && action instanceof StationAction.Pour pour) {
                        this.spendPour(player, pour.amount());
                     }
                  } catch (RuntimeException e) {
                     StationsMod.LOGGER.error("Action {} at station {} failed", new Object[]{action, station, e});
                     accepted = false;
                  }

                  if (!accepted) {
                     station.state().markAllDirty();
                     station.flush();
                     player.inventoryMenu.sendAllDataToRemote();
                  } else {
                     station.flush();
                     player.inventoryMenu.broadcastChanges();
                  }
               }
            }
         }
      }
   }

   private void handlePresence(ServerPlayer player, Packets.PresenceUpdate update) {
      ActiveStation station = this.mineAt(player.getUUID(), update.pos());
      Presence presence = update.presence();
      if (station != null && presence.isPlausible()) {
         if (this.presenceLimits.computeIfAbsent(player.getUUID(), uuid -> new StationManager.RateLimit(25)).take()) {
            Presence relayed = presence;
            int slot = presence.inventorySlot();
            if (slot >= 0) {
               ItemStack held = slot == 99 ? player.inventoryMenu.getCarried() : (slot < 36 ? player.getInventory().getItem(slot) : ItemStack.EMPTY);
               relayed = presence.withCarried(held.isEmpty() ? held : held.copyWithCount(1));
            }

            station.relayPresence(player, relayed);
         }
      }
   }

   private void handleBody(ServerPlayer player, Packets.BodyUpdate update) {
      UUID id = player.getUUID();
      ActiveStation station = this.mineAt(id, update.pos());
      if (!update.body().active()) {
         StationManager.OwnBody own = this.ownBodies.get(id);
         if (own != null && own.pos.equals(update.pos())) {
            this.ownBodies.remove(id);
            own.end();
         }

         if (station != null && station.bodies().containsKey(id)) {
            station.relayBody(player, BodyState.NONE);
         }
      } else if ((station != null || this.mine(id).isEmpty()) && update.body().isPlausible()) {
         if (this.bodyLimits.computeIfAbsent(id, uuid -> new StationManager.RateLimit(20)).take()) {
            if (station != null) {
               StationManager.OwnBody before = this.ownBodies.remove(id);
               if (before != null) {
                  before.end();
               }

               station.relayBody(player, update.body());
            } else {
               this.relayOwnBody(player, update);
            }
         }
      }
   }

   private void relayOwnBody(ServerPlayer player, Packets.BodyUpdate update) {
      BlockPos pos = update.pos();
      if (player.level() instanceof ServerLevel level && Math.abs(update.turn()) <= 45 && StationManager.OwnBody.inPlace(player, level, pos)) {
         StationManager.OwnBody known = this.ownBodies.get(player.getUUID());
         if (known != null && !known.isAt(player, level, pos)) {
            known.end();
            known = null;
         }

         if (known == null) {
            known = new StationManager.OwnBody(player, level, pos.immutable());
            this.ownBodies.put(player.getUUID(), known);
         }

         known.last = new Packets.BodyRelay(pos, player.getUUID(), update.facing(), update.turn(), update.body());
         known.shown.clear();
         known.show(known.seeing());
      }
   }

   public int showOwnBody(ServerPlayer worker, Collection<ServerPlayer> seeing) {
      StationManager.OwnBody body = this.ownBodies.get(worker.getUUID());
      return body == null ? -1 : body.show(seeing);
   }

   public Optional<BlockPos> ownBody(ServerPlayer player) {
      StationManager.OwnBody body = this.ownBodies.get(player.getUUID());
      return body == null ? Optional.empty() : Optional.of(body.pos);
   }

   private int pourBudget(ServerPlayer player, ActiveStation station, StationAction.Pour pour) {
      TankSpec from = station.type().schema().tanks().get(pour.from());
      TankSpec to = station.type().schema().tanks().get(pour.to());
      if (from != null && to != null) {
         int rate = Math.min(from.pourRate(), to.pourRate());
         StationManager.PourBudget budget = this.pourBudgets.computeIfAbsent(player.getUUID(), uuid -> new StationManager.PourBudget());
         long now = this.server.getTickCount();
         budget.millibuckets = Math.min(rate, budget.millibuckets + (now - budget.tick) * rate / 20.0);
         budget.tick = now;
         return (int)budget.millibuckets;
      } else {
         return 0;
      }
   }

   private void spendPour(ServerPlayer player, int amount) {
      StationManager.PourBudget budget = this.pourBudgets.get(player.getUUID());
      if (budget != null) {
         budget.millibuckets -= amount;
      }
   }

   private record ClientHold(UUID entity, Identifier type, Vec3 at) {
   }

   private record EntityOffer(int entity, Identifier type, int tick) {
   }

   private record Key(ResourceKey<Level> dimension, BlockPos pos) {
   }

   private record Offer(InteractionHand hand, int tick) {
   }

   private final class OwnBody {
      private final ServerPlayer worker;
      private final ServerLevel level;
      private final BlockPos pos;
      private final Block block;
      private final Map<UUID, ServerPlayer> shown = new HashMap<>();
      private Packets.BodyRelay last;

      OwnBody(ServerPlayer worker, ServerLevel level, BlockPos pos) {
         this.worker = worker;
         this.level = level;
         this.pos = pos;
         this.block = level.getBlockState(pos).getBlock();
      }

      static boolean inPlace(ServerPlayer player, ServerLevel level, BlockPos pos) {
         return level.isLoaded(pos) && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
      }

      boolean isAt(ServerPlayer player, ServerLevel where, BlockPos at) {
         return this.worker == player && this.level == where && this.pos.equals(at);
      }

      boolean holds() {
         return this.worker.isAlive()
            && !this.worker.hasDisconnected()
            && this.worker.level() == this.level
            && inPlace(this.worker, this.level, this.pos)
            && this.level.getBlockState(this.pos).is(this.block);
      }

      List<ServerPlayer> seeing() {
         return this.level.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(this.pos), false);
      }

      int show(Collection<ServerPlayer> seeing) {
         this.shown.values().removeIf(player -> !seeing.contains(player));
         int told = 0;

         for (ServerPlayer other : seeing) {
            if (other != this.worker && !this.shown.containsKey(other.getUUID()) && StationManager.this.hasFeature(other, 1)) {
               this.shown.put(other.getUUID(), other);
               Platform.INSTANCE.send(other, StationManager.this.forViewer(other, this.last));
               told++;
            }
         }

         return told;
      }

      void end() {
         Packets.BodyRelay gone = new Packets.BodyRelay(this.pos, this.worker.getUUID(), BodyState.NONE);
         Set<ServerPlayer> all = new HashSet<>(this.shown.values());
         all.addAll(this.seeing());

         for (ServerPlayer other : all) {
            if (other != this.worker && !other.hasDisconnected() && StationManager.this.hasFeature(other, 1)) {
               Platform.INSTANCE.send(other, gone);
            }
         }

         this.shown.clear();
      }
   }

   private static final class PourBudget {
      private double millibuckets = 0.0;
      private long tick;
   }

   private static final class RateLimit {
      private final int budget;
      private int left;
      private long second = -1L;

      RateLimit(int budget) {
         this.budget = budget;
         this.left = budget;
      }

      boolean take() {
         if (this.left <= 0) {
            return false;
         }

         this.left--;
         return true;
      }

      void reset(long now) {
         if (now != this.second) {
            this.second = now;
            this.left = this.budget;
         }
      }
   }
}
