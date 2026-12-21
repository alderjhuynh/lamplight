package com.aura.lamplight.ambrosia.stations.impl.client;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.api.station.Authority;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.EntityFrame;
import com.aura.lamplight.ambrosia.stations.impl.HeldFrame;
import com.aura.lamplight.ambrosia.stations.impl.StationRegistry;
import com.aura.lamplight.ambrosia.stations.impl.SubLevels;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityCues;
import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityPoses;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.Hands;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandsSession;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneLibrary;
import com.aura.lamplight.ambrosia.stations.impl.network.StationsNetwork;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

public final class ClientStations {
   private static final ClientStations INSTANCE = new ClientStations();
   private static final double KEEP_RANGE = 48.0;
   private static final int IDLE_SCAN_CHUNKS = 2;
   private static final int IDLE_SCAN_TICKS = 20;
   private final Map<BlockPos, ClientStation> stations = new HashMap<>();
   private final Map<BlockPos, ClientStation> held = new HashMap<>();
   private final Map<Integer, Float> heldBodies = new HashMap<>();
   private final Map<BlockPos, ClientStation> modelOnly = new HashMap<>();
   private ClientLevel level;
   private Set<Identifier> serverTypes;
   private int serverFeatures;
   private int ticks;
   private int holding = -1;
   private Identifier holdingType;

   private ClientStations() {
   }

   public static ClientStations get() {
      return INSTANCE;
   }

   public ClientStation at(BlockPos pos) {
      return this.stations.get(pos);
   }

   public InteractionHand handInScene(Entity entity) {
      if (!this.held.isEmpty() && entity instanceof Player) {
         for (ClientStation station : this.held.values()) {
            InteractionHand hand = station.handInScene(entity);
            if (hand != null) {
               return hand;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public Collection<ClientStation> all() {
      return Collections.unmodifiableCollection(this.stations.values());
   }

   public ClientStation getOrCreate(StationType type, BlockPos pos, Direction facing) {
      if (this.level == null || this.level != Minecraft.getInstance().level) {
         this.stations.clear();
         this.held.clear();
         this.level = Minecraft.getInstance().level;
      }

      ClientStation station = this.stations.get(pos);
      if (station != null && station.type() == type) {
         station.setFacing(facing);
      } else {
         station = new ClientStation(type, this.level, pos, facing);
         this.stations.put(pos.immutable(), station);
         this.held.remove(pos);
      }

      return station;
   }

   public ClientStation getOrCreateHeld(StationType type, BlockPos pos, HeldFrame frame) {
      if (this.level == null || this.level != Minecraft.getInstance().level) {
         this.stations.clear();
         this.held.clear();
         this.level = Minecraft.getInstance().level;
      }

      ClientStation station = this.stations.get(pos);
      if (station != null && station.type() == type && station.isHeld()) {
         station.setHeldFrame(frame);
      } else {
         if (station != null) {
            station.clearRemote();
         }

         station = new ClientStation(type, this.level, pos, frame);
         this.stations.put(pos.immutable(), station);
         this.held.put(pos.immutable(), station);
      }

      return station;
   }

   public ClientStation getOrCreateEntity(StationType type, BlockPos pos, EntityFrame frame) {
      if (this.level == null || this.level != Minecraft.getInstance().level) {
         this.stations.clear();
         this.held.clear();
         this.level = Minecraft.getInstance().level;
      }

      ClientStation station = this.stations.get(pos);
      if (station != null && station.type() == type && station.isEntity() && station.entityFrame().entity() == frame.entity()) {
         station.setEntityFrame(frame);
      } else {
         if (station != null) {
            station.clearRemote();
         }

         station = new ClientStation(type, this.level, pos, frame);
         this.stations.put(pos.immutable(), station);
         this.held.remove(pos);
      }

      return station;
   }

   public double heldBody(Entity entity) {
      if (this.heldBodies.isEmpty()) {
         return Double.NaN;
      }

      Float yaw = this.heldBodies.get(entity.getId());
      return yaw == null ? Double.NaN : yaw.floatValue();
   }

   public ClientStation atEntity(int entity) {
      for (ClientStation station : this.stations.values()) {
         if (station.isEntity() && station.entityFrame().entity() == entity) {
            return station;
         }
      }

      return null;
   }

   public ClientStation forModel(BlockPos pos, Direction facing, float turn) {
      ClientStation live = this.stations.get(pos);
      if (live != null) {
         return live;
      }

      if (this.level != null && this.level == Minecraft.getInstance().level) {
         ClientStation model = this.modelOnly.get(pos);
         BlockState state = this.level.getBlockState(pos);
         if (model != null && model.type().matches(state)) {
            if (model.facing() != facing) {
               model.setFacing(facing);
            }

            model.setTurn(turn);
            return model;
         } else {
            this.modelOnly.remove(pos);
            StationType type = StationRegistry.find(state).orElse(null);
            if (type != null && type.authority() != Authority.SERVER && !type.isHeld() && SceneLibrary.INSTANCE.scene(type.scene()) != null) {
               model = new ClientStation(type, this.level, pos, facing);
               model.setTurn(turn);
               this.modelOnly.put(pos.immutable(), model);
               return model;
            } else {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public boolean isLive(ClientStation station) {
      return this.stations.get(station.pos()) == station;
   }

   public void keepModelOnly(Predicate<BlockPos> working) {
      if (!this.modelOnly.isEmpty()) {
         this.modelOnly.keySet().removeIf(pos -> !working.test(pos) || this.stations.containsKey(pos));
      }
   }

   public boolean serverHasFeature(int feature) {
      return (this.serverFeatures & feature) != 0;
   }

   void remove(BlockPos pos) {
      ClientStation station = this.stations.remove(pos);
      this.held.remove(pos);
      if (station != null) {
         station.clearRemote();
      }
   }

   public void onScenesReloaded() {
      Minecraft.getInstance().execute(() -> {
         this.stations.values().forEach(ClientStation::rebuildScene);
         BodyAnimator.get().onModelsReloaded();
      });
   }

   public boolean serverHas(StationType type) {
      return this.serverTypes == null || this.serverTypes.contains(type.id());
   }

   public void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.getConnection() == null) {
         this.serverTypes = null;
         this.serverFeatures = 0;
         this.holding = -1;
      }

      if (minecraft.level != this.level) {
         this.stations.clear();
         this.held.clear();
         this.modelOnly.clear();
         this.level = minecraft.level;
         FocusController.get().reset();
         HandsSession.reset();
         HiddenBlocks.sync(Set.of());
         EntityPoses.get().reset();
         this.holding = -1;
      }

      LocalPlayer player = minecraft.player;
      if (this.level != null && player != null) {
         Iterator<ClientStation> iterator = this.stations.values().iterator();

         while (iterator.hasNext()) {
            ClientStation station = iterator.next();
            boolean stillThere = station.stillThere();
            boolean near = player.distanceToSqr(SubLevels.center(this.level, station.pos(), true)) < 2304.0;
            boolean wanted = station.isFocused()
               || station.isInSession()
               || station.isIdleVisible()
               || station.holdsBlock()
               || station.isHeld() && station.isShown()
               || station.isEntity() && station.isShown()
               || station.isBlockHidden()
               || station.type().authority() == Authority.MENU && FocusController.get().station() == station;
            if (!station.isFocused() && (!stillThere || !near || !wanted)) {
               station.clearRemote();
               iterator.remove();
               this.held.remove(station.pos());
            }
         }

         this.heldBodies.clear();

         for (ClientStation station : this.stations.values()) {
            if (station.isEntity() && station.isInSession() && station.type().holdsEntityStill() && station.type().authority() == Authority.SERVER) {
               this.heldBodies.put(station.entityFrame().entity(), station.entityFrame().yaw() - 180.0F);
            }
         }

         this.holdForClientStation();
         EntityPoses.get().tick(this.stations.values());
         if (++this.ticks % 20 == 0) {
            this.scanIdle(player);
         }

         for (ClientStation station : this.stations.values()) {
            station.tick();
         }

         this.syncHiddenBlocks();
      }
   }

   private void holdForClientStation() {
      FocusController focus = FocusController.get();
      ClientStation station = focus.isActive() && !focus.isExiting() ? focus.station() : null;
      if (station == null && Hands.isActive() && HandsSession.isConfirmed()) {
         station = HandsSession.station();
      }

      boolean wanted = station != null
         && station.isEntity()
         && station.type().holdsEntityStill()
         && (station.type().authority() == Authority.CLIENT || station.type().authority() == Authority.MENU)
         && ClientPlatform.INSTANCE.serverHasChannel()
         && this.serverHasFeature(16);
      int entity = wanted ? station.entityFrame().entity() : -1;
      if (entity != this.holding) {
         if (this.holding >= 0) {
            ClientPlatform.INSTANCE.sendToServer(new Packets.HoldEntity(this.holding, this.holdingType, 0.0F, false));
         }

         if (entity >= 0) {
            ClientPlatform.INSTANCE.sendToServer(new Packets.HoldEntity(entity, station.type().id(), station.entityFrame().yaw() - 180.0F, true));
         }

         this.holding = entity;
         this.holdingType = wanted ? station.type().id() : null;
      }

      if (entity >= 0) {
         this.heldBodies.put(entity, station.entityFrame().yaw() - 180.0F);
      }
   }

   public void syncHiddenBlocks() {
      Set<BlockPos> hidden = new HashSet<>();
      if (this.level != null) {
         for (ClientStation station : this.stations.values()) {
            if (station.type().hidesBlock() && (station.isInSession() || station.holdsBlock())) {
               hidden.addAll(station.type().hiddenBlocks(this.level, station.pos()));
            }
         }
      }

      HiddenBlocks.sync(hidden);
   }

   private void scanIdle(LocalPlayer player) {
      if (!StationRegistry.isEmpty()) {
         ChunkPos center = player.chunkPosition();

         for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
               LevelChunk chunk = this.level.getChunkSource().getChunk(center.x() + dx, center.z() + dz, false);
               if (chunk != null) {
                  for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                     BlockPos pos = blockEntity.getBlockPos();
                     if (!this.stations.containsKey(pos)) {
                        StationRegistry.find(blockEntity.getBlockState()).ifPresent(type -> {
                           if (type.anchor().resolve(this.level, pos, blockEntity.getBlockState()).equals(pos)) {
                              SceneDefinition scene = SceneLibrary.INSTANCE.scene(type.scene());
                              if (scene != null && scene.idleVisible() && !scene.nodes().isEmpty()) {
                                 Direction facing = type.orientation().resolve(blockEntity.getBlockState(), Direction.NORTH);
                                 this.getOrCreate(type, pos, facing);
                              }
                           }
                        });
                     }
                  }
               }
            }
         }
      }
   }

   public void handle(Packets.ServerPacket packet) {
      if (packet instanceof Packets.Stations known) {
         this.serverTypes = Set.copyOf(known.types());
      } else if (packet instanceof Packets.Features named) {
         this.serverFeatures = named.features();
         if (this.serverFeatures != 0) {
            ClientPlatform.INSTANCE.sendToServer(new Packets.Hello(31));
         }
      } else {
         if (this.level == null) {
            this.level = Minecraft.getInstance().level;
            if (this.level == null) {
               return;
            }
         }

         if (packet instanceof Packets.Opened opened) {
            StationRegistry.byId(opened.type()).ifPresentOrElse(type -> {
               if (!type.isEntity() || this.stations.get(opened.pos()) != null && this.stations.get(opened.pos()).isEntity()) {
                  ClientStation stationx = this.getOrCreate(type, opened.pos(), opened.facing());
                  stationx.state().readChanges(StationsNetwork.wrap(opened.state(), this.level.registryAccess()));
                  stationx.setInSession(true);
                  stationx.setSeat(opened.seat());
                  FocusController.get().confirm(stationx);
                  HandsSession.confirm(stationx);
               } else {
                  FocusController.get().abort(opened.pos());
               }
            }, () -> {
               StationsMod.LOGGER.warn("Server opened unknown station {}; is the same mod installed on both sides?", opened.type());
               FocusController.get().abort(opened.pos());
            });
         } else if (packet instanceof Packets.HeldPlace place) {
            StationRegistry.byId(place.type()).ifPresent(type -> this.getOrCreateHeld(type, place.pos(), place.frame()).setInSession(true));
         } else if (packet instanceof Packets.EntityPlace place) {
            StationRegistry.byId(place.type()).ifPresent(type -> this.getOrCreateEntity(type, place.pos(), place.frame()).setInSession(true));
         } else if (packet instanceof Packets.EntityCueRelay cue) {
            EntityCues.receive(cue.entity(), cue.cue());
         } else if (packet instanceof Packets.OfferEntity offer) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
               StationsClientRuntime.openEntity(player, this.level.getEntity(offer.entity()), offer.type());
            }
         } else if (packet instanceof Packets.OfferHeld offer) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
               StationsClientRuntime.openHeld(player, offer.hand(), true);
            }
         } else if (packet instanceof Packets.Denied denied) {
            FocusController.get().abort(denied.pos());
            HandsSession.closedByServer(denied.pos());
         } else if (packet instanceof Packets.Closed closed) {
            FocusController.get().serverClosed(closed.pos());
            HandsSession.closedByServer(closed.pos());
            ClientStation station = this.stations.get(closed.pos());
            if (station != null) {
               station.setInSession(false);
            }

            if (station != null && !station.isFocused()) {
               station.clearRemote();
               if (!station.isIdleVisible()) {
                  this.remove(closed.pos());
               }
            }
         } else if (packet instanceof Packets.StateSync sync) {
            StationRegistry.byId(sync.type()).ifPresent(type -> {
               if (!type.isEntity() || this.stations.get(sync.pos()) != null && this.stations.get(sync.pos()).isEntity()) {
                  ClientStation stationx = this.getOrCreate(type, sync.pos(), sync.facing());
                  stationx.setInSession(true);
                  stationx.state().readChanges(StationsNetwork.wrap(sync.data(), this.level.registryAccess()));
               }
            });
         } else if (packet instanceof Packets.PresenceRelay relay) {
            ClientStation station = this.stations.get(relay.pos());
            if (station != null) {
               station.setRemote(relay.player(), relay.presence());
            }
         } else if (packet instanceof Packets.BodyRelay relay) {
            BodyAnimator.get().remote(relay.pos(), relay.player(), relay.facing(), relay.turn(), relay.body());
         } else if (packet instanceof Packets.Effect effect) {
            ClientStation station = this.stations.get(effect.pos());
            if (station != null) {
               station.playEffect(effect.effect(), effect.node().isEmpty() ? null : effect.node(), effect.data());
            }
         }
      }
   }

   public static void fire(ClientStation station, SceneEvent event) {
      station.onEvent(event);
   }
}
