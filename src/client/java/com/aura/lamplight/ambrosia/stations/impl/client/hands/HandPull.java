package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class HandPull {
   private static final double REACH = 4.0;
   private static final float PIXELS = 16.0F;
   private static final double FLICK_SPEED = 0.07;
   private static final double FLICK_TURN = Math.toRadians(25.0);
   private static final int FLICK_TICKS = 4;
   private static final int ARMED_FOR = 30;
   private static final HandPull.Aim[] AIMED = new HandPull.Aim[InteractionHand.values().length];
   private static final HandPull.Aim[] ARMED = new HandPull.Aim[InteractionHand.values().length];
   private static final int[] ARMED_TICKS = new int[InteractionHand.values().length];
   private static final boolean[] WAS_CLOSED = new boolean[InteractionHand.values().length];
   private static final Vec3[][] PLACES = new Vec3[InteractionHand.values().length][5];
   private static final Vec3[][] POINTS = new Vec3[InteractionHand.values().length][5];

   private HandPull() {
   }

   static boolean aims(InteractionHand hand) {
      return AIMED[hand.ordinal()] != null || ARMED[hand.ordinal()] != null || HandProps.pulling(hand);
   }

   static void tick(LocalPlayer player) {
      int board = -1;

      for (InteractionHand hand : InteractionHand.values()) {
         int i = hand.ordinal();
         HandPose pose = Hands.pose(hand);
         boolean closed = Hands.isClosed(hand);
         boolean shut = closed && !WAS_CLOSED[i];
         WAS_CLOSED[i] = closed;
         remember(i, pose);
         if (pose == null) {
            aim(hand, null);
            ARMED[i] = null;
         } else {
            if (closed) {
               if (shut && AIMED[i] != null && !HandProps.holds(hand) && !HandsSession.isBusy(hand)) {
                  ARMED[i] = AIMED[i];
                  ARMED_TICKS[i] = 0;
               } else if (ARMED[i] != null) {
                  if (flicked(player, i)) {
                     pull(player, hand, ARMED[i]);
                     ARMED[i] = null;
                     aim(hand, null);
                  } else if (++ARMED_TICKS[i] > 30) {
                     ARMED[i] = null;
                  }
               }
            } else {
               ARMED[i] = null;
               aim(
                  hand,
                  !HandProps.holds(hand) && !HandProps.pulling(hand) && !HandsSession.isBusy(hand) && Hands.touch(pose) == null && !HandProps.wants(hand)
                     ? find(player, pose)
                     : null
               );
            }

            HandPull.Aim shown = ARMED[i] != null ? ARMED[i] : AIMED[i];
            if (shown != null && shown.slot >= 0) {
               board = shown.slot;
            }
         }
      }

      HandTray.aimed = board;
   }

   private static void aim(InteractionHand hand, HandPull.Aim aim) {
      int i = hand.ordinal();
      HandPull.Aim before = AIMED[i];
      if (aim == null ? before != null : !aim.same(before)) {
         AIMED[i] = aim;
         if (before != null && before.node != null && before.node != Hands.at(InteractionHand.MAIN_HAND) && before.node != Hands.at(InteractionHand.OFF_HAND)) {
            before.node.setHovered(false);
         }

         if (aim != null) {
            if (aim.node != null) {
               aim.node.setHovered(true);
            }

            Hands.feel(hand, HandFeel.TICK, 0.7F);
         }
      }
   }

   private static HandPull.Aim find(LocalPlayer player, HandPose pose) {
      Vec3 origin = pose.position();
      Vector3f way = pose.direction();
      Vec3 direction = new Vec3(way.x, way.y, way.z);
      HandPull.Aim best = null;
      double bestDistance = 4.0;
      Vec3 onBoard = HandTray.meets(origin, direction);
      int slot = onBoard == null ? -1 : HandTray.slotAt(player, onBoard);
      if (slot >= 0 && origin.distanceTo(onBoard) < bestDistance) {
         best = new HandPull.Aim(null, null, slot, null, HandTray.placeOf(slot));
         bestDistance = origin.distanceTo(onBoard);
      }

      ClientStation station = HandsSession.station();
      SceneInstance scene = station != null && HandsSession.isConfirmed() ? station.scene() : null;
      if (scene != null) {
         Matrix4f toStation = new Matrix4f();
         Vector3f palm = Hands.palmAt(station, pose, toStation);
         Vector3f along = toStation.transformDirection(new Vector3f(way)).normalize();
         SceneInstance.Hit hit = scene.pick(
            palm, along, node -> node.isEnabled() && node.definition().slot().isPresent() && !HandItems.itemAtNode(station, node).isEmpty()
         );
         double distance = hit == null ? Double.MAX_VALUE : hit.distance() / 16.0F;
         if (hit != null && distance < bestDistance) {
            best = new HandPull.Aim(station, hit.node(), -1, null, hit.node().worldPosition());
            bestDistance = distance;
         }
      }

      Vec3 lying = HandProps.lyingAlong(origin, direction, bestDistance);
      if (lying != null) {
         best = new HandPull.Aim(null, null, -1, lying, lying);
      }

      return best;
   }

   private static void remember(int i, HandPose pose) {
      Vec3[] places = PLACES[i];
      Vec3[] points = POINTS[i];
      System.arraycopy(places, 1, places, 0, places.length - 1);
      System.arraycopy(points, 1, points, 0, points.length - 1);
      places[places.length - 1] = pose == null ? null : pose.position();
      Vector3f way = pose == null ? null : pose.direction();
      points[points.length - 1] = way == null ? null : new Vec3(way.x, way.y, way.z);
   }

   private static boolean flicked(LocalPlayer player, int i) {
      Vec3 then = PLACES[i][0];
      Vec3 now = PLACES[i][4];
      Vec3 pointedThen = POINTS[i][0];
      Vec3 pointedNow = POINTS[i][4];
      if (then != null && now != null && pointedThen != null && pointedNow != null) {
         Vec3 toEyes = player.getEyePosition().subtract(then);
         double drawn = toEyes.lengthSqr() < 1.0E-6 ? 0.0 : now.subtract(then).dot(toEyes.normalize()) / 4.0;
         double raised = Math.asin(Math.max(-1.0, Math.min(1.0, pointedNow.y))) - Math.asin(Math.max(-1.0, Math.min(1.0, pointedThen.y)));
         return drawn >= 0.07 || raised >= FLICK_TURN;
      } else {
         return false;
      }
   }

   private static void pull(LocalPlayer player, InteractionHand hand, HandPull.Aim aim) {
      boolean started;
      if (aim.slot >= 0) {
         started = HandProps.pull(player, hand, aim.slot, 1, aim.at);
      } else if (aim.lying != null) {
         started = HandProps.pullLying(hand, aim.lying);
      } else {
         ItemStack before = HandItems.itemAtNode(aim.station, aim.node);
         int slot = !before.isEmpty() && HandsSession.isAt(aim.station) ? HandItems.takeInto(aim.station, aim.node, player) : -1;
         started = slot >= 0 && HandProps.pull(player, hand, slot, HandItems.lastTaken, aim.at);
      }

      if (started) {
         Hands.feel(hand, HandFeel.TICK);
      }
   }

   private record Aim(ClientStation station, NodeInstance node, int slot, Vec3 lying, Vec3 at) {
      boolean same(HandPull.Aim other) {
         return other != null
            && this.node == other.node
            && this.slot == other.slot
            && (this.lying == null ? other.lying == null : other.lying != null && this.lying.distanceToSqr(other.lying) < 1.0E-4);
      }
   }
}
