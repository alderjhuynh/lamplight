package com.aura.lamplight.ambrosia.stations.impl.client.scene;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.ControlBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.InventoryLayout;
import com.aura.lamplight.ambrosia.stations.api.scene.LightDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.PlaceSurface;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.SlotBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.Reaction;
import com.aura.lamplight.ambrosia.stations.api.state.ControlSpec;
import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.UiSounds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class SceneInstance {
   private final ClientStation station;
   private final SceneDefinition definition;
   private final List<NodeInstance> roots = new ArrayList<>();
   private final Map<String, NodeInstance> byId = new LinkedHashMap<>();
   private final List<NodeInstance> placed = new ArrayList<>();
   private Matrix4f[] surfaceMoves = new Matrix4f[0];
   private PlacedPhysics physics;
   private boolean placingVisible = true;
   private boolean placingReachable = true;
   private boolean[] surfaceHidden = new boolean[0];
   private PlacingOptions placingOptions;
   private final Matrix4f[] inventorySlots;
   private boolean stirred;
   private List<NodeInstance> lightNodes;
   private List<NodeInstance> shown;
   private Boolean drawsNothing;

   public SceneInstance(ClientStation station, SceneDefinition definition) {
      this.station = station;
      this.definition = definition;
      this.inventorySlots = definition.inventory().map(SceneInstance::slotMatrices).orElse(null);

      for (NodeDefinition node : definition.nodes()) {
         NodeInstance instance = new NodeInstance(this, node, null);
         this.roots.add(instance);
         this.index(instance);
      }

      definition.placing().ifPresent(this::addPlaced);
   }

   private void addPlaced(PlacingOptions options) {
      StationSchema.SlotGroup group = this.station.type().schema().slotGroups().get(options.group());
      if (group != null && group.rules().handPlaced()) {
         this.placingOptions = options;
         this.surfaceMoves = new Matrix4f[options.surfaces().size()];
         this.surfaceHidden = new boolean[options.surfaces().size()];

         for (int i = 0; i < this.surfaceMoves.length; i++) {
            this.surfaceMoves[i] = new Matrix4f();
         }

         for (int i = 0; i < group.size(); i++) {
            NodeDefinition node = NodeDefinition.builder("placed_" + i)
               .slot(new SlotBinding(group.ref(i), SlotBinding.ItemDisplay.UPRIGHT, 6.0F, Optional.empty(), SlotBinding.Counts.ALWAYS, true))
               .light(new LightDefinition(0, options.lightRadius(), options.lightColor(), 0.12F, new Vector3f()))
               .hidden()
               .build();
            NodeInstance instance = new NodeInstance(this, node, null);
            instance.setPlaced(new PlacedItem(group.ref(i), options, this.surfaceMoves, this.surfaceHidden, new PlacedItem.Spots() {
               @Override
               public ItemPose find(PlacedItem item, PlacedShape shape) {
                  return SceneInstance.this.freeSpot(item, shape);
               }

               @Override
               public PlaceSurface surfaceOf(PlacingOptions placing, ItemPose pose) {
                  return SceneInstance.this.surfaceOf(placing, pose);
               }
            }));
            this.placed.add(instance);
            this.roots.add(instance);
            this.index(instance);
         }

         options.physics()
            .ifPresent(value -> this.physics = new PlacedPhysics(new SceneInstance.PhysicsHost(List.copyOf(this.placed)), options, value, this.placed.size()));
      } else {
         StationsMod.LOGGER.error("Station {}: \"placing\" needs a slot group \"{}\" with placed() rules", this.station.type().id(), options.group());
      }
   }

   private ItemPose freeSpot(PlacedItem item, PlacedShape shape) {
      ItemPose spot = this.freeSpot(shape, item);
      return spot != null ? spot : Placing.fallback(this.placingOptions, item.slot().index(), shape, this.surfaceHidden);
   }

   private ItemPose freeSpot(PlacedShape shape, PlacedItem except) {
      PlacingOptions options = this.placingOptions;
      List<PlaceSurface> open = new ArrayList<>();

      for (int i = 0; i < options.surfaces().size(); i++) {
         if (this.isSurfaceVisible(i)) {
            open.add(options.surfaces().get(i));
         }
      }

      if (open.isEmpty()) {
         open = options.surfaces();
      }

      float least = options.physics().map(PlacedPhysics::flatHalf).orElse(0.0F);
      List<float[]> taken = new ArrayList<>();

      for (NodeInstance node : this.placed) {
         PlacedItem other = node.placed();
         ItemPose pose = other.pose();
         if (other != except && pose != null && other.shape() != null) {
            taken.add(Placing.boxOf(options, other.shape(), pose, other.shape().isFlat() ? least : 0.0F));
         }
      }

      float own = shape.isFlat() ? least : 0.0F;
      float cameraX = this.definition().camera().position().x();
      if (!Float.isNaN(this.station.cameraMirror())) {
         cameraX = 2.0F * this.station.cameraMirror() - cameraX;
      }

      List<Placing.PileTop> piles = new ArrayList<>();
      if (except != null && shape.isFlat()) {
         for (NodeInstance node : this.placed) {
            PlacedItem other = node.placed();
            ItemPose pose = other.pose();
            if (other != except
               && pose != null
               && other.shape() != null
               && other.shape().isFlat()
               && ItemStack.isSameItemSameComponents(other.stack(), except.stack())) {
               PlaceSurface surface = this.surfaceOf(options, pose);
               int index = other.slot().index();
               boolean covered = this.placed.stream().anyMatch(n -> n.placed() != except && n.placed().pose() != null && n.placed().pose().on() == index);
               if (surface != null && surface.flatLies() && open.contains(surface) && !covered) {
                  piles.add(new Placing.PileTop(index, pose));
               }
            }
         }
      }

      return Placing.freeSpot(options, shape, open, taken, own, cameraX, piles);
   }

   public boolean hasRoomFor(ItemStack stack) {
      if (this.placingOptions != null && !stack.isEmpty()) {
         PlacedShape shape = PlacedShape.of(stack, Minecraft.getInstance().level, this.placingOptions.blockModels(), this.placingOptions.framePose());
         return this.freeSpot(shape, null) != null;
      } else {
         return false;
      }
   }

   public PlacedPhysics physics() {
      return this.physics;
   }

   public void setPlacingVisible(boolean visible) {
      this.stirred = this.stirred | this.placingVisible != visible;
      this.forgetShown();
      this.placingVisible = visible;
   }

   public boolean isPlacingVisible() {
      return this.placingVisible;
   }

   public void setPlacingReachable(boolean reachable) {
      this.placingReachable = reachable;
   }

   public boolean isPlacingReachable() {
      return this.placingReachable;
   }

   public void setSurfaceVisible(int surface, boolean visible) {
      if (surface >= 0 && surface < this.surfaceHidden.length) {
         this.stirred = this.stirred | this.surfaceHidden[surface] == visible;
         this.surfaceHidden[surface] = !visible;
      }
   }

   public boolean isSurfaceVisible(int index) {
      return index < 0 || index >= this.surfaceHidden.length || !this.surfaceHidden[index];
   }

   public void setSurfaceTransform(int surface, Matrix4fc transform) {
      if (surface >= 0 && surface < this.surfaceMoves.length) {
         this.stirred = this.stirred | !this.surfaceMoves[surface].equals(transform);
         this.surfaceMoves[surface].set(transform);
      }
   }

   public Matrix4f surfaceMove(int index) {
      if (index >= 0 && index < this.surfaceMoves.length) {
         Matrix4f move = this.surfaceMoves[index];
         return (move.properties() & 4) != 0 ? null : move;
      } else {
         return null;
      }
   }

   public PlaceSurface surfaceOf(PlacingOptions options, ItemPose pose) {
      return Placing.surfaceOf(options, pose, index -> index >= 0 && index < this.placed.size() ? this.placed.get(index).placed().pose() : null);
   }

   public Matrix4f surfaceMoveOf(PlacingOptions options, ItemPose pose) {
      PlaceSurface surface = this.surfaceOf(options, pose);
      return surface == null ? null : this.surfaceMove(options.surfaces().indexOf(surface));
   }

   private boolean onShownSurface(PlacedItem item) {
      ItemPose pose = item.pose();
      if (pose == null) {
         return true;
      }

      PlaceSurface surface = this.surfaceOf(item.options(), pose);
      return surface == null || this.isSurfaceVisible(item.options().surfaces().indexOf(surface));
   }

   public List<NodeInstance> placedNodes() {
      return this.placed;
   }

   private void index(NodeInstance node) {
      this.lightNodes = null;
      this.byId.put(node.id(), node);
      node.children().forEach(this::index);
   }

   public ClientStation station() {
      return this.station;
   }

   public SceneDefinition definition() {
      return this.definition;
   }

   public NodeInstance node(String id) {
      return this.byId.get(id);
   }

   public Iterable<NodeInstance> nodes() {
      return Collections.unmodifiableCollection(this.byId.values());
   }

   private static Matrix4f[] slotMatrices(InventoryLayout layout) {
      Matrix4f grid = layout.matrix();
      Matrix4f[] slots = new Matrix4f[36];

      for (int slot = 0; slot < slots.length; slot++) {
         Vector3f offset = layout.slotOffset(slot);
         slots[slot] = new Matrix4f(grid).translate(offset);
      }

      return slots;
   }

   public InventoryLayout inventoryLayout() {
      return this.definition.inventory().orElse(null);
   }

   public Matrix4f inventorySlot(int slot) {
      return this.inventorySlots[slot];
   }

   public SceneInstance.InventoryHit pickInventory(Vector3fc origin, Vector3fc direction) {
      if (this.inventorySlots == null) {
         return null;
      }

      float half = this.definition.inventory().get().spacing() / 2.0F;
      Box box = new Box(new Vector3f(-half, 0.0F, -half), new Vector3f(half, 0.6F, half));
      SceneInstance.InventoryHit best = null;
      Matrix4f inverse = new Matrix4f();
      Vector3f localOrigin = new Vector3f();
      Vector3f localDirection = new Vector3f();

      for (int slot = 0; slot < this.inventorySlots.length; slot++) {
         this.inventorySlots[slot].invert(inverse);
         inverse.transformPosition(origin, localOrigin);
         inverse.transformDirection(direction, localDirection);
         float t = intersect(box, localOrigin, localDirection);
         if (t >= 0.0F && (best == null || t < best.distance())) {
            best = new SceneInstance.InventoryHit(slot, t);
         }
      }

      return best;
   }

   void stir() {
      this.stirred = true;
      this.forgetShown();
   }

   void forgetShown() {
      this.shown = null;
      this.drawsNothing = null;
   }

   public List<NodeInstance> shownNodes() {
      if (this.shown == null) {
         List<NodeInstance> found = new ArrayList<>();

         for (NodeInstance node : this.byId.values()) {
            if (node.isVisible()) {
               found.add(node);
            }
         }

         this.shown = found;
      }

      return this.shown;
   }

   public boolean drawsNothing(Predicate<NodeInstance> draws) {
      if (this.drawsNothing == null) {
         boolean nothing = true;

         for (NodeInstance node : this.shownNodes()) {
            if (node.placed() != null ? this.placingVisible && !node.placed().stack().isEmpty() : draws.test(node)) {
               nothing = false;
               break;
            }
         }

         this.drawsNothing = nothing;
      }

      return this.drawsNothing;
   }

   public boolean takeStirred() {
      boolean was = this.stirred;
      this.stirred = false;
      return was;
   }

   public List<NodeInstance> lightNodes() {
      if (this.lightNodes == null) {
         List<NodeInstance> found = new ArrayList<>();

         for (NodeInstance node : this.byId.values()) {
            if (node.definition().light().isPresent()) {
               found.add(node);
            }
         }

         this.lightNodes = found;
      }

      return this.lightNodes;
   }

   public boolean isAtRest() {
      if (this.physics != null && !this.physics.isAsleep()) {
         return false;
      }

      for (NodeInstance node : this.placed) {
         if (!node.isAtRest()) {
            return false;
         }
      }

      for (NodeInstance root : this.roots) {
         if (!root.isAtRest()) {
            return false;
         }
      }

      return true;
   }

   public void update(StationState state, float dt) {
      for (NodeInstance node : this.byId.values()) {
         node.definition().control().ifPresent(binding -> {
            ControlSpec spec = state.schema().controls().get(binding.control());
            if (spec != null && binding.type() != ControlBinding.Type.BUTTON) {
               node.setControlTarget(spec.fraction(state.getControl(binding.control())));
            }
         });
      }

      for (NodeInstance node : this.placed) {
         boolean there = node.placed().sync(state);
         node.setVisible(there && this.placingVisible && this.onShownSurface(node.placed()));
         node.setLight(there && node.placed().options().itemLight() ? node.placed().shape().light() : 0);
      }

      if (this.physics != null) {
         this.physics.update(dt);

         for (int i = 0; i < this.placed.size(); i++) {
            PlacedItem item = this.placed.get(i).placed();
            item.simulate(this.physics.moving(i) && !this.physics.holds(i), state.getPose(item.slot()));
         }
      }

      for (NodeInstance root : this.roots) {
         root.update(dt);
      }
   }

   public SceneInstance.Hit pick(Vector3fc origin, Vector3fc direction, Predicate<NodeInstance> filter) {
      SceneInstance.Hit best = null;
      Matrix4f inverse = new Matrix4f();
      Vector3f localOrigin = new Vector3f();
      Vector3f localDirection = new Vector3f();
      List<NodeInstance> items = new ArrayList<>();
      List<Placing.Pickable> boxes = new ArrayList<>();

      for (NodeInstance node : this.byId.values()) {
         Box box = node.collider();
         if (box != null && node.isVisible() && filter.test(node) && (this.placingReachable || node.placed() == null)) {
            if (node.placed() != null) {
               Placing.Pickable pickable = node.placed().pickable(node.placed().options().handling().pickMin());
               if (pickable != null) {
                  items.add(node);
                  boxes.add(pickable);
               }
            } else {
               node.pickMatrix().invert(inverse);
               inverse.transformPosition(origin, localOrigin);
               inverse.transformDirection(direction, localDirection);
               float t = intersect(box, localOrigin, localDirection);
               if (t >= 0.0F && node.definition().precise()) {
                  t = node.preciseHit(localOrigin, localDirection, t);
               }

               if (t >= 0.0F && (best == null || t < best.distance())) {
                  Vector3f point = new Vector3f(direction).mul(t).add(origin);
                  best = new SceneInstance.Hit(node, t, point);
               }
            }
         }
      }

      Placing.Picked item = boxes.isEmpty() ? null : Placing.pick(boxes, origin, direction, best == null ? Float.MAX_VALUE : best.distance());
      if (item != null) {
         best = new SceneInstance.Hit(items.get(item.index()), item.distance(), new Vector3f(direction).mul(item.distance()).add(origin));
      }

      return best;
   }

   private static float intersect(Box box, Vector3fc origin, Vector3fc direction) {
      float tMin = 0.0F;
      float tMax = Float.MAX_VALUE;

      for (int axis = 0; axis < 3; axis++) {
         float o = origin.get(axis);
         float d = direction.get(axis);
         float min = box.from().get(axis);
         float max = box.to().get(axis);
         if (Math.abs(d) < 1.0E-7F) {
            if (o < min || o > max) {
               return -1.0F;
            }
         } else {
            float t1 = (min - o) / d;
            float t2 = (max - o) / d;
            if (t1 > t2) {
               float swap = t1;
               t1 = t2;
               t2 = swap;
            }

            tMin = Math.max(tMin, t1);
            tMax = Math.min(tMax, t2);
            if (tMin > tMax) {
               return -1.0F;
            }
         }
      }

      return tMin;
   }

   public record Hit(NodeInstance node, float distance, Vector3f point) {
   }

   public record InventoryHit(int slot, float distance) {
   }

   private final class PhysicsHost implements PlacedPhysics.Host {
      private final List<NodeInstance> items;

      PhysicsHost(List<NodeInstance> items) {
         this.items = items;
      }

      private PlacedItem item(int index) {
         return this.items.get(index).placed();
      }

      @Override
      public ItemStack stack(int index) {
         return this.item(index).stack();
      }

      @Override
      public PlacedPhysics.Solid solid(int index) {
         PlacedItem item = this.item(index);
         return item.pose() != null && item.shape() != null ? item.shape().solid() : null;
      }

      @Override
      public ItemPose pose(int index) {
         return this.item(index).pose();
      }

      @Override
      public void setPose(int index, ItemPose pose) {
         SceneInstance.this.station.state().setPose(this.item(index).slot(), pose);
         this.item(index).sync(SceneInstance.this.station.state());
      }

      @Override
      public SlotRef slot(int index) {
         return this.item(index).slot();
      }

      @Override
      public PlaceSurface surfaceOf(ItemPose pose) {
         return SceneInstance.this.surfaceOf(SceneInstance.this.placingOptions, pose);
      }

      @Override
      public boolean surfaceMoved(int index) {
         return SceneInstance.this.surfaceMove(index) != null;
      }

      @Override
      public boolean focused() {
         return SceneInstance.this.station.isFocused();
      }

      @Override
      public void perform(StationAction action) {
         SceneInstance.this.station.perform(action);
      }

      @Override
      public void hideWhileTaken(int index, long millis) {
         this.item(index).hideWhileTaken(millis);
      }

      @Override
      public void settled(int index, int under, float speed, float mass, boolean flat) {
         SlotRef slot = this.item(index).slot();
         SlotRef on = under >= 0 ? this.item(under).slot() : null;
         ItemPose pose = this.item(index).pose();
         Vector3f point = pose == null ? null : new Vector3f(pose.x(), pose.y(), pose.z());
         SceneInstance.this.station
            .onEvent(
               new SceneEvent.Landed(slot, on, speed, mass, flat),
               Reaction.On.LANDED,
               this.items.get(index).id(),
               slot.toString(),
               under >= 0 ? this.items.get(under).id() : null,
               on == null ? null : on.toString(),
               speed,
               point
            );
      }

      @Override
      public void impact(int index, int other, float speed, float mass, Vector3fc point) {
         SlotRef slot = this.item(index).slot();
         SlotRef hit = other >= 0 ? this.item(other).slot() : null;
         Vector3f at = new Vector3f(point);
         SceneInstance.this.station
            .onEvent(
               new SceneEvent.Impact(slot, hit, speed, mass, at),
               Reaction.On.IMPACT,
               this.items.get(index).id(),
               slot.toString(),
               other >= 0 ? this.items.get(other).id() : null,
               hit == null ? null : hit.toString(),
               speed,
               at
            );
      }

      @Override
      public float impactMinSpeed() {
         return SceneInstance.this.definition.feedback().impactMinSpeed();
      }

      @Override
      public void fellOff(int index) {
         SlotRef slot = this.item(index).slot();
         SceneInstance.this.station
            .onEvent(new SceneEvent.FellOff(slot), Reaction.On.FELL_OFF, this.items.get(index).id(), slot.toString(), null, null, 0.0F, null);
      }

      @Override
      public void landed(int index, float speed, float mass, boolean flat) {
         ItemPose pose = this.item(index).pose();
         if (pose != null) {
            UiSounds.landed(SceneInstance.this.station.toWorld(pose.x(), pose.y(), pose.z()), this.item(index).stack(), speed, mass, flat);
         }
      }
   }
}
