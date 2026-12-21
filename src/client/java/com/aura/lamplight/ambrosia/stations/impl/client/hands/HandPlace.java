package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.scene.PlaceSurface;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingOptions;
import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.PlacedItem;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.PlacedPhysics;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.PlacedShape;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.Placing;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

final class HandPlace {
   private static final float EDGE = 1.0F;
   private static final float UNDER = 1.0F;
   static final float NEAR = 5.0F;
   private static final float TICKS = 20.0F;

   private HandPlace() {
   }

   static boolean isOver(Vec3 point) {
      ClientStation station = HandsSession.stationAt(point);
      return station != null && HandsSession.isAt(station) && spot(station, point, 0.0F) != null;
   }

   static HandPlace.Look look(Vec3 center, Quaternionfc turn, ItemStack stack, float wanted) {
      ClientStation station = HandsSession.stationAt(center);
      if (station != null && !stack.isEmpty() && HandsSession.isAt(station)) {
         HandPlace.Spot spot = spot(station, center, 5.0F);
         if (spot == null) {
            return null;
         }

         PlacingOptions options = station.scene().definition().placing().orElseThrow();
         PlacedShape shape = PlacedShape.of(stack, Minecraft.getInstance().level, options.blockModels(), options.framePose());
         ItemPose pose = pose(station, options, spot, shape, turn, wanted);
         float out = Clamp.clamp(spot.distance() / 5.0F, 0.0F, 1.0F);
         float inside = 1.0F - out * out * (3.0F - 2.0F * out);
         return new HandPlace.Look(station, options, shape, spot.index(), pose, surfaceToWorld(station, spot.index()), inside);
      } else {
         return null;
      }
   }

   static boolean put(LocalPlayer player, int slot, int count, Vec3 center, Quaternionfc turn, Vec3 velocity, float wanted) {
      ClientStation station = HandsSession.stationAt(center);
      if (station != null && HandsSession.isAt(station)) {
         HandPlace.Spot spot = spot(station, center, 0.0F);
         ItemStack stack = player.getInventory().getItem(slot);
         if (spot != null && !stack.isEmpty() && slot != station.lockedSlot() && player.containerMenu.getCarried().isEmpty()) {
            SceneInstance scene = station.scene();
            PlacingOptions options = scene.definition().placing().orElseThrow();
            SlotRef into = freeSlot(station, options, stack);
            if (into == null) {
               return false;
            }

            PlacedShape shape = PlacedShape.of(stack, Minecraft.getInstance().level, options.blockModels(), options.framePose());
            ItemPose pose = pose(station, options, spot, shape, turn, wanted);
            if (!station.perform(new StationAction.Click(new StationAction.Target.Inventory(slot), 0, StationAction.ClickKind.PICKUP))) {
               return false;
            }

            boolean placed = station.perform(new StationAction.Place(into, pose, Math.max(1, count)));
            if (!player.containerMenu.getCarried().isEmpty()) {
               station.perform(new StationAction.Click(new StationAction.Target.Inventory(slot), 0, StationAction.ClickKind.PICKUP));
            }

            if (!placed) {
               return false;
            }

            Quaternionf held = localTurn(station, spot.index(), turn);
            if (Placing.angleBetween(held, pose.rotation()) > 0.05F) {
               for (NodeInstance node : scene.placedNodes()) {
                  PlacedItem item = node.placed();
                  if (item != null && item.slot().equals(into)) {
                     item.arriveTurned(held);
                  }
               }
            }

            PlacedPhysics physics = scene.physics();
            if (physics != null) {
               Vector3f speed = toSurface(station, spot.index(), new Vector3f((float)velocity.x, 0.0F, (float)velocity.z), true).mul(20.0F);
               physics.toss(into.index(), speed.x, speed.z);
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   static HandPlace.Taken taken(ClientStation station, NodeInstance node) {
      PlacedItem placed = node.placed();
      if (placed != null && placed.pose() != null) {
         Matrix4f world = station.stationToWorld(new Matrix4f()).mul(node.matrix());
         Vector3f middle = world.transformPosition(new Vector3f());
         BlockPos pos = station.pos();
         return new HandPlace.Taken(
            new Vec3(pos.getX() + middle.x, pos.getY() + middle.y, pos.getZ() + middle.z),
            world.getUnnormalizedRotation(new Quaternionf()).normalize(),
            placed.pose().wanted()
         );
      } else {
         return null;
      }
   }

   private static HandPlace.Spot spot(ClientStation station, Vec3 point, float margin) {
      SceneInstance scene = station.scene();
      PlacingOptions options = scene == null ? null : scene.definition().placing().orElse(null);
      if (options != null && scene.isPlacingReachable() && scene.isPlacingVisible()) {
         Vector3f at = stationPoint(station, point);
         HandPlace.Spot best = null;

         for (int i = 0; i < options.surfaces().size(); i++) {
            PlaceSurface surface = options.surfaces().get(i);
            if (scene.isSurfaceVisible(i)) {
               Vector3f local = new Vector3f(at);
               Matrix4f move = scene.surfaceMove(i);
               if (move != null) {
                  new Matrix4f(move).invert().transformPosition(local);
               }

               float dx = Math.max(0.0F, Math.max(surface.from().x() - 1.0F - local.x, local.x - surface.to().x() - 1.0F));
               float dz = Math.max(0.0F, Math.max(surface.from().y() - 1.0F - local.z, local.z - surface.to().y() - 1.0F));
               float dy = Math.max(0.0F, Math.max(surface.height() - 1.0F - local.y, local.y - surface.height() - surface.liftRoom()));
               float distance = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
               if (!(distance > margin)) {
                  boolean nearer = best == null
                     || distance < best.distance() - 1.0E-4F
                     || distance <= best.distance() + 1.0E-4F && surface.height() > best.surface().height();
                  if (nearer) {
                     best = new HandPlace.Spot(surface, i, local, distance);
                  }
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private static ItemPose pose(ClientStation station, PlacingOptions options, HandPlace.Spot spot, PlacedShape shape, Quaternionfc worldTurn, float wanted) {
      PlaceSurface surface = spot.surface();
      PlacingOptions.Handling handling = options.handling();
      Quaternionf turn = Placing.square(localTurn(station, spot.index(), worldTurn), handling.turnDetents(), handling.handSnap());
      float scale = Clamp.clamp(wanted, options.scaleRange()[0], options.scaleRange()[1]);
      float x = spot.local().x;
      float z = spot.local().z;
      ItemPose pose = Placing.standing(options, shape, surface, x, surface.height(), z, turn, scale, -1);
      PlacedPhysics physics = station.scene().physics();
      if (physics != null) {
         Vector3f extents = shape.extents(turn, options.itemSize() * pose.scale());
         float half = Math.max(extents.x, Placing.leastHalf(options, shape));
         float deep = Math.max(extents.z, Placing.leastHalf(options, shape));
         PlacedPhysics.Ground ground = physics.groundUnder(surface, pose.x() - half, pose.x() + half, pose.z() - deep, pose.z() + deep);
         float bottom = spot.local().y - extents.y;
         boolean fitsOn = ground.index() >= 0
            && options.stacking()
            && bottom >= ground.top() - 1.0F
            && ground.top() + extents.y * 2.0F <= surface.height() + surface.liftRoom();
         if (fitsOn) {
            pose = Placing.standing(options, shape, surface, x, ground.top(), z, turn, scale, ground.index());
         } else if (ground.index() >= 0) {
            Vector3f clear = physics.clearSpot(
               surface, new Vector3f(pose.x(), 0.0F, pose.z()), half, deep, surface.height(), surface.height() + extents.y * 2.0F
            );
            pose = Placing.standing(options, shape, surface, clear.x, surface.height(), clear.z, turn, scale, -1);
         }
      }

      float top = surface.height() + surface.liftRoom() - pose.lift();
      float lift = Math.max(pose.lift(), Math.min(spot.local().y - pose.y(), top - pose.y()));
      return new ItemPose(pose.x(), pose.y(), pose.z(), lift, pose.rotation(), pose.scale(), pose.on(), pose.wanted());
   }

   private static SlotRef freeSlot(ClientStation station, PlacingOptions options, ItemStack stack) {
      StationSchema.SlotGroup group = station.type().schema().slotGroups().get(options.group());
      if (group != null && group.rules().accepts().test(stack)) {
         for (int i = 0; i < group.size(); i++) {
            if (station.state().getItem(group.ref(i)).isEmpty() && station.state().storageAccepts(group.ref(i), stack)) {
               return group.ref(i);
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static Matrix4f surfaceToWorld(ClientStation station, int index) {
      Matrix4f matrix = station.stationToWorld(new Matrix4f());
      Matrix4f move = station.scene().surfaceMove(index);
      if (move != null) {
         matrix.mul(move);
      }

      return matrix;
   }

   private static Quaternionf localTurn(ClientStation station, int index, Quaternionfc world) {
      return surfaceToWorld(station, index).getUnnormalizedRotation(new Quaternionf()).normalize().conjugate().mul(world).normalize();
   }

   private static Vector3f toSurface(ClientStation station, int index, Vector3f world, boolean flat) {
      Vector3f way = surfaceToWorld(station, index).invert().transformDirection(world);
      if (flat) {
         way.y = 0.0F;
      }

      return way;
   }

   private static Vector3f stationPoint(ClientStation station, Vec3 point) {
      BlockPos pos = station.pos();
      return station.stationToWorld(new Matrix4f())
         .invert()
         .transformPosition(new Vector3f((float)(point.x - pos.getX()), (float)(point.y - pos.getY()), (float)(point.z - pos.getZ())));
   }

   record Look(ClientStation station, PlacingOptions options, PlacedShape shape, int surface, ItemPose pose, Matrix4f toWorld, float inside) {
      float scale() {
         return this.toWorld.getScale(new Vector3f()).x * this.shape.modelScale(this.pose.scale() * this.options.itemSize());
      }
   }

   private record Spot(PlaceSurface surface, int index, Vector3f local, float distance) {
   }

   record Taken(Vec3 center, Quaternionf turn, float wanted) {
   }
}
