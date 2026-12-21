package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.aura.lamplight.ambrosia.stations.api.scene.CameraGlance;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraNeighbors;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraRig;
import com.aura.lamplight.ambrosia.stations.api.scene.InventoryDrawer;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.StationRegistry;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.StationsClientRuntime;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneLibrary;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class Neighbors {
   private static final float RESCAN = 0.25F;
   private final Map<InventoryDrawer.Side, Neighbors.Neighbor> found = new EnumMap<>(InventoryDrawer.Side.class);
   private final Set<InventoryDrawer.Side> spent = EnumSet.noneOf(InventoryDrawer.Side.class);
   private BlockPos scannedFrom;
   private float scanWait;
   private InventoryDrawer.Side restingAt;
   private float resting;
   private boolean fresh = true;

   void reset() {
      this.found.clear();
      this.spent.clear();
      this.scannedFrom = null;
      this.restingAt = null;
      this.resting = 0.0F;
      this.fresh = true;
   }

   Neighbors.Neighbor watch(ClientStation station, float u, float v, float dt, boolean free) {
      CameraNeighbors rules = rules(station.scene().definition());
      if (!rules.enabled()) {
         this.found.clear();
         return null;
      }

      this.scanWait -= dt;
      if (this.scanWait <= 0.0F || !station.pos().equals(this.scannedFrom)) {
         this.scan(station, rules);
         this.scanWait = 0.25F;
      }

      if (this.fresh) {
         this.fresh = false;

         for (InventoryDrawer.Side edge : InventoryDrawer.Side.values()) {
            if (Glance.distance(edge, u, v) <= rules.zone()) {
               this.spent.add(edge);
            }
         }
      }

      this.spent.removeIf(edgex -> Glance.distance(edgex, u, v) > rules.zone());
      InventoryDrawer.Side at = null;

      for (Entry<InventoryDrawer.Side, Neighbors.Neighbor> entry : this.found.entrySet()) {
         InventoryDrawer.Side edge = entry.getKey();
         if (entry.getValue().pointer() && !this.spent.contains(edge) && Glance.distance(edge, u, v) <= rules.zone()) {
            at = edge;
            break;
         }
      }

      if (at != null && free) {
         if (at != this.restingAt) {
            this.restingAt = at;
            this.resting = 0.0F;
         }

         this.resting += dt;
         if (this.resting < rules.delay()) {
            return null;
         }

         this.resting = 0.0F;
         this.spent.add(at);
         return this.found.get(at);
      } else {
         this.restingAt = null;
         this.resting = 0.0F;
         return null;
      }
   }

   Neighbors.Neighbor towards(ClientStation station, InventoryDrawer.Side edge) {
      CameraNeighbors rules = rules(station.scene().definition());
      if (!rules.enabled()) {
         return null;
      }

      if (!station.pos().equals(this.scannedFrom)) {
         this.scan(station, rules);
         this.scanWait = 0.25F;
      }

      return this.found.get(edge);
   }

   Map<InventoryDrawer.Side, Neighbors.Neighbor> found() {
      return this.found;
   }

   static CameraNeighbors rules(SceneDefinition scene) {
      return scene.camera().neighbors();
   }

   private void scan(ClientStation station, CameraNeighbors rules) {
      this.found.clear();
      this.scannedFrom = station.pos();
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && !station.isHeld() && !station.isEntity()) {
         Level level = player.level();
         SceneDefinition scene = station.scene().definition();
         CameraRig rig = scene.camera();
         Set<InventoryDrawer.Side> taken = EnumSet.noneOf(InventoryDrawer.Side.class);

         for (CameraGlance glance : rig.glances()) {
            glance.edge().ifPresent(taken::add);
         }

         InventoryDrawer.Side drawerSide = scene.inventoryDrawer().map(drawer -> drawer.side()).orElse(null);
         Vec3 eye = station.toLevel(rig.position().x(), rig.position().y(), rig.position().z());
         Vec3 look = station.toLevel(rig.target().x(), rig.target().y(), rig.target().z()).subtract(eye);
         Vec3 forward = new Vec3(look.x, 0.0, look.z);
         if (!(forward.lengthSqr() < 1.0E-6)) {
            forward = forward.normalize();
            Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
            Vec3 here = Vec3.atCenterOf(station.pos());
            Map<InventoryDrawer.Side, Double> nearest = new EnumMap<>(InventoryDrawer.Side.class);
            int range = rules.range();
            MutableBlockPos at = new MutableBlockPos();

            for (int dy = -1; dy <= 1; dy++) {
               for (int dx = -range; dx <= range; dx++) {
                  for (int dz = -range; dz <= range; dz++) {
                     if (dx != 0 || dy != 0 || dz != 0) {
                        at.set(station.pos().getX() + dx, station.pos().getY() + dy, station.pos().getZ() + dz);
                        BlockState state = level.getBlockState(at);
                        StationType type = StationRegistry.find(state).orElse(null);
                        if (type != null) {
                           BlockPos pos = at.immutable();
                           SceneDefinition theirs = SceneLibrary.INSTANCE.scene(type.scene());
                           if (theirs != null
                              && rules(theirs).enabled()
                              && type.anchor().resolve(level, pos, state).equals(pos)
                              && !pos.equals(station.pos())
                              && StationsClientRuntime.mayOpen(player, type, pos, state)
                              && StationsClientRuntime.joinsNeighbors(station.type(), type)) {
                              Vec3 away = Vec3.atCenterOf(pos).subtract(here);
                              double across = away.dot(right);
                              double along = away.dot(forward);
                              InventoryDrawer.Side edge;
                              if (dx == 0 && dz == 0) {
                                 edge = dy > 0 ? InventoryDrawer.Side.TOP : InventoryDrawer.Side.BOTTOM;
                              } else {
                                 edge = Math.abs(across) >= Math.abs(along)
                                    ? (across > 0.0 ? InventoryDrawer.Side.RIGHT : InventoryDrawer.Side.LEFT)
                                    : (along > 0.0 ? InventoryDrawer.Side.TOP : InventoryDrawer.Side.BOTTOM);
                              }

                              double distance = away.lengthSqr();
                              if (!taken.contains(edge) && (!nearest.containsKey(edge) || !(nearest.get(edge) <= distance))) {
                                 nearest.put(edge, distance);
                                 this.found.put(edge, new Neighbors.Neighbor(edge, pos, type, rules, edge != drawerSide));
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   record Neighbor(InventoryDrawer.Side edge, BlockPos pos, StationType type, CameraNeighbors rules, boolean pointer) {
   }
}
