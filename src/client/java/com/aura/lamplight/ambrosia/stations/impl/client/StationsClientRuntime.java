package com.aura.lamplight.ambrosia.stations.impl.client;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraRig;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.api.station.Authority;
import com.aura.lamplight.ambrosia.stations.api.station.StationTags;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.EntityFrame;
import com.aura.lamplight.ambrosia.stations.impl.EntityKeep;
import com.aura.lamplight.ambrosia.stations.impl.HeldFrame;
import com.aura.lamplight.ambrosia.stations.impl.StationRegistry;
import com.aura.lamplight.ambrosia.stations.impl.SubLevels;
import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityUse;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandProps;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandTray;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.Hands;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandsSession;
import com.aura.lamplight.ambrosia.stations.impl.client.menu.MenuSession;
import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneLibrary;
import com.aura.lamplight.ambrosia.stations.impl.client.vr.VrSupport;
import com.aura.lamplight.ambrosia.stations.impl.network.StationsNetwork;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class StationsClientRuntime {
   private static final Set<Identifier> FAILED_CONDITIONS = ConcurrentHashMap.newKeySet();
   private static boolean usingForMenu;
   private static boolean dropUsePacket;
   private static boolean useReachedStations;
   private static final double HAND_ON_ANIMAL = 0.1;
   private static final double MOUNT_BY_HAND_REACH = 3.0;

   private StationsClientRuntime() {
   }

   public static void init() {
      StationsNetwork.setClientHandler(packet -> ClientStations.get().handle(packet));
      VrSupport.init();
      EntityKeep.clientHold = entity -> ClientStations.get().heldBody(entity);
   }

   public static void tick() {
      FocusController.dropStaleScreen(Minecraft.getInstance());
      ClientStations.get().tick();
      MenuSession.get().tick();
      HandsSession.tick();
      HandTray.tick();
      HandProps.tick();
      Hands.tick();
      Motions.get().tick();
   }

   public static InteractionResult beforeUseBlock(LocalPlayer player, InteractionHand hand, BlockHitResult hit) {
      dropUsePacket = false;
      useReachedStations = false;
      if (!usingForMenu && hand == InteractionHand.MAIN_HAND && !StationRegistry.isEmpty()) {
         BlockPos pos = hit.getBlockPos();
         BlockState state = player.level().getBlockState(pos);
         StationType type = StationRegistry.find(state).orElse(null);
         if (type == null) {
            return null;
         }

         BlockPos main = mainBlock(player, type, pos, state);
         return main != null && mayUseWhileFocused(main) ? null : InteractionResult.CONSUME;
      } else {
         return null;
      }
   }

   public static InteractionResult onUseBlock(LocalPlayer player, InteractionHand hand, BlockHitResult hit) {
      useReachedStations = true;
      Motions.get().using(hand, hit.getBlockPos());
      if (!usingForMenu && hand == InteractionHand.MAIN_HAND && !StationRegistry.isEmpty()) {
         BlockPos pos = hit.getBlockPos();
         BlockState state = player.level().getBlockState(pos);
         StationType type = StationRegistry.find(state).orElse(null);
         if (type == null) {
            return null;
         }

         BlockPos main = mainBlock(player, type, pos, state);
         if (main != null && mayUseWhileFocused(main)) {
            if (!main.equals(pos)) {
               pos = main;
               state = player.level().getBlockState(pos);
            }

            if (!mayOpen(player, type, pos, state, true)) {
               return null;
            }

            boolean server = type.authority() == Authority.SERVER;
            boolean menu = type.authority() == Authority.MENU;
            if (Hands.isActive()) {
               if (menu && HandsSession.station() != null && HandsSession.station().pos().equals(pos)) {
                  dropUsePacket = true;
                  return InteractionResult.SUCCESS;
               }

               HandsSession.leaveFor(pos, type);
               if (HandsSession.workAt(pos)) {
                  dropUsePacket = true;
                  return InteractionResult.SUCCESS;
               }

               ClientStation station = prepare(player, type, pos, state);
               if (server && HandsSession.station() != station) {
                  ClientPlatform.INSTANCE.sendToServer(HandsSession.openMessage(pos));
               }

               if (menu) {
                  MenuSession.get().arm(station);
               }

               HandsSession.begin(station, server || menu);
               if (menu) {
                  return null;
               }

               dropUsePacket = true;
               return InteractionResult.SUCCESS;
            } else {
               ClientStation station = prepare(player, type, pos, state);
               if (server) {
                  ClientPlatform.INSTANCE.sendToServer(new Packets.Open(pos));
               }

               if (menu) {
                  MenuSession.get().arm(station);
               }

               FocusController.get().begin(station, server || menu);
               if (menu) {
                  return null;
               }

               dropUsePacket = true;
               return InteractionResult.SUCCESS;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static StationType handStationAt(LocalPlayer player, BlockPos pos) {
      return opensByHand(player, pos) ? StationRegistry.find(player.level().getBlockState(pos)).orElse(null) : null;
   }

   public static boolean opensByHand(LocalPlayer player, BlockPos pos) {
      if (!StationRegistry.isEmpty() && !FocusController.get().isActive()) {
         BlockState state = player.level().getBlockState(pos);
         StationType type = StationRegistry.find(state).orElse(null);
         return type != null && pos.equals(mainBlock(player, type, pos, state)) && mayOpen(player, type, pos, state, true);
      } else {
         return false;
      }
   }

   public static boolean openByHand(LocalPlayer player, BlockPos pos) {
      if (!opensByHand(player, pos)) {
         return false;
      }

      BlockState state = player.level().getBlockState(pos);
      StationType type = StationRegistry.find(state).orElse(null);
      boolean server = type.authority() == Authority.SERVER;
      boolean menu = type.authority() == Authority.MENU;
      HandsSession.leaveFor(pos, type);
      if (HandsSession.workAt(pos)) {
         return true;
      }

      ClientStation station = prepare(player, type, pos, state);
      if (server) {
         ClientPlatform.INSTANCE.sendToServer(HandsSession.openMessage(pos));
      }

      if (menu) {
         MenuSession.get().useNext(station, () -> useForMenu(player, pos));
      }

      HandsSession.begin(station, server || menu);
      return true;
   }

   public static boolean joinByHand(LocalPlayer player, BlockPos pos) {
      if (!opensByHand(player, pos)) {
         return false;
      }

      BlockState state = player.level().getBlockState(pos);
      StationType type = StationRegistry.find(state).orElse(null);
      if (type.authority() != Authority.MENU && (type.authority() != Authority.SERVER || HandsSession.groups())) {
         boolean server = type.authority() == Authority.SERVER;
         ClientStation station = prepare(player, type, pos, state);
         if (server) {
            ClientPlatform.INSTANCE.sendToServer(new Packets.Join(pos));
         }

         HandsSession.join(station, server);
         return true;
      } else {
         return false;
      }
   }

   public static void afterUseBlock(LocalPlayer player, InteractionHand hand, BlockHitResult hit, InteractionResult result) {
      dropUsePacket = false;
      Motions.get().onUse(player, hand, hit, result, !useReachedStations);
      if (!useReachedStations && !usingForMenu && hand == InteractionHand.MAIN_HAND && result != null && result.consumesAction() && !StationRegistry.isEmpty()) {
         BlockPos pos = hit.getBlockPos();
         BlockState state = player.level().getBlockState(pos);
         StationType type = StationRegistry.find(state).orElse(null);
         if (type != null && type.authority() == Authority.MENU) {
            BlockPos main = mainBlock(player, type, pos, state);
            if (main != null && mayUseWhileFocused(main)) {
               if (mayOpen(player, type, main, player.level().getBlockState(main), true)) {
                  MenuSession.get().claimed(type, main);
               }
            }
         }
      }
   }

   public static ClientStation openClaimed(LocalPlayer player, StationType type, BlockPos pos) {
      BlockState state = player.level().getBlockState(pos);
      if (type.matches(state) && mayUseWhileFocused(pos) && mayOpen(player, type, pos, state, true)) {
         ClientStation station = prepare(player, type, pos, state);
         FocusController.get().begin(station, true);
         return station;
      } else {
         return null;
      }
   }

   public static boolean dropsPacket(Packet<?> packet) {
      if (dropUsePacket && packet instanceof ServerboundUseItemOnPacket) {
         dropUsePacket = false;
         return true;
      } else {
         return false;
      }
   }

   private static BlockPos mainBlock(LocalPlayer player, StationType type, BlockPos pos, BlockState state) {
      BlockPos main = type.anchor().resolve(player.level(), pos, state);
      if (main.equals(pos)) {
         return pos;
      }

      BlockState mainState = player.level().getBlockState(main);
      return type.matches(mainState) && type.anchor().resolve(player.level(), main, mainState).equals(main) ? main.immutable() : null;
   }

   private static boolean mayUseWhileFocused(BlockPos pos) {
      FocusController focus = FocusController.get();
      return !focus.isActive() || focus.isExiting() && focus.station() != null && focus.station().pos().equals(pos);
   }

   public static boolean mayOpen(LocalPlayer player, StationType type, BlockPos pos, BlockState state) {
      return mayOpen(player, type, pos, state, false);
   }

   private static boolean mayOpen(LocalPlayer player, StationType type, BlockPos pos, BlockState state, boolean byUse) {
      if (!player.isSpectator() && !StationTags.keepsStationsClosed(player) && !StationTags.lightsBlock(player, state) && opens(player, type, pos, state)) {
         boolean anyReach = byUse && type.authority() == Authority.MENU;
         if (!anyReach && SubLevels.distanceSqr(player.level(), pos, player.getEyePosition()) > type.reach() * type.reach()) {
            return false;
         } else if (type.authority() == Authority.MENU) {
            return MenuSession.get().answeredElsewhere(pos, state)
               ? false
               : !player.isSecondaryUseActive() || player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
         } else {
            return type.authority() != Authority.SERVER || ClientPlatform.INSTANCE.serverHasChannel() && ClientStations.get().serverHas(type);
         }
      } else {
         return false;
      }
   }

   private static boolean opens(LocalPlayer player, StationType type, BlockPos pos, BlockState state) {
      try {
         return type.openCondition().test(player, pos, state);
      } catch (RuntimeException e) {
         if (FAILED_CONDITIONS.add(type.id())) {
            StationsMod.LOGGER.error("Open condition of station {} failed at {}", new Object[]{type.id(), pos, e});
         }

         return false;
      }
   }

   private static ClientStation prepare(LocalPlayer player, StationType type, BlockPos pos, BlockState state) {
      Vec3 from = SubLevels.toLevel(player.level(), pos, player.position(), true);
      Direction towardsPlayer = Direction.getApproximateNearest(from.x - pos.getX() - 0.5, 0.0, from.z - pos.getZ() - 0.5);
      if (!towardsPlayer.getAxis().isHorizontal()) {
         towardsPlayer = player.getDirection().getOpposite();
      }

      ClientStation station = ClientStations.get().getOrCreate(type, pos, type.orientation().resolve(state, towardsPlayer));
      float turn = 0.0F;
      double dx = player.getX() - pos.getX() - 0.5;
      double dz = player.getZ() - pos.getZ() - 0.5;
      if (type.orientation() == StationType.Orientation.PLAYER_FREE && dx * dx + dz * dz > 1.0E-4) {
         float exact = (float)Math.toDegrees(Math.atan2(dx, -dz));
         turn = Mth.wrapDegrees(exact - ClientStation.yaw(station.facing()));
      }

      station.setTurn(turn);
      station.setSeat(type.nearestSeat(pos, station.facing(), from, seat -> true).map(seat -> seat.id()).orElse(null));
      return station;
   }

   public static boolean goOver(BlockPos pos, float seconds) {
      LocalPlayer player = Minecraft.getInstance().player;
      FocusController focus = FocusController.get();
      if (player != null && (focus.isInteractive() || focus.isGoingOver()) && focus.canGoOver()) {
         BlockState state = player.level().getBlockState(pos);
         StationType type = StationRegistry.find(state).orElse(null);
         if (type != null
            && type.anchor().resolve(player.level(), pos, state).equals(pos)
            && mayOpen(player, type, pos, state)
            && joinsNeighbors(focus.station().type(), type)) {
            boolean server = type.authority() == Authority.SERVER;
            boolean menu = type.authority() == Authority.MENU;
            Authority leftAuthority = focus.station().type().authority();
            if (leftAuthority == Authority.SERVER && !server) {
               ClientPlatform.INSTANCE.sendToServer(new Packets.Close());
            }

            if (leftAuthority == Authority.MENU) {
               MenuSession.get().leave(focus.station());
            }

            ClientStation station = prepare(player, type, pos, state);
            if (server) {
               ClientPlatform.INSTANCE.sendToServer(new Packets.Open(pos));
            }

            if (menu) {
               MenuSession.get().useNext(station, () -> useForMenu(player, pos));
            }

            focus.goOver(station, server || menu, seconds);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void useForMenu(LocalPlayer player, BlockPos pos) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.gameMode != null && minecraft.player == player) {
         Vec3 eye = player.getEyePosition();
         Vec3 center = Vec3.atCenterOf(pos);
         Direction face = Direction.getApproximateNearest(eye.x - center.x, eye.y - center.y, eye.z - center.z);
         Vec3 at = center.add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
         usingForMenu = true;

         try {
            minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(at, face, pos, false));
         } finally {
            usingForMenu = false;
         }
      }
   }

   public static boolean joinsNeighbors(StationType from, StationType to) {
      return true;
   }

   public static InteractionResult onUseItem(LocalPlayer player, InteractionHand hand) {
      if (!StationRegistry.hasHeld()) {
         return null;
      } else {
         ItemStack stack = player.getItemInHand(hand);
         StationType type = StationRegistry.findHeld(stack).orElse(null);
         if (type == null || !mayOpenHeld(player, type, hand, stack, false)) {
            return null;
         } else if (FocusController.get().isActive()) {
            return InteractionResult.CONSUME;
         } else {
            return openHeld(player, type, hand) ? InteractionResult.CONSUME : null;
         }
      }
   }

   public static boolean openHeld(LocalPlayer player, InteractionHand hand, boolean offered) {
      ItemStack stack = player.getItemInHand(hand);
      StationType type = StationRegistry.findHeld(stack).orElse(null);
      return type != null && !FocusController.get().isActive() && mayOpenHeld(player, type, hand, stack, offered) && openHeld(player, type, hand);
   }

   private static boolean mayOpenHeld(LocalPlayer player, StationType type, InteractionHand hand, ItemStack stack, boolean offered) {
      if (player.isSpectator() || type.authority() == Authority.MENU) {
         return false;
      }

      if (!offered) {
         try {
            if (!type.heldOpenCondition().test(player, hand, stack)) {
               return false;
            }
         } catch (RuntimeException e) {
            if (FAILED_CONDITIONS.add(type.id())) {
               StationsMod.LOGGER.error("Open condition of held station {} failed", type.id(), e);
            }

            return false;
         }
      }

      return type.authority() != Authority.SERVER || ClientPlatform.INSTANCE.serverHasChannel() && ClientStations.get().serverHas(type);
   }

   private static boolean openHeld(LocalPlayer player, StationType type, InteractionHand hand) {
      SceneDefinition scene = SceneLibrary.INSTANCE.scene(type.scene());
      if (scene == null) {
         StationsMod.LOGGER.warn("Held station {} has no scene {}", type.id(), type.scene());
         return false;
      }

      CameraRig rig = scene.camera().forHeld();
      float yaw = Mth.wrapDegrees(player.getYRot());
      HeldFrame frame = HeldFrame.placing(player.getId(), hand, player.getEyePosition(), yaw, new Vector3f(rig.position()), BlockPos.ZERO);
      BlockPos middle = BlockPos.containing(frame.toWorld(BlockPos.ZERO, new Vector3f(rig.target())));
      BlockPos key = freeCell(player, middle);
      if (key == null) {
         return false;
      }

      frame = frame.rekeyed(BlockPos.ZERO, key);
      ClientStation station = ClientStations.get().getOrCreateHeld(type, key, frame);
      boolean server = type.authority() == Authority.SERVER;
      if (server) {
         ClientPlatform.INSTANCE.sendToServer(new Packets.OpenHeld(key, frame));
      }

      FocusController.get().begin(station, server);
      return true;
   }

   private static BlockPos freeCell(LocalPlayer player, BlockPos middle) {
      BlockPos[] tries = new BlockPos[]{middle, middle.above(), middle.below(), middle.north(), middle.south(), middle.east(), middle.west(), middle.above(2)};

      for (BlockPos cell : tries) {
         if (ClientStations.get().at(cell) == null && StationRegistry.find(player.level().getBlockState(cell)).isEmpty()) {
            return cell;
         }
      }

      return null;
   }

   public static InteractionResult onInteractEntity(LocalPlayer player, InteractionHand hand, Entity entity) {
      if (StationRegistry.hasEntity() && hand == InteractionHand.MAIN_HAND && !player.isSpectator() && entity != null && !EntityUse.isUsing()) {
         StationType type = StationRegistry.findEntity(player, entity, (failed, e) -> {
            if (FAILED_CONDITIONS.add(failed.id())) {
               StationsMod.LOGGER.error("Open condition of entity station {} failed", failed.id(), e);
            }
         }).orElse(null);
         if (type == null || !mayOpenEntity(type)) {
            return null;
         } else if (FocusController.get().isActive()) {
            return InteractionResult.CONSUME;
         } else {
            return openEntity(player, entity, type) ? InteractionResult.CONSUME : null;
         }
      } else {
         return null;
      }
   }

   public static boolean openEntity(LocalPlayer player, Entity entity, Identifier typeId) {
      StationType type = StationRegistry.byId(typeId).orElse(null);
      return entity != null
         && type != null
         && type.matchesEntity(entity)
         && !FocusController.get().isActive()
         && mayOpenEntity(type)
         && openEntity(player, entity, type);
   }

   private static boolean mayOpenEntity(StationType type) {
      return type.authority() != Authority.MENU && !Hands.isActive()
         ? type.authority() != Authority.SERVER
            || ClientPlatform.INSTANCE.serverHasChannel() && ClientStations.get().serverHas(type) && ClientStations.get().serverHasFeature(16)
         : false;
   }

   private static boolean openEntity(LocalPlayer player, Entity entity, StationType type) {
      return openEntityStation(player, entity, type) != null;
   }

   public static ClientStation openMount(LocalPlayer player, Entity entity) {
      if (StationRegistry.hasEntity() && entity != null && !player.isSpectator() && !FocusController.get().isActive()) {
         StationType type = StationRegistry.findMount(player, entity, (failed, e) -> {
            if (FAILED_CONDITIONS.add(failed.id())) {
               StationsMod.LOGGER.error("Open condition of entity station {} failed", failed.id(), e);
            }
         }).orElse(null);
         if (type == null) {
            return null;
         }

         if (Hands.isActive()) {
            ClientStation station = placeEntityStation(player, entity, type);
            if (station != null) {
               HandsSession.begin(station, true);
            }

            return station;
         } else {
            return openEntityStation(player, entity, type);
         }
      } else {
         return null;
      }
   }

   public static Entity mountAtHand(LocalPlayer player, Vec3 hand) {
      if (StationRegistry.hasEntity() && !player.isSpectator() && !FocusController.get().isActive()) {
         AABB around = new AABB(hand, hand).inflate(0.1);

         for (Entity entity : player.level().getEntities(player, around, candidate -> candidate instanceof HasCustomInventoryScreen)) {
            if (entity != player.getVehicle()
               && !entity.isVehicle()
               && entity.getBoundingBox().inflate(0.1).contains(hand)
               && !(entity instanceof AbstractHorse horse && (!horse.isTamed() || horse.isBaby()))
               && (ClientStations.get().atEntity(entity.getId()) == null || !ClientStations.get().atEntity(entity.getId()).isInSession())
               && !(entity.getBoundingBox().distanceToSqr(player.getEyePosition()) > 9.0)
               && StationRegistry.hasMount(entity)) {
               return entity;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static void openMountByHand(LocalPlayer player, Entity entity) {
      player.connection
         .send(new ServerboundInteractPacket(entity.getId(), InteractionHand.MAIN_HAND, entity.getBoundingBox().getCenter().subtract(entity.position()), true));
      if (!player.isShiftKeyDown()) {
         player.connection.send(new ServerboundPlayerInputPacket(player.input.keyPresses));
      }

      player.swing(InteractionHand.MAIN_HAND);
   }

   private static ClientStation openEntityStation(LocalPlayer player, Entity entity, StationType type) {
      ClientStation station = placeEntityStation(player, entity, type);
      if (station != null) {
         FocusController.get().begin(station, type.authority() == Authority.SERVER);
      }

      return station;
   }

   private static ClientStation placeEntityStation(LocalPlayer player, Entity entity, StationType type) {
      if (player.getEyePosition().distanceToSqr(entity.getBoundingBox().getCenter()) > type.reach() * type.reach()) {
         return null;
      }

      if (SceneLibrary.INSTANCE.scene(type.scene()) == null) {
         StationsMod.LOGGER.warn("Entity station {} has no scene {}", type.id(), type.scene());
         return null;
      }

      ClientStation open = ClientStations.get().atEntity(entity.getId());
      BlockPos key;
      EntityFrame frame;
      if (open != null && open.isInSession()) {
         if (open.type() != type) {
            return null;
         }

         key = open.pos();
         frame = open.entityFrame();
      } else {
         key = freeCell(player, EntityFrame.cellOf(entity));
         if (key == null) {
            return null;
         }

         frame = EntityFrame.of(entity, key);
      }

      ClientStation station = ClientStations.get().getOrCreateEntity(type, key, frame);
      boolean server = type.authority() == Authority.SERVER;
      if (server) {
         ClientPlatform.INSTANCE.sendToServer(new Packets.OpenEntity(key, type.id(), entity.getId()));
      }

      return station;
   }

   public static boolean isCameraActive() {
      return FocusController.get().isActive() && Minecraft.getInstance().player != null;
   }
}
