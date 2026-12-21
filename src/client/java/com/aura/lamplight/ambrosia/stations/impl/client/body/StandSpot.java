package com.aura.lamplight.ambrosia.stations.impl.client.body;

import com.aura.lamplight.ambrosia.stations.api.scene.CameraRig;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerGrip;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerWalk;
import com.aura.lamplight.ambrosia.stations.api.station.Seat;
import com.aura.lamplight.ambrosia.stations.impl.body.StandWay;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class StandSpot {
   private static final double HALF_DEPTH = 0.14;
   private static final double IN_THE_AIR = 3.0;
   private static final double ROUND_MORE = 2.5;
   private static final double SAME_SIDE = 0.85;
   private static final double OVERHEAD = 0.35;
   private static final double MOST_CLEAR = 0.75;
   private static final double BEFORE_BODY = 0.1875;
   private static final double LANE = 0.3125;
   private static final double KNEE = 0.3125;
   private static final double HEAD = 1.875;
   private static final double TO_THE_HAND = 0.1875;

   private StandSpot() {
   }

   static StandWay.Way find(ClientStation station, CameraRig rig, PlayerOptions options, Player player, Vec3 at, int workingSide) {
      PlayerWalk walk = options.walk();
      Level level = station.level();
      Vec3 from = StandWay.onGround(level, player, at, 3.0);
      Vec3 centre = station.toWorldSteady(8.0F, 0.0F, 8.0F);
      Seat seat = seatOf(station, player, from);
      if (seat != null) {
         return seat.sit() ? null : way(level, player, from, seat.worldPosition(station.pos(), station.facing()), centre, walk);
      }

      if (walk.stand().isPresent()) {
         Vector3fc stand = walk.stand().get();
         return way(level, player, from, station.toWorldSteady(stand.x(), 0.0F, stand.z()), centre, walk);
      }

      Vec3 camera = station.toWorldSteady(rig.position().x(), rig.position().y(), rig.position().z());
      Vec3 side = new Vec3(camera.x - centre.x, 0.0, camera.z - centre.z);
      Vec3 towards = new Vec3(from.x - centre.x, 0.0, from.z - centre.z);
      if (side.lengthSqr() < 0.12249999999999998) {
         side = towards;
      }

      if (side.lengthSqr() < 1.0E-4) {
         return null;
      }

      side = side.normalize();
      if (walk.beside() != 0.0F) {
         double turn = Math.toRadians(walk.beside());
         side = new Vec3(side.x * Math.cos(turn) - side.z * Math.sin(turn), 0.0, side.x * Math.sin(turn) + side.z * Math.cos(turn));
      }

      if (walk.round() > 0.0F) {
         StandWay.Way round = way(level, player, from, centre.add(side.scale(walk.round() / 16.0)), centre, walk);
         if (round != null) {
            return round;
         }
      }

      double edge = 0.5 / Math.max(Math.abs(side.x), Math.abs(side.z));
      StandSpot.Clear clear = clear(station, options, centre, side, from.y);
      Vec3 spot = centre.add(side.scale(Math.max(edge, clear.out) + 0.14 + walk.gap() / 16.0));
      if (clear.held) {
         spot = spot.add(new Vec3(side.z, 0.0, -side.x).scale(0.1875 * workingSide));
      }

      StandWay.Way found = way(level, player, from, spot, centre, walk);
      if (found != null) {
         return found;
      }

      List<Vec3> others = new ArrayList<>(List.of(new Vec3(1.0, 0.0, 0.0), new Vec3(-1.0, 0.0, 0.0), new Vec3(0.0, 0.0, 1.0), new Vec3(0.0, 0.0, -1.0)));
      others.sort(Comparator.comparingDouble(otherx -> -otherx.dot(towards)));

      for (Vec3 other : others) {
         if (!(other.dot(side) > 0.85)) {
            found = way(level, player, from, centre.add(other.scale(0.64 + walk.gap() / 16.0)), centre, walk);
            if (found != null) {
               return found;
            }
         }
      }

      return null;
   }

   private static StandWay.Way way(Level level, Player player, Vec3 from, Vec3 spot, Vec3 centre, PlayerWalk walk) {
      return Math.hypot(spot.x - from.x, spot.z - from.z) > walk.maxDistance()
         ? null
         : StandWay.find(level, player, from, spot.x, spot.z, centre, walk.maxDistance() + 2.5);
   }

   private static StandSpot.Clear clear(ClientStation station, PlayerOptions options, Vec3 centre, Vec3 side, double ground) {
      double edge = 0.5 / Math.max(Math.abs(side.x), Math.abs(side.z));
      double out = 0.0;

      for (Entry<String, PlayerGrip> grip : options.grips().entrySet()) {
         NodeInstance node = station.scene().node(grip.getKey());
         if (node != null) {
            Vector3fc at = grip.getValue().at();
            double reach = along(station, node.toScene(at.x(), at.y(), at.z()), centre, side, ground);
            if (reach > edge) {
               out = Math.max(out, reach + 0.1875);
            }
         }
      }

      return new StandSpot.Clear(Math.min(out, edge + 0.75), out > 0.0);
   }

   private static double along(ClientStation station, Vector3f point, Vec3 centre, Vec3 side, double ground) {
      Vec3 world = station.toWorldSteady(point.x, point.y, point.z);
      double dx = world.x - centre.x;
      double dz = world.z - centre.z;
      double across = dx * side.z - dz * side.x;
      return !(Math.abs(across) > 0.3125) && !(world.y < ground + 0.3125) && !(world.y > ground + 1.875) ? dx * side.x + dz * side.z : 0.0;
   }

   private static Seat seatOf(ClientStation station, Player player, Vec3 from) {
      if (station.type().seats().isEmpty()) {
         return null;
      }

      Optional<String> own = station.seatOf(player);
      if (own.isPresent()) {
         for (Seat seat : station.type().seats()) {
            if (seat.id().equals(own.get())) {
               return seat;
            }
         }
      }

      return station.type().nearestSeat(station.pos(), station.facing(), from, seatx -> true).orElse(null);
   }

   static boolean hasRoom(Level level, Player player, double x, double y, double z) {
      return level.noCollision(player, StandWay.body(x, y, z));
   }

   private record Clear(double out, boolean held) {
   }
}
