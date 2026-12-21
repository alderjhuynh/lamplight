package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.client.TrackedHand;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.api.station.Authority;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStations;
import com.aura.lamplight.ambrosia.stations.impl.client.StationsClientRuntime;
import com.aura.lamplight.ambrosia.stations.impl.client.book.BookMemory;
import com.aura.lamplight.ambrosia.stations.impl.client.menu.MenuSession;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class HandsSession {
   private static final double OPEN_WITHIN = 0.5;
   private static final double SWITCH_NEARER = 0.15;
   private static final boolean[] SWITCH_WAS_CLOSED = new boolean[InteractionHand.values().length];
   private static final double STEPPED_AWAY = 2.0;
   private static final int LEFT_TICKS = 10;
   private static final double LEFT_BEYOND = 3.5;
   private static final int REFUSED_TICKS = 60;
   private static ClientStation station;
   private static boolean confirmed;
   private static final Map<BlockPos, ClientStation> BESIDE = new LinkedHashMap<>();
   private static final Set<BlockPos> BESIDE_WAITING = new HashSet<>();
   private static final double GROUP_WITHIN = 1.5;
   private static final double BESIDE_LEFT_BEYOND = 2.6;
   private static final int JOIN_EVERY = 5;
   private static int joinIn;
   private static final Map<BlockPos, StationType> WAITING_MENUS = new HashMap<>();
   private static final double WAKE_WITHIN = 0.1;
   private static final int WAKE_TICKS = 4;
   private static BlockPos wakingAt;
   private static int wakingFor;
   private static final Map<BlockPos, Integer> REFUSED = new HashMap<>();
   private static final double PANEL_LEFT = 1.0;
   private static final double PANEL_NEARER = 0.55;
   private static final double PANEL_BELOW_EYES = 0.3;
   private static final float PANEL_SIZE = 2.2F;
   private static final double PANEL_LEAN = Math.toRadians(25.0);
   private static final HandHold[] HELD = new HandHold[InteractionHand.values().length];
   private static final Map<NodeInstance, ClientStation> OUT = new HashMap<>();
   private static final Map<NodeInstance, ClientStation> PUT_ASIDE = new HashMap<>();
   private static final Set<NodeInstance> HUNG = new HashSet<>();
   private static final boolean[] USED = new boolean[InteractionHand.values().length];
   private static InteractionHand pointing = InteractionHand.MAIN_HAND;
   private static final boolean[] WAS_CLOSED = new boolean[InteractionHand.values().length];
   private static InteractionHand carriedOver;
   private static Vec3 cameAt;
   private static Vec3 cameAhead;
   private static final double STEP_NEARER = 0.3;
   private static final double STEP_WITHIN = 1.6;
   private static final double STEP_FACING = Math.cos(Math.toRadians(50.0));
   private static final int STEP_TICKS = 8;
   private static BlockPos steppingTo;
   private static int steppingFor;
   private static boolean pausedBefore;
   private static BlockPos resumeMenu;
   private static final float DOT = 0.016F;
   private static final float LINE = 0.0025F;
   private static final int DOT_COLOR = -251658241;
   private static final int LINE_COLOR = 1895825407;

   private HandsSession() {
   }

   public static ClientStation station() {
      return station;
   }

   public static boolean isAt(ClientStation candidate) {
      if (candidate == null) {
         return false;
      } else {
         return candidate == station ? confirmed : BESIDE.get(candidate.pos()) == candidate && !BESIDE_WAITING.contains(candidate.pos());
      }
   }

   public static boolean isOpen(BlockPos pos) {
      return station != null && station.pos().equals(pos) || BESIDE.containsKey(pos);
   }

   public static boolean workAt(BlockPos pos) {
      if (WAITING_MENUS.remove(pos) != null) {
         return false;
      }

      ClientStation beside = BESIDE.get(pos);
      if (beside == null) {
         return false;
      }

      makeWorked(beside);
      return true;
   }

   public static ClientStation openAt(BlockPos pos) {
      if (station != null && confirmed && station.pos().equals(pos)) {
         return station;
      }

      ClientStation beside = BESIDE.get(pos);
      return beside != null && !BESIDE_WAITING.contains(pos) ? beside : null;
   }

   public static ClientStation stationAt(Vec3 point) {
      ClientStation best = station != null && confirmed ? station : null;
      if (BESIDE.isEmpty()) {
         return best;
      }

      double nearest = best == null ? Double.MAX_VALUE : distanceToBlock(point, best.pos());

      for (ClientStation other : BESIDE.values()) {
         double distance = distanceToBlock(point, other.pos());
         if (!BESIDE_WAITING.contains(other.pos()) && distance < nearest - 0.001) {
            nearest = distance;
            best = other;
         }
      }

      return best;
   }

   public static boolean hidesPanel(ClientStation target, NodeInstance node) {
      return node.isPointedAt() && target != station && BESIDE.get(target.pos()) == target;
   }

   public static String describeBeside() {
      StringBuilder text = new StringBuilder("beside");

      for (ClientStation other : BESIDE.values()) {
         text.append(' ')
            .append(other.type().id())
            .append('@')
            .append(other.pos().toShortString())
            .append(BESIDE_WAITING.contains(other.pos()) ? "(waiting)" : "")
            .append(other.isFocused() ? "" : "(unfocused)");
      }

      WAITING_MENUS.forEach((pos, type) -> text.append(" menu-waits ").append(type.id()).append('@').append(pos.toShortString()));
      return text.toString();
   }

   private static boolean canGroup(StationType type) {
      return type.authority() != Authority.SERVER || groups();
   }

   public static boolean groups() {
      return ClientPlatform.INSTANCE.serverHasChannel() && ClientStations.get().serverHasFeature(8);
   }

   public static Packets.ClientPacket openMessage(BlockPos pos) {
      return !groups() || station == null && BESIDE.isEmpty() ? new Packets.Open(pos) : new Packets.Join(pos);
   }

   public static void begin(ClientStation target, boolean awaitServer) {
      if (station == null || !station.pos().equals(target.pos())) {
         WAITING_MENUS.remove(target.pos());
         if (BESIDE.containsKey(target.pos())) {
            makeWorked(BESIDE.get(target.pos()));
         } else {
            if (station != null) {
               if (canGroup(station.type()) && canGroup(target.type())) {
                  stepAside();
               } else {
                  end(true);
               }
            }

            station = target;
            confirmed = !awaitServer;
            if (confirmed) {
               station.setFocusedInternal(true);
            }
         }
      }
   }

   public static Optional<Vector3f> pointOn(ClientStation target, float height) {
      HandPose pose = Hands.pose(pointing);
      if (pose == null) {
         pose = Hands.pose(other(pointing));
      }

      if (pose != null && Hands.isNear(target, pose)) {
         if (HELD[pointing.ordinal()] instanceof HandCarry carry && Hands.pose(pointing) != null) {
            Vector3fc end = carry.carried().carryPosition();
            return Optional.of(new Vector3f(end.x(), height, end.z()));
         } else {
            Vector3f palm = Hands.palmAt(target, pose, new Matrix4f());
            return Optional.of(palm.set(palm.x, height, palm.z));
         }
      } else {
         return Optional.empty();
      }
   }

   public static Optional<Vector3f> pointOnNode(ClientStation target, NodeInstance node, float height) {
      HandPose pose = Hands.pose(pointing);
      if (pose != null && Hands.isNear(target, pose)) {
         Matrix4f toStation = new Matrix4f();
         Vector3f palm = Hands.palmAt(target, pose, toStation);
         Vector3f on = node.isPointedAt() ? Hands.pressOn(node, palm) : null;
         if (on != null) {
            return Optional.of(on.set(on.x, height, on.z));
         }

         Vector3f direction = toStation.transformDirection(pose.direction()).normalize();
         Matrix4f inverse = new Matrix4f(node.pickMatrix()).invert();
         Vector3f origin = inverse.transformPosition(palm);
         inverse.transformDirection(direction);
         float t = Math.abs(direction.y) < 1.0E-5F ? -1.0F : (height - origin.y) / direction.y;
         return Optional.of(t > 0.0F ? direction.mul(t).add(origin) : origin.set(origin.x, height, origin.z));
      } else {
         return Optional.empty();
      }
   }

   public static boolean isPointerHeld() {
      return Hands.isClosed(pointing);
   }

   public static boolean reaches(InteractionHand hand) {
      HandPose pose = Hands.pose(hand);
      return pose != null
         && (
            HELD[hand.ordinal()] != null
               || HandProps.wants(hand)
               || HandPull.aims(hand)
               || Hands.touch(pose) != null
               || HandTray.isAtHandle(hand)
               || wantedBy(hand)
               || station != null && confirmed && (Hands.pointedAt(station, pose) != null || panelAt(pose) != null)
         );
   }

   private static boolean wantedBy(InteractionHand hand) {
      if (station != null && confirmed && station.handWanted(hand)) {
         return true;
      }

      for (ClientStation beside : BESIDE.values()) {
         if (!BESIDE_WAITING.contains(beside.pos()) && beside.handWanted(hand)) {
            return true;
         }
      }

      return false;
   }

   public static Optional<TrackedHand> mainHand(ClientStation target) {
      return hand(target, workingHand());
   }

   public static Optional<TrackedHand> hand(ClientStation target, InteractionHand hand) {
      LocalPlayer player = Minecraft.getInstance().player;
      HandPose pose = Hands.pose(hand);
      if (pose != null && player != null) {
         Matrix4f toStation = new Matrix4f();
         Vector3f palm = Hands.palmAt(target, pose, toStation);
         Vector3f along = HandProps.heldDirection(hand, pose);
         Vector3f direction = toStation.transformDirection(along != null ? along : pose.direction()).normalize();
         ItemStack held = HandProps.heldStack(hand);
         return Optional.of(new TrackedHand(palm, direction, held.isEmpty() ? player.getItemInHand(hand) : held, Hands.isClosed(hand)));
      } else {
         return Optional.empty();
      }
   }

   private static InteractionHand workingHand() {
      return HandProps.heldStack(InteractionHand.MAIN_HAND).isEmpty() && !HandProps.heldStack(InteractionHand.OFF_HAND).isEmpty()
         ? InteractionHand.OFF_HAND
         : InteractionHand.MAIN_HAND;
   }

   public static void pulseWorking(ClientStation target, float seconds, float strength) {
      if (isAt(target)) {
         Hands.pulse(workingHand(), seconds, Math.max(0.0F, Math.min(1.0F, strength)));
      }
   }

   public static void feelWorking(ClientStation target, InteractionHand hand, HandFeel feel, float share) {
      if (isAt(target)) {
         Hands.feel(hand == null ? workingHand() : hand, feel, share);
      }
   }

   public static boolean isConfirmed() {
      return station != null && confirmed;
   }

   public static void leaveFor(BlockPos pos, StationType type) {
      if (!isOpen(pos)) {
         boolean together = canGroup(type);

         for (ClientStation open : opened()) {
            together &= canGroup(open.type());
         }

         if (!together) {
            end(true);
         } else {
            if (type.authority() == Authority.MENU) {
               for (ClientStation open : opened()) {
                  if (open.type().authority() == Authority.MENU) {
                     waitForMenu(open);
                  }
               }
            }
         }
      }
   }

   private static void waitForMenu(ClientStation open) {
      leaveOne(open, true);
      REFUSED.remove(open.pos());
      WAITING_MENUS.put(open.pos().immutable(), open.type());
   }

   public static void menusGiveWay() {
      for (ClientStation open : opened()) {
         if (open.type().authority() == Authority.MENU && !WAITING_MENUS.containsKey(open.pos())) {
            waitForMenu(open);
         }
      }
   }

   public static void confirm(ClientStation target) {
      if (station != null && station.pos().equals(target.pos())) {
         station = target;
         if (!confirmed) {
            confirmed = true;
            station.setFocusedInternal(true);
         }
      } else if (BESIDE.containsKey(target.pos())) {
         BESIDE.put(target.pos(), target);
         if (BESIDE_WAITING.remove(target.pos())) {
            target.setFocusedInternal(true);
         }
      }
   }

   public static void closedByServer(BlockPos pos) {
      ClientStation left = station != null && station.pos().equals(pos) ? station : BESIDE.get(pos);
      if (left != null) {
         REFUSED.put(pos.immutable(), 60);
         leaveOne(left, false);
      }
   }

   public static void join(ClientStation target, boolean awaitServer) {
      if (!isOpen(target.pos())) {
         BESIDE.put(target.pos().immutable(), target);
         if (awaitServer) {
            BESIDE_WAITING.add(target.pos().immutable());
         } else {
            target.setFocusedInternal(true);
         }
      }
   }

   private static List<ClientStation> opened() {
      List<ClientStation> all = new ArrayList<>();
      if (station != null) {
         all.add(station);
      }

      all.addAll(BESIDE.values());
      return all;
   }

   private static void stepAside() {
      ClientStation before = station;
      if (before != null) {
         putPanelsAway();
         station = null;
         BESIDE.put(before.pos(), before);
         if (!confirmed) {
            BESIDE_WAITING.add(before.pos());
         }

         confirmed = false;
      }
   }

   private static void makeWorked(ClientStation target) {
      if (target != station && BESIDE.get(target.pos()) == target) {
         boolean in = !BESIDE_WAITING.remove(target.pos());
         BESIDE.remove(target.pos());
         stepAside();
         station = target;
         confirmed = in;
      }
   }

   private static void putPanelsAway() {
      for (int i = 0; i < HELD.length; i++) {
         if (HELD[i] instanceof HandPanel) {
            HELD[i].cancel();
            HELD[i] = null;
         }
      }

      for (NodeInstance node : HUNG) {
         if (OUT.remove(node) != null) {
            node.goHome();
         }
      }

      HUNG.clear();
      cameAt = null;
   }

   private static boolean belongs(ClientStation target, NodeInstance node) {
      if (target.scene() != null && node != null) {
         for (NodeInstance each : target.scene().nodes()) {
            if (each == node) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void frame() {
      for (InteractionHand hand : InteractionHand.values()) {
         HandHold grab = HELD[hand.ordinal()];
         HandPose pose = grab == null ? null : Hands.pose(hand);
         if (pose != null) {
            grab.follow(pose);
         }
      }
   }

   static boolean offerLetGo(InteractionHand hand, ItemStack stack) {
      if (station != null && confirmed && station.handLetGo(hand, stack)) {
         return true;
      }

      for (ClientStation beside : List.copyOf(BESIDE.values())) {
         if (!BESIDE_WAITING.contains(beside.pos()) && beside.handLetGo(hand, stack)) {
            return true;
         }
      }

      return false;
   }

   public static boolean isBusy(InteractionHand hand) {
      return HELD[hand.ordinal()] != null || USED[hand.ordinal()];
   }

   public static boolean holds(ClientStation at, String node) {
      for (HandHold grab : HELD) {
         if (grab != null && grab.node() != null && grab.node().id().equals(node) && grab.node().scene() == at.scene()) {
            return true;
         }
      }

      return false;
   }

   public static NodeInstance held(InteractionHand hand) {
      HandHold grab = HELD[hand.ordinal()];
      return grab == null ? null : grab.node();
   }

   private static void hangPanels(LocalPlayer player) {
      if (confirmed && station.scene() != null) {
         if (cameAt == null) {
            Vec3 block = Vec3.atCenterOf(station.pos());
            Vec3 eye = player.getEyePosition();
            Vec3 ahead = new Vec3(block.x - eye.x, 0.0, block.z - eye.z);
            cameAhead = ahead.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, player.getYRot()) : ahead.normalize();
            cameAt = new Vec3(block.x, eye.y, block.z);
         }

         for (NodeInstance node : station.scene().nodes()) {
            if (node.isPointedAt() && !node.isByHand() && HUNG.add(node)) {
               HandsSession.Kept kept = HandsSession.Kept.parse(BookMemory.get(keyOf(node)));
               if (kept != null) {
                  Vec3 at = cameAt.add(rightOf(cameAhead).scale(kept.place().x)).add(0.0, kept.place().y, 0.0).add(cameAhead.scale(kept.place().z));
                  Quaternionf turn = new Quaternionf().rotationY(cameYaw() - stationYaw()).mul(kept.turn());
                  node.standAt(toStation(at), turn, kept.size());
                  OUT.put(node, station);
               } else {
                  Vec3 eye = player.getEyePosition();
                  Vec3 right = rightOf(cameAhead);
                  Vec3 at = cameAt.subtract(0.0, 0.3, 0.0).subtract(right.scale(1.0)).subtract(cameAhead.scale(0.55));
                  Vec3 level = new Vec3(eye.x - at.x, 0.0, eye.z - at.z).normalize();
                  Vec3 left = level.cross(new Vec3(0.0, 1.0, 0.0));
                  Vec3 face = level.scale(Math.cos(PANEL_LEAN)).add(0.0, Math.sin(PANEL_LEAN), 0.0);
                  Matrix4f toStation = station.stationToWorld(new Matrix4f()).invert();
                  Vector3f x = toStation.transformDirection(new Vector3f((float)left.x, 0.0F, (float)left.z)).normalize();
                  Vector3f y = toStation.transformDirection(new Vector3f((float)face.x, (float)face.y, (float)face.z)).normalize();
                  Vector3f z = new Vector3f(x).cross(y);
                  node.standAt(toStation(at), new Quaternionf().setFromNormalized(new Matrix3f(x, y, z)), 2.2F);
                  OUT.put(node, station);
               }
            }
         }
      }
   }

   static void keep(ClientStation at, NodeInstance node) {
      if (at == station && cameAt != null) {
         BlockPos pos = station.pos();
         Vector3f place = station.stationToWorld(new Matrix4f()).transformPosition(new Vector3f(node.carryPosition()));
         Vec3 from = new Vec3(place.x + pos.getX(), place.y + pos.getY(), place.z + pos.getZ()).subtract(cameAt);
         Vec3 measured = new Vec3(from.dot(rightOf(cameAhead)), from.y, from.dot(cameAhead));
         Quaternionf turn = new Quaternionf().rotationY(stationYaw() - cameYaw()).mul(node.standTurn());
         BookMemory.put(keyOf(node), new HandsSession.Kept(measured, turn, node.standSize()).text());
      }
   }

   private static NodeInstance panelAt(HandPose pose) {
      if (station != null && confirmed && station.scene() != null) {
         Vector3f palm = Hands.palmAt(station, pose, new Matrix4f());

         for (NodeInstance node : station.scene().nodes()) {
            if (node.isPointedAt() && node.isByHand() && node.isVisible() && Hands.isOn(node, palm)) {
               return node;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static String keyOf(NodeInstance node) {
      return "hands." + station.type().id() + "#" + node.id();
   }

   private static Vec3 rightOf(Vec3 ahead) {
      return new Vec3(-ahead.z, 0.0, ahead.x);
   }

   private static Vector3f toStation(Vec3 world) {
      BlockPos pos = station.pos();
      return station.stationToWorld(new Matrix4f())
         .invert()
         .transformPosition(new Vector3f((float)(world.x - pos.getX()), (float)(world.y - pos.getY()), (float)(world.z - pos.getZ())));
   }

   private static float stationYaw() {
      Vector3f ahead = station.stationToWorld(new Matrix4f()).transformDirection(new Vector3f(0.0F, 0.0F, 1.0F));
      return (float)Math.atan2(ahead.x, ahead.z);
   }

   private static float cameYaw() {
      return (float)Math.atan2(cameAhead.x, cameAhead.z);
   }

   public static void render(PoseStack poseStack, SceneBuffers buffers, Vec3 camera) {
      if (station != null && confirmed) {
         VertexConsumer lines = buffers.getBuffer(RenderTypes.debugQuads());
         Matrix4f pose = poseStack.last().pose();

         for (InteractionHand hand : InteractionHand.values()) {
            HandPose at = Hands.pose(hand);
            if (at != null && HELD[hand.ordinal()] == null && !HandProps.holds(hand) && !HandTray.isAtStack(hand)) {
               Hands.Touch far = Hands.pointedAt(station, at);
               if (far != null) {
                  Vec3 from = at.position().subtract(camera);
                  Vec3 to = station.toWorld(far.point().x, far.point().y, far.point().z).subtract(camera);
                  Vec3 along = to.subtract(from);
                  if (!(along.lengthSqr() < 1.0E-6)) {
                     to = to.subtract(along.normalize().scale(0.004));
                     Vec3 side = along.cross(to).normalize();
                     Vec3 rise = side.cross(to.normalize());
                     ribbon(lines, pose, from.add(along.scale(0.15)), to, side.scale(0.0025F), 1895825407);
                     ribbon(lines, pose, to.subtract(rise.scale(0.016F)), to.add(rise.scale(0.016F)), side.scale(0.016F), -251658241);
                  }
               }
            }
         }
      }
   }

   private static void ribbon(VertexConsumer buffer, Matrix4f pose, Vec3 from, Vec3 to, Vec3 half, int color) {
      Vec3[] corners = new Vec3[]{from.subtract(half), from.add(half), to.add(half), to.subtract(half)};

      for (int turn = 0; turn < 2; turn++) {
         for (int i = 0; i < 4; i++) {
            Vec3 corner = corners[turn == 0 ? i : 3 - i];
            buffer.addVertex(pose, (float)corner.x, (float)corner.y, (float)corner.z).setColor(color);
         }
      }
   }

   private static void grips(LocalPlayer player) {
      if (station != null && confirmed) {
         HandPose mine = Hands.pose(pointing);
         HandPose theirs = Hands.pose(other(pointing));
         if ((mine == null || Hands.pointedAt(station, mine) == null)
            && theirs != null
            && Hands.pointedAt(station, theirs) != null
            && HELD[pointing.ordinal()] == null) {
            pointing = other(pointing);
         }
      }

      for (InteractionHand hand : InteractionHand.values()) {
         HandHold grab = HELD[hand.ordinal()];
         HandPose pose = Hands.pose(hand);
         if (grab != null) {
            if (pose == null) {
               grab.cancel();
               HELD[hand.ordinal()] = null;
            } else if (!Hands.isClosed(hand)) {
               grab.release();
               HELD[hand.ordinal()] = null;
            }

            WAS_CLOSED[hand.ordinal()] = Hands.isClosed(hand);
         } else {
            boolean closed = Hands.isClosed(hand);
            boolean shut = closed && !WAS_CLOSED[hand.ordinal()];
            WAS_CLOSED[hand.ordinal()] = closed;
            if (shut && pose != null && !HandProps.holds(hand) && !HandProps.passes(hand) && !HandTray.isAtStack(hand)) {
               if (HandTray.grabHandle(hand, pose)) {
                  USED[hand.ordinal()] = true;
                  Hands.feel(hand, HandFeel.POP);
               } else {
                  pointing = hand;
                  NodeInstance panel = panelAt(pose);
                  if (panel != null) {
                     USED[hand.ordinal()] = true;
                     if (panel != held(other(hand))) {
                        HELD[hand.ordinal()] = new HandPanel(station, panel, pose);
                        Hands.feel(hand, HandFeel.POP);
                     }
                  } else {
                     Hands.Touch touch = Hands.touch(pose);
                     HandHold passed = HELD[other(hand).ordinal()];
                     if (touch != null && isAt(touch.station()) && passed != null && passed.covers(touch.node())) {
                        if (passed.retake(pose)) {
                           HELD[hand.ordinal()] = passed;
                           HELD[other(hand).ordinal()] = null;
                           USED[hand.ordinal()] = true;
                           Hands.feel(hand, HandFeel.POP);
                           Hands.feel(other(hand), HandFeel.TICK);
                        }
                     } else {
                        ClientStation own = touch != null && isAt(touch.station()) ? touch.station() : (station != null && confirmed ? station : null);
                        if (own != null && own.handGrip(hand, touch != null && touch.station() == own ? touch.node().id() : null)) {
                           USED[hand.ordinal()] = true;
                           if (own != station) {
                              makeWorked(own);
                           }
                        } else {
                           if ((touch == null || !isAt(touch.station()) || !isWorked(touch.node())) && station != null && confirmed) {
                              Hands.Touch far = Hands.pointedAt(station, pose);
                              if (far != null) {
                                 USED[hand.ordinal()] = true;
                                 station.onEvent(new SceneEvent.Click(far.node().id(), 0));
                                 Hands.feel(hand, HandFeel.CLICK);
                                 continue;
                              }
                           }

                           if (touch != null && WAITING_MENUS.containsKey(touch.station().pos())) {
                              USED[hand.ordinal()] = true;
                              if (StationsClientRuntime.openByHand(player, touch.station().pos())) {
                                 carriedOver = hand;
                                 WAS_CLOSED[hand.ordinal()] = false;
                              }

                              return;
                           }

                           if (touch != null && isAt(touch.station())) {
                              if (touch.station() != station) {
                                 makeWorked(touch.station());
                              }

                              USED[hand.ordinal()] = true;
                              NodeDefinition definition = touch.node().definition();
                              HandFeel felt = HandFeel.POP;
                              HandJoint joint = definition.joint().isPresent()
                                 ? HandJoint.grip(touch.station(), touch.node(), definition.joint().get(), pose)
                                 : null;
                              if (joint != null) {
                                 HELD[hand.ordinal()] = joint;
                              } else if (definition.control().isPresent()) {
                                 HELD[hand.ordinal()] = HandControl.press(touch.station(), touch.node(), definition.control().get(), pose);
                                 felt = HELD[hand.ordinal()] == null ? HandFeel.CLICK : HandFeel.POP;
                              } else if (definition.grabbable().isPresent()) {
                                 HELD[hand.ordinal()] = new HandGrab(touch.station(), touch.node(), definition.grabbable().get(), pose);
                              } else if (definition.strokes()) {
                                 HandCarry carry = new HandCarry(touch.station(), touch.node(), pose);
                                 HELD[hand.ordinal()] = carry;
                                 OUT.put(carry.carried(), touch.station());
                                 PUT_ASIDE.put(carry.carried(), touch.station());
                              } else if (hand == InteractionHand.MAIN_HAND
                                 && touch.node().placed() == null
                                 && HandItems.lay(touch.station(), touch.node(), player)) {
                                 felt = HandFeel.THUD;
                              } else if (!takeIntoFist(touch, player, hand, pose)) {
                                 touch.station().onEvent(new SceneEvent.Click(touch.node().id(), 0));
                                 felt = HandFeel.CLICK;
                              }

                              Hands.feel(hand, felt);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean takeIntoFist(Hands.Touch touch, LocalPlayer player, InteractionHand hand, HandPose pose) {
      NodeInstance from = touch.node().definition().dropZone().isPresent() ? HandItems.zoneItem(touch.station(), touch.node(), touch.palm()) : touch.node();
      HandPlace.Taken lay = from == null ? null : HandPlace.taken(touch.station(), from);
      int slot = from == null ? -1 : HandItems.takeInto(touch.station(), from, player);
      if (slot < 0) {
         return false;
      }

      HandProps.hold(player, hand, slot, HandItems.lastTaken, pose, from, lay);
      return true;
   }

   private static boolean isWorked(NodeInstance node) {
      NodeDefinition definition = node.definition();
      return definition.grabbable().isPresent() || definition.control().isPresent() || definition.strokes();
   }

   private static InteractionHand other(InteractionHand hand) {
      return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
   }

   private static void dropAll() {
      for (int i = 0; i < HELD.length; i++) {
         if (HELD[i] != null) {
            HELD[i].cancel();
            HELD[i] = null;
         }
      }
   }

   public static boolean wakeFor(LocalPlayer player, BlockPos pos) {
      if (isOpen(pos)) {
         return true;
      } else {
         return !Hands.isPaused() && !REFUSED.containsKey(pos) && !(level(player.getEyePosition(), pos) > 3.2)
            ? StationsClientRuntime.openByHand(player, pos)
            : false;
      }
   }

   private static void pause() {
      dropAll();
      HandProps.putBack();
      resumeMenu = null;

      for (ClientStation open : opened()) {
         if (open.type().authority() == Authority.MENU) {
            if (open == station) {
               resumeMenu = open.pos().immutable();
            }

            waitForMenu(open);
         }
      }

      wakingAt = null;
      steppingTo = null;
      carriedOver = null;
   }

   private static void resume(LocalPlayer player) {
      for (InteractionHand hand : InteractionHand.values()) {
         WAS_CLOSED[hand.ordinal()] = Hands.isClosed(hand);
         SWITCH_WAS_CLOSED[hand.ordinal()] = Hands.isClosed(hand);
      }

      BlockPos again = resumeMenu;
      resumeMenu = null;
      if (again == null
         || !WAITING_MENUS.containsKey(again)
         || !(level(player.getEyePosition(), again) <= 2.6)
         || !StationsClientRuntime.openByHand(player, again)) {
         if (station == null && BESIDE.isEmpty()) {
            WAITING_MENUS.clear();
         }
      }
   }

   public static void reset() {
      Arrays.fill(HELD, null);
      OUT.clear();
      PUT_ASIDE.clear();
      HUNG.clear();
      BESIDE.clear();
      BESIDE_WAITING.clear();
      WAITING_MENUS.clear();
      wakingAt = null;
      resumeMenu = null;
      pausedBefore = false;
      station = null;
      confirmed = false;
      carriedOver = null;
      cameAt = null;
      steppingTo = null;
      REFUSED.clear();
   }

   public static void tick() {
      Arrays.fill(USED, false);
      REFUSED.replaceAll((pos, ticks) -> ticks - 1);
      REFUSED.values().removeIf(ticks -> ticks <= 0);
      LocalPlayer player = Minecraft.getInstance().player;
      if (station == null || player != null && player.isAlive() && Hands.isActive()) {
         boolean paused = player != null && Hands.isActive() && Hands.isPaused();
         if (paused != pausedBefore) {
            pausedBefore = paused;
            if (paused) {
               pause();
            } else {
               resume(player);
            }
         }

         if (station != null) {
            for (ClientStation other : List.copyOf(BESIDE.values())) {
               if (!other.stillThere() || distanceFrom(other, player.getEyePosition()) > 2.6) {
                  leaveOne(other, true);
               }
            }

            if (!station.stillThere() || distanceFrom(station, player.getEyePosition()) > 3.5) {
               leaveOne(station, true);
               if (station == null) {
                  return;
               }
            }

            if (!PUT_ASIDE.isEmpty() && HELD[0] == null && HELD[1] == null) {
               PUT_ASIDE.entrySet().removeIf(entry -> {
                  if (level(player.getEyePosition(), entry.getValue().pos()) <= 2.0) {
                     return false;
                  }

                  entry.getKey().goHome();
                  return true;
               });
            }

            if (confirmed && !paused) {
               hangPanels(player);
               grips(player);
               carriedOver = null;
            }
         }

         if (station == null || !confirmed) {
            for (InteractionHand hand : InteractionHand.values()) {
               WAS_CLOSED[hand.ordinal()] = hand != carriedOver && Hands.isClosed(hand);
            }
         }

         if (player != null && Hands.isActive() && Minecraft.getInstance().gui.screen() == null) {
            if (station != null && confirmed && canGroup(station.type())) {
               if (--joinIn <= 0) {
                  joinIn = 5;
                  joinNear(player);
               }

               if (wakeByCarrying(player)) {
                  return;
               }
            } else if (station != null && confirmed && steppedOver(player)) {
               return;
            }

            for (InteractionHand hand : InteractionHand.values()) {
               HandPose pose = Hands.pose(hand);
               boolean closed = Hands.isClosed(hand);
               boolean shut = closed && !SWITCH_WAS_CLOSED[hand.ordinal()];
               SWITCH_WAS_CLOSED[hand.ordinal()] = closed;
               if (pose != null && HELD[hand.ordinal()] == null && (station == null || HELD[other(hand).ordinal()] == null)) {
                  if (station != null) {
                     Hands.Touch touch = Hands.touch(pose);
                     if (!shut
                        || USED[hand.ordinal()]
                        || HandProps.holds(hand)
                        || HandTray.isAtStack(hand)
                        || HandTray.isAt(pose.position())
                        || touch != null && touch.station() == station
                        || panelAt(pose) != null) {
                        continue;
                     }
                  }

                  double nearest = station == null ? 0.5 : Math.min(0.5, distanceToBlock(pose.position(), station.pos()) - 0.15);
                  BlockPos at = BlockPos.containing(pose.position());
                  BlockPos found = null;

                  for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                     double distance = distanceToBlock(pose.position(), pos);
                     if (distance <= nearest && !REFUSED.containsKey(pos) && !isOpen(pos) && StationsClientRuntime.opensByHand(player, pos)) {
                        nearest = distance;
                        found = pos.immutable();
                     }
                  }

                  boolean over = station != null;
                  if (found != null && StationsClientRuntime.openByHand(player, found)) {
                     if (over) {
                        carriedOver = hand;
                        WAS_CLOSED[hand.ordinal()] = false;
                     }

                     return;
                  }

                  Entity animal = found == null && shut && !HandProps.holds(hand) && !HandTray.isAtStack(hand) && !HandTray.isAt(pose.position())
                     ? StationsClientRuntime.mountAtHand(player, pose.position())
                     : null;
                  if (animal != null) {
                     menusGiveWay();
                     StationsClientRuntime.openMountByHand(player, animal);
                     USED[hand.ordinal()] = true;
                     return;
                  }
               }
            }
         }
      } else {
         end(true);
      }
   }

   static Vec3 centre(ClientStation open) {
      Entity entity = entityOf(open);
      return entity != null ? entity.getBoundingBox().getCenter() : Vec3.atCenterOf(open.pos());
   }

   private static double distanceFrom(ClientStation open, Vec3 eye) {
      Entity entity = entityOf(open);
      return entity != null ? Math.sqrt(entity.getBoundingBox().distanceToSqr(eye)) : eye.distanceTo(Vec3.atCenterOf(open.pos()));
   }

   private static Entity entityOf(ClientStation open) {
      ClientLevel level = Minecraft.getInstance().level;
      return open.isEntity() && level != null ? level.getEntity(open.entityFrame().entity()) : null;
   }

   private static void joinNear(LocalPlayer player) {
      Vec3 eye = player.getEyePosition();
      BlockPos feet = player.blockPosition();

      for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 2, 2))) {
         double dx = Math.max(Math.max(pos.getX() - eye.x, 0.0), eye.x - pos.getX() - 1.0);
         double dz = Math.max(Math.max(pos.getZ() - eye.z, 0.0), eye.z - pos.getZ() - 1.0);
         boolean within = dx * dx + dz * dz <= 2.25;
         if (WAITING_MENUS.containsKey(pos)) {
            if (!within && level(eye, pos) > 2.6 || !StationsClientRuntime.opensByHand(player, pos)) {
               WAITING_MENUS.remove(pos);
            }
         } else if (within && !isOpen(pos) && !REFUSED.containsKey(pos)) {
            StationType type = StationsClientRuntime.handStationAt(player, pos);
            if (type != null && type.authority() == Authority.MENU) {
               WAITING_MENUS.put(pos.immutable(), type);
            } else if (type != null && canGroup(type)) {
               StationsClientRuntime.joinByHand(player, pos.immutable());
            }
         }
      }

      WAITING_MENUS.keySet().removeIf(posx -> level(eye, posx) > 2.6);
   }

   private static boolean wakeByCarrying(LocalPlayer player) {
      BlockPos to = null;
      if (!WAITING_MENUS.isEmpty()) {
         for (InteractionHand hand : InteractionHand.values()) {
            HandPose pose = Hands.pose(hand);
            if (pose != null && HandProps.holds(hand)) {
               for (BlockPos pos : WAITING_MENUS.keySet()) {
                  if (distanceToBlock(pose.position(), pos) <= 0.1 && (station == null || distanceToBlock(pose.position(), station.pos()) > 0.1)) {
                     to = pos;
                  }
               }
            }
         }
      }

      if (to != null && to.equals(wakingAt)) {
         if (++wakingFor < 4) {
            return false;
         }

         wakingAt = null;
         wakingFor = 0;
         return StationsClientRuntime.openByHand(player, to);
      } else {
         wakingAt = to;
         wakingFor = 0;
         return false;
      }
   }

   private static boolean steppedOver(LocalPlayer player) {
      BlockPos to = isWorking() ? null : standsAt(player);
      if (to != null && to.equals(steppingTo)) {
         if (++steppingFor < 8) {
            return false;
         }

         steppingTo = null;
         steppingFor = 0;
         return StationsClientRuntime.openByHand(player, to);
      } else {
         steppingTo = to;
         steppingFor = 0;
         return false;
      }
   }

   private static BlockPos standsAt(LocalPlayer player) {
      Vec3 eye = player.getEyePosition();
      Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
      BlockPos best = null;
      double bestDistance = Math.min(1.6, level(eye, station.pos()) - 0.3);
      BlockPos feet = player.blockPosition();

      for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 2, 2))) {
         double distance = level(eye, pos);
         if (!(distance >= bestDistance) && !pos.equals(station.pos()) && !REFUSED.containsKey(pos)) {
            Vec3 towards = new Vec3(pos.getX() + 0.5 - eye.x, 0.0, pos.getZ() + 0.5 - eye.z);
            if ((!(distance > 0.5) || !(towards.normalize().dot(look) < STEP_FACING)) && StationsClientRuntime.opensByHand(player, pos)) {
               best = pos.immutable();
               bestDistance = distance;
            }
         }
      }

      return best;
   }

   private static boolean isWorking() {
      for (InteractionHand hand : InteractionHand.values()) {
         HandPose pose = Hands.pose(hand);
         if (HELD[hand.ordinal()] != null) {
            return true;
         }

         if (pose != null) {
            Hands.Touch touch = Hands.touch(pose);
            if (HandTray.isAtStack(hand) || HandTray.isAt(pose.position()) || panelAt(pose) != null || touch != null && touch.station() == station) {
               return true;
            }
         }
      }

      return false;
   }

   private static double level(Vec3 eye, BlockPos pos) {
      double dx = pos.getX() + 0.5 - eye.x;
      double dz = pos.getZ() + 0.5 - eye.z;
      return Math.sqrt(dx * dx + dz * dz);
   }

   private static double distanceToBlock(Vec3 point, BlockPos pos) {
      double dx = Math.max(Math.max(pos.getX() - point.x, 0.0), point.x - pos.getX() - 1.0);
      double dy = Math.max(Math.max(pos.getY() - point.y, 0.0), point.y - pos.getY() - 1.0);
      double dz = Math.max(Math.max(pos.getZ() - point.z, 0.0), point.z - pos.getZ() - 1.0);
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   private static void end(boolean tellServer) {
      WAITING_MENUS.clear();
      wakingAt = null;

      for (ClientStation other : List.copyOf(BESIDE.values())) {
         leaveOne(other, tellServer);
      }

      if (station != null) {
         leaveOne(station, tellServer);
      }

      dropAll();
      OUT.forEach((node, of) -> node.goHome());
      OUT.clear();
      PUT_ASIDE.clear();
   }

   private static void leaveOne(ClientStation left, boolean tellServer) {
      boolean worked = left == station;
      boolean in;
      if (worked) {
         in = confirmed;
         putPanelsAway();
         station = null;
         confirmed = false;
         carriedOver = null;
         steppingTo = null;
      } else {
         in = !BESIDE_WAITING.remove(left.pos());
         BESIDE.remove(left.pos());
      }

      for (int i = 0; i < HELD.length; i++) {
         if (HELD[i] != null && belongs(left, HELD[i].node())) {
            HELD[i].cancel();
            HELD[i] = null;
         }
      }

      OUT.entrySet().removeIf(entry -> {
         if (entry.getValue() != left) {
            return false;
         }

         entry.getKey().goHome();
         return true;
      });
      PUT_ASIDE.values().removeIf(of -> of == left);
      REFUSED.putIfAbsent(left.pos().immutable(), 10);
      if (tellServer && left.type().authority() == Authority.SERVER) {
         ClientPlatform.INSTANCE.sendToServer(groups() ? new Packets.Leave(left.pos()) : new Packets.Close());
      }

      if (left.type().authority() == Authority.MENU) {
         MenuSession.get().leave(left);
      }

      if (in) {
         left.setFocusedInternal(false);
      }

      if (worked && !BESIDE.isEmpty()) {
         LocalPlayer player = Minecraft.getInstance().player;
         ClientStation next = null;
         double nearest = Double.MAX_VALUE;

         for (ClientStation other : BESIDE.values()) {
            double distance = player == null ? 0.0 : level(player.getEyePosition(), other.pos());
            if (distance < nearest) {
               nearest = distance;
               next = other;
            }
         }

         makeWorked(next);
      }
   }

   private record Kept(Vec3 place, Quaternionfc turn, float size) {
      String text() {
         return String.format(
            Locale.ROOT,
            "%.4f %.4f %.4f %.5f %.5f %.5f %.5f %.3f",
            this.place.x,
            this.place.y,
            this.place.z,
            this.turn.x(),
            this.turn.y(),
            this.turn.z(),
            this.turn.w(),
            this.size
         );
      }

      static HandsSession.Kept parse(String text) {
         String[] parts = text == null ? new String[0] : text.trim().split("\\s+");
         if (parts.length != 8) {
            return null;
         }

         try {
            float[] numbers = new float[8];

            for (int i = 0; i < 8; i++) {
               numbers[i] = Float.parseFloat(parts[i]);
               if (!Float.isFinite(numbers[i])) {
                  return null;
               }
            }

            Quaternionf turn = new Quaternionf(numbers[3], numbers[4], numbers[5], numbers[6]);
            return !(turn.lengthSquared() < 0.5F) && !(numbers[7] <= 0.0F)
               ? new HandsSession.Kept(new Vec3(numbers[0], numbers[1], numbers[2]), turn.normalize(), numbers[7])
               : null;
         } catch (NumberFormatException exception) {
            return null;
         }
      }
   }
}
