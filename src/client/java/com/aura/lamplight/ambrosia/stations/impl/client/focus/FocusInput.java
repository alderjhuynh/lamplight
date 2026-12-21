package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.mojang.blaze3d.platform.Window;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraGlance;
import com.aura.lamplight.ambrosia.stations.api.scene.CarryPlane;
import com.aura.lamplight.ambrosia.stations.api.scene.ControlBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.Grabbable;
import com.aura.lamplight.ambrosia.stations.api.scene.InterfaceOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.InventoryDrawer;
import com.aura.lamplight.ambrosia.stations.api.scene.InventoryLayout;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.PlaceSurface;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.PlacingPhysics;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.SlotBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.TankBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.Transform;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.Reaction;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerGrip;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerOptions;
import com.aura.lamplight.ambrosia.stations.api.state.ControlSpec;
import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import com.aura.lamplight.ambrosia.stations.api.state.TankSpec;
import com.aura.lamplight.ambrosia.stations.api.station.Authority;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.StationsClientRuntime;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Easing;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Spring;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.Exposure;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.ExposureTracker;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.PourStreams;
import com.aura.lamplight.ambrosia.stations.impl.client.menu.MenuSession;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.PlacedPhysics;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.Placing;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import com.aura.lamplight.ambrosia.stations.impl.liquid.LiquidVolume;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.impl.network.Presence;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class FocusInput {
   private static final FocusInput INSTANCE = new FocusInput();
   private static final long DOUBLE_CLICK_MS = 250L;
   private static final double KNOB_TRAVEL = 160.0;
   private static final double KNOB_DEAD_ZONE = 4.0;
   private static final long CONTROL_SEND_INTERVAL_MS = 60L;
   private static final long PRESENCE_INTERVAL_MS = 50L;
   private static final float FAR_LIMIT = 128.0F;
   private static final float STICK_HEIGHT = 1.4F;
   private static final String HELD_STACK = "";
   private static final float NEAREST_CARRY = 22.0F;
   private static final long QUICK_CLICK_MS = 220L;
   private static final double CLICK_TRAVEL = 5.0;
   private NodeInstance hovered;
   private int hoveredInventory = -1;
   private int sceneInventory = -1;
   private FocusInput.Gesture gesture;
   private FocusInput.Stroke ending;
   private double mouseX;
   private double mouseY;
   private long lastPresence;
   private boolean lastReportedCarry;
   private final List<StationAction.Target> spreadTargets = new ArrayList<>();
   private int spreadButton = -1;
   private static final int CLONE_SPREAD = 2;
   private static final int TWEAK_NONE = 0;
   private static final int TWEAK_RMB = 1;
   private static final int TWEAK_GATHER = 2;
   private static final int TWEAK_MOVE = 3;
   private int tweak = 0;
   private StationAction.Target tweakLast;
   private int spreadMouseButton = -1;
   private StationAction.Target lastClicked;
   private int lastButton;
   private long lastClickTime;
   private final Spring carry = new Spring(0.03F);
   private final Vector3f carryTarget = new Vector3f();
   private NodeInstance touched;
   private final Vector3f touchedAt = new Vector3f();
   private final Matrix4f touchedInverse = new Matrix4f();
   private final Vector3f lean = new Vector3f();
   private boolean carryInWorld;
   private boolean carryPlaced;
   private boolean carriedAsIcon;
   private float carrySize = 4.5F;
   private long lastFrame = Util.getNanos();
   private float frameDt;
   private boolean inventoryOpen;
   private float inventoryReveal;
   private StationAction.Target dragFrom;
   private int dragButton;
   private double dragX;
   private double dragY;
   private final Drawer drawer = new Drawer();
   private final Glance glance = new Glance();
   private final Neighbors neighbors = new Neighbors();
   private final Gains gains = new Gains();
   private final Placer placer = new Placer();
   private ClientStation stackStation;
   private final Set<NodeInstance> stackTouching = new HashSet<>();
   private final ExposureTracker stackExposure = new ExposureTracker(null);
   private ItemStack stackTouched = ItemStack.EMPTY;
   private final Vector3f stackLastAt = new Vector3f(Float.NaN, 0.0F, 0.0F);
   private final float[] stackSight = new float[3];
   private final float[] stackOther = new float[6];
   private final Vector3f stackScratch = new Vector3f();
   private static final float STACK_DEPTH_SLACK = 8.0F;

   private FocusInput() {
   }

   public static FocusInput get() {
      return INSTANCE;
   }

   public NodeInstance hovered() {
      return this.hovered;
   }

   public FocusInput.Work work(ClientStation station) {
      if (station.scene() == null) {
         return null;
      } else {
         PlayerOptions player = station.scene().definition().player();
         if (this.gesture instanceof FocusInput.NodeGrab grab) {
            Optional<PlayerGrip> grip = player.grip(grab.node.id());
            return grip.isPresent()
               ? new FocusInput.Work(grab.node.toScene(grip.get().at().x(), grip.get().at().y(), grip.get().at().z()), grab.node, true, true)
               : new FocusInput.Work(grab.node.toScene(grab.grip.x, grab.grip.y, grab.grip.z), grab.node, false, true);
         } else {
            if (!carriedStack().isEmpty() && this.carryInWorld) {
               return new FocusInput.Work(new Vector3f(this.carry.value()), null, false, true);
            }

            NodeInstance worked = this.gesture instanceof FocusInput.Stroke stroke
               ? stroke.node
               : (
                  this.gesture instanceof FocusInput.Turn turn
                     ? turn.node
                     : (this.gesture instanceof FocusInput.ControlDrag drag ? drag.node : (this.gesture instanceof FocusInput.Shove shove ? shove.node : null))
               );
            NodeInstance node = worked != null ? worked : this.hovered;
            if (node == null) {
               this.touched = null;
               return null;
            }

            Optional<PlayerGrip> grip = player.grip(node.id());
            if (grip.isPresent()) {
               return new FocusInput.Work(node.toScene(grip.get().at().x(), grip.get().at().y(), grip.get().at().z()), node, worked != null, worked != null);
            }

            SceneInstance.Hit hit = this.pick(station, candidate -> candidate == node);
            if (hit != null) {
               this.touched = node;
               node.matrix().invert(this.touchedInverse).transformPosition(hit.point(), this.touchedAt);
               return new FocusInput.Work(new Vector3f(hit.point()), node, false, worked != null);
            }

            if (this.touched != node) {
               this.touched = node;
               Box box = node.collider();
               this.touchedAt.set(box == null ? new Vector3f() : new Vector3f(box.from()).add(box.to()).mul(0.5F));
            }

            return new FocusInput.Work(node.toScene(this.touchedAt.x, this.touchedAt.y, this.touchedAt.z), node, false, worked != null);
         }
      }
   }

   public int hoveredInventorySlot() {
      return this.hoveredInventory >= 0 ? this.hoveredInventory : this.sceneInventory;
   }

   public FocusInput.Carried carried() {
      ItemStack stack = carriedStack();
      return stack.isEmpty()
         ? null
         : new FocusInput.Carried(
            stack, this.carry.value(), this.lean, this.carryInWorld, this.carrySize, this.mouseX, this.mouseY, this.placer.preview(), this.placer.landing()
         );
   }

   public boolean isSpreadTarget(StationAction.Target target) {
      return this.spreadTargets.size() > 1 && this.spreadTargets.contains(target);
   }

   public ItemStack spreadPreview(StationAction.Target target) {
      ClientStation station = station();
      ItemStack carried = carriedStack();
      if (station != null && !carried.isEmpty() && this.isSpreadTarget(target)) {
         ItemStack there = itemAt(station, target);
         int already = there.isEmpty() ? 0 : there.getCount();
         return carried.copyWithCount(Math.min(already + this.spreadEach(carried), carried.getMaxStackSize()));
      } else {
         return ItemStack.EMPTY;
      }
   }

   public int spreadLeft() {
      ClientStation station = station();
      ItemStack carried = carriedStack();
      if (station != null && !carried.isEmpty() && this.spreadTargets.size() >= 2) {
         int left = carried.getCount();

         for (StationAction.Target target : this.spreadTargets) {
            ItemStack there = itemAt(station, target);
            int already = there.isEmpty() ? 0 : there.getCount();
            left -= Math.min(already + this.spreadEach(carried), carried.getMaxStackSize()) - already;
         }

         return Math.max(0, left);
      } else {
         return -1;
      }
   }

   private int spreadEach(ItemStack carried) {
      if (this.spreadButton == 2) {
         return carried.getMaxStackSize();
      } else {
         return this.spreadButton == 1 ? 1 : carried.getCount() / this.spreadTargets.size();
      }
   }

   Drawer drawer() {
      return this.drawer;
   }

   Neighbors neighbors() {
      return this.neighbors;
   }

   Gains gains() {
      return this.gains;
   }

   Glance look() {
      return this.glance;
   }

   public boolean glance(String id) {
      ClientStation station = station();
      CameraGlance wanted = station == null ? null : FocusController.get().rig().glance(id).orElse(null);
      if (wanted == null) {
         return false;
      }

      CameraGlance before = this.glance.current();
      this.glance.lookAt(wanted);
      this.reportGlance(station, before);
      return true;
   }

   public void glanceBack() {
      CameraGlance before = this.glance.current();
      this.glance.lookBack();
      this.reportGlance(station(), before);
   }

   public String currentGlance() {
      CameraGlance current = this.glance.current();
      return current == null ? null : current.id();
   }

   private void reportGlance(ClientStation station, CameraGlance before) {
      CameraGlance now = this.glance.current();
      if (station != null && now != before) {
         if (before != null) {
            station.onEvent(new SceneEvent.Glance(before.id(), false));
         }

         if (now != null) {
            station.onEvent(new SceneEvent.Glance(now.id(), true));
         }
      }
   }

   public boolean toggleInventory() {
      ClientStation station = station();
      if (station != null && station.scene() != null && station.scene().definition().inventoryDrawer().isPresent()) {
         if (!station.scene().definition().inventoryDrawer().get().alwaysOpen()) {
            this.drawer.togglePin();
         }

         return true;
      } else {
         InventoryLayout layout = station != null && station.scene() != null ? station.scene().inventoryLayout() : null;
         if (layout != null && layout.show() == InventoryLayout.Show.TOGGLE) {
            this.inventoryOpen = !this.inventoryOpen;
            if (!this.inventoryOpen && this.hoveredInventory == -1) {
               this.sceneInventory = -1;
            }

            return true;
         } else {
            return false;
         }
      }
   }

   public boolean isInventoryShown() {
      ClientStation station = station();
      InventoryLayout layout = station != null && station.scene() != null ? station.scene().inventoryLayout() : null;
      return layout != null && (layout.show() == InventoryLayout.Show.ALWAYS || this.inventoryOpen || !carriedStack().isEmpty());
   }

   public boolean isInventoryOpen() {
      return this.drawer.isOpen() || this.isInventoryShown();
   }

   public void setInventoryOpen(boolean open) {
      this.drawer.setPinned(open);
      this.inventoryOpen = open;
   }

   public float inventoryReveal() {
      return this.inventoryReveal;
   }

   public boolean isHandFree() {
      return this.gesture == null && carriedStack().isEmpty();
   }

   public boolean isBusy() {
      return this.gesture != null || this.spreadButton >= 0;
   }

   boolean isHoldingObject() {
      return this.gesture != null;
   }

   public NodeInstance pourTarget() {
      return this.gesture instanceof FocusInput.NodeGrab grab ? grab.pourTarget : null;
   }

   public List<NodeInstance> pourCandidates() {
      return this.gesture instanceof FocusInput.NodeGrab grab ? grab.candidates : List.of();
   }

   FocusInput.Meter pourMeter() {
      return this.gesture instanceof FocusInput.NodeGrab grab ? grab.meter() : null;
   }

   public void cancel() {
      this.glanceBack();
      if (this.gesture != null) {
         this.gesture.cancel();
         this.gesture = null;
         this.sendPresence(Presence.NONE, true);
      }

      this.spreadTargets.clear();
      this.spreadButton = -1;
      this.dragFrom = null;
      this.carryPlaced = false;
      this.sceneInventory = -1;
      this.inventoryOpen = false;
      this.inventoryReveal = 0.0F;
      this.drawer.reset();
      this.placer.reset();
      this.setHovered(null);
   }

   private static ItemStack carriedStack() {
      LocalPlayer player = Minecraft.getInstance().player;
      return player == null ? ItemStack.EMPTY : player.containerMenu.getCarried();
   }

   void mouseMoved(double x, double y, int inventorySlot) {
      this.mouseX = x;
      this.mouseY = y;
      this.hoveredInventory = this.unlocked(inventorySlot);
   }

   private int unlocked(int slot) {
      ClientStation station = station();
      return slot >= 0 && station != null && slot == station.lockedSlot() ? -2 : slot;
   }

   void press(double x, double y, int button, boolean shift, int inventorySlot) {
      inventorySlot = this.unlocked(inventorySlot);
      this.mouseMoved(x, y, inventorySlot);
      ClientStation station = station();
      if (this.gesture instanceof FocusInput.NodeGrab grab && grab.isKept() || this.gesture instanceof FocusInput.Stroke stroke && stroke.held) {
         this.finishGesture();
      } else if (station != null && this.gesture == null && this.spreadButton < 0 && inventorySlot != -2) {
         this.tweak = 0;
         this.tweakLast = null;
         if (!this.tweakPress(station, button, shift)) {
            if (inventorySlot != -1 || !this.pressOnPlacing(station, x, y, button, shift)) {
               StationAction.Target target = inventorySlot >= 0 ? new StationAction.Target.Inventory(inventorySlot) : null;
               NodeInstance node = null;
               if (target == null) {
                  boolean holding = !carriedStack().isEmpty();
                  if (holding && this.offerCarried(station, button, shift)) {
                     return;
                  }

                  FocusInput.Picked picked = this.pickAll(
                     station,
                     candidate -> this.isClickable(candidate)
                        && (
                           holding
                              ? itemTarget(station, candidate.definition()) != null
                              : !shift || !candidate.definition().strokes() || candidate.definition().shiftStrokes()
                        )
                  );
                  node = picked.node();
                  target = picked.inventorySlot() >= 0
                     ? new StationAction.Target.Inventory(picked.inventorySlot())
                     : (node == null ? null : itemTarget(station, node.definition()));
               }

               if (target != null) {
                  this.clickItem(station, target, button, shift, node);
               } else if (station.type().authority() == Authority.MENU && !carriedStack().isEmpty() && inventorySlot == -1 && outsideBlock(station, x, y)) {
                  MenuSession.get().click(station, null, button, ContainerInput.PICKUP);
               } else if (button == 1 && !carriedStack().isEmpty() && station.scene().definition().putAway()) {
                  station.putAwayCarried();
               } else if (carriedStack().isEmpty()) {
                  if ((node == null || node.definition().control().isEmpty() && node.definition().grabbable().isEmpty() && !node.definition().strokes())
                     && button == 0
                     && FocusController.get().orbit() != null) {
                     this.gesture = new FocusInput.Orbit(station, node, x, y);
                  } else if (node != null) {
                     NodeDefinition definition = node.definition();
                     if (definition.control().isPresent()) {
                        this.startControl(station, node, definition.control().get(), x, y);
                     } else if (definition.grabbable().isPresent()) {
                        this.gesture = new FocusInput.NodeGrab(station, node, definition.grabbable().get(), x, y);
                        UiSounds.grab(node.id(), node.worldPosition());
                        station.onEvent(new SceneEvent.Grab(node.id()));
                     } else if (definition.strokes()) {
                        this.gesture = new FocusInput.Stroke(station, node, button, false);
                     } else {
                        station.onEvent(new SceneEvent.Click(node.id(), button));
                     }
                  }
               }
            }
         }
      }
   }

   private boolean offerCarried(ClientStation station, int button, boolean shift) {
      NodeInstance node = this.pickAll(station, candidate -> candidate.isEnabled() && !candidate.definition().trigger()).node();
      return node != null && station.itemClick(node.id(), carriedStack(), button, shift);
   }

   public Optional<Vector3f> cursorOn(ClientStation station, float height) {
      return planeAt(stationRay(station, this.mouseX, this.mouseY), height);
   }

   public Optional<Vector3f> screenOn(ClientStation station, float x, float y, float height) {
      Minecraft minecraft = Minecraft.getInstance();
      return planeAt(stationRay(station, x * minecraft.getWindow().getGuiScaledWidth(), y * minecraft.getWindow().getGuiScaledHeight()), height);
   }

   private static Optional<Vector3f> planeAt(FocusInput.StationRay ray, float height) {
      float t = Math.abs(ray.direction.y) < 1.0E-5F ? -1.0F : (height - ray.origin.y) / ray.direction.y;
      return t <= 0.0F ? Optional.empty() : Optional.of(new Vector3f(ray.direction).mul(t).add(ray.origin));
   }

   public Optional<Vector3f> pointerOn(ClientStation station, NodeInstance node, float height) {
      FocusInput.StationRay ray = stationRay(station, this.mouseX, this.mouseY);
      Matrix4f inverse = new Matrix4f(node.pickMatrix()).invert();
      Vector3f origin = inverse.transformPosition(new Vector3f(ray.origin));
      Vector3f direction = inverse.transformDirection(new Vector3f(ray.direction));
      float t = Math.abs(direction.y) < 1.0E-5F ? -1.0F : (height - origin.y) / direction.y;
      return t <= 0.0F ? Optional.empty() : Optional.of(new Vector3f(direction).mul(t).add(origin));
   }

   private boolean pressOnPlacing(ClientStation station, double x, double y, int button, boolean shift) {
      if (Placer.options(station) == null) {
         return false;
      }

      if (carriedStack().isEmpty() && button == 0 && !shift && station.scene().physics() != null) {
         NodeInstance pushed = this.pickAll(station, this::isClickable).node();
         if (pushed != null && pushed.placed() != null && pushed.placed().pose() != null) {
            this.gesture = new FocusInput.Shove(station, pushed, x, y);
            return true;
         }
      }

      if (!carriedStack().isEmpty()) {
         if (this.placer.preview() == null) {
            return false;
         }

         if (button == 1) {
            this.gesture = new FocusInput.Turn(station, null, x, y);
         } else {
            this.placeCarried(station);
         }

         return true;
      } else {
         NodeInstance node = button == 1 ? this.pickAll(station, this::isClickable).node() : null;
         if (node != null && node.placed() != null) {
            this.gesture = new FocusInput.Turn(station, node, x, y);
            return true;
         } else {
            return false;
         }
      }
   }

   private void placeCarried(ClientStation station) {
      this.placeCarried(station, 0);
   }

   private void placeCarried(ClientStation station, int count) {
      ItemPose pose = this.placer.preview();
      if (this.placer.place(station, carriedStack(), count) && !landingSounds(station)) {
         UiSounds.putDown(station.toWorld(pose.x(), pose.y(), pose.z()));
      }
   }

   private static boolean landingSounds(ClientStation station) {
      PlacingOptions options = Placer.options(station);
      return options != null && station.scene().physics() != null && options.physics().map(PlacingPhysics::landingSound).orElse(false);
   }

   private void clickItem(ClientStation station, StationAction.Target target, int button, boolean shift, NodeInstance node) {
      ItemStack carried = carriedStack();
      long now = Util.getMillis();
      boolean doubleClick = target.equals(this.lastClicked) && button == this.lastButton && now - this.lastClickTime < 250L;
      this.lastClicked = target;
      this.lastButton = button;
      this.lastClickTime = now;
      Vec3 at = node != null ? node.worldPosition() : station.center();
      if (!(
         target instanceof StationAction.Target.Inventory inventory
            && carried.isEmpty()
            && station.inventoryClick(inventory.index(), itemAt(station, target), button, shift)
      )) {
         if (shift) {
            if (station.perform(new StationAction.Click(target, button, StationAction.ClickKind.QUICK_MOVE))) {
               UiSounds.pickUp(at);
            }
         } else if (doubleClick && button == 0 && !carried.isEmpty() && !(target instanceof StationAction.Target.Output)) {
            station.perform(new StationAction.Click(target, 0, StationAction.ClickKind.PICKUP_ALL));
            this.lastClicked = null;
         } else if (!carried.isEmpty() && !(target instanceof StationAction.Target.Output)) {
            this.spreadButton = button;
            this.spreadMouseButton = button;
            this.spreadTargets.clear();
            this.spreadTargets.add(target);
         } else {
            boolean had = !itemAt(station, target).isEmpty();
            if (had && node != null && node.placed() != null && node.placed().pose() != null) {
               this.placer
                  .adopt(
                     station,
                     node.placed().stack(),
                     node.placed().slot().index(),
                     node.placed().pose(),
                     stationRay(station, this.mouseX, this.mouseY),
                     this.mouseX,
                     this.mouseY
                  );
            }

            if (station.perform(new StationAction.Click(target, button, StationAction.ClickKind.PICKUP)) && had) {
               UiSounds.pickUp(at);
               this.snapCarryTo(station, target, node);
               this.dragFrom = target;
               this.dragButton = button;
               this.dragX = this.mouseX;
               this.dragY = this.mouseY;
            }
         }
      }
   }

   private static boolean outsideBlock(ClientStation station, double x, double y) {
      FocusInput.StationRay ray = stationRay(station, x, y);
      float near = Float.NEGATIVE_INFINITY;
      float far = Float.POSITIVE_INFINITY;

      for (int axis = 0; axis < 3; axis++) {
         float origin = ray.origin().get(axis);
         float direction = ray.direction().get(axis);
         if (Math.abs(direction) < 1.0E-6F) {
            if (origin < -1.0F || origin > 17.0F) {
               return true;
            }
         } else {
            float a = (-1.0F - origin) / direction;
            float b = (17.0F - origin) / direction;
            near = Math.max(near, Math.min(a, b));
            far = Math.min(far, Math.max(a, b));
         }
      }

      return far < Math.max(near, 0.0F);
   }

   boolean menuKey(KeyEvent event, boolean control) {
      ClientStation station = station();
      LocalPlayer player = Minecraft.getInstance().player;
      if (station != null && player != null && station.type().authority() == Authority.MENU && this.gesture == null) {
         StationAction.Target target = this.hoveredInventory >= 0
            ? new StationAction.Target.Inventory(this.hoveredInventory)
            : (this.hovered != null ? itemTarget(station, this.hovered.definition()) : null);
         if (target == null) {
            return false;
         }

         Options options = Minecraft.getInstance().options;
         MenuSession session = MenuSession.get();
         if (carriedStack().isEmpty()) {
            if (options.keySwapOffhand.matches(event)) {
               session.click(station, target, 40, ContainerInput.SWAP);
               return true;
            }

            for (int i = 0; i < 9; i++) {
               if (options.keyHotbarSlots[i].matches(event)) {
                  session.click(station, target, i, ContainerInput.SWAP);
                  return true;
               }
            }
         }

         if (!itemAt(station, target).isEmpty()) {
            if (options.keyPickItem.matches(event)) {
               session.click(station, target, 2, ContainerInput.CLONE);
               return true;
            }

            if (options.keyDrop.matches(event)) {
               session.click(station, target, control ? 1 : 0, ContainerInput.THROW);
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   boolean menuPick(MouseButtonEvent event) {
      ClientStation station = station();
      if (station != null && this.gesture == null && Minecraft.getInstance().options.keyPickItem.matchesMouse(event)) {
         StationAction.Target target = this.targetUnderCursor(station);
         boolean menu = station.type().authority() == Authority.MENU;
         if (target != null && !(target instanceof StationAction.Target.Output) && !carriedStack().isEmpty() && this.spreadButton < 0) {
            ItemStack there = itemAt(station, target);
            if (there.isEmpty() || ItemStack.isSameItemSameComponents(there, carriedStack())) {
               boolean creative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.getAbilities().instabuild;
               this.spreadButton = menu && creative ? 2 : 0;
               this.spreadMouseButton = FocusScreen.containerButton(event);
               this.spreadTargets.clear();
               this.spreadTargets.add(target);
               return true;
            }
         }

         if (menu && target != null && !itemAt(station, target).isEmpty()) {
            MenuSession.get().click(station, target, 2, ContainerInput.CLONE);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean wheelWithStack(ClientStation station, double amount) {
      StationAction.Target target = this.targetUnderCursor(station);
      ItemStack carried = carriedStack();
      if (target != null && !(target instanceof StationAction.Target.Output)) {
         ItemStack there = itemAt(station, target);
         boolean same = !there.isEmpty() && ItemStack.isSameItemSameComponents(there, carried);
         if (!(amount < 0.0)) {
            if (same && carried.getCount() < carried.getMaxStackSize()) {
               StationAction.Target spare = emptyInventorySlot(target);
               if (spare == null) {
                  return true;
               }

               int left = there.getCount() - 1;
               if (!station.perform(new StationAction.Click(spare, 0, StationAction.ClickKind.PICKUP))) {
                  return true;
               }

               if (!station.perform(new StationAction.Click(target, 0, StationAction.ClickKind.PICKUP))) {
                  station.perform(new StationAction.Click(spare, 0, StationAction.ClickKind.PICKUP));
                  return true;
               }

               station.perform(new StationAction.Click(spare, 1, StationAction.ClickKind.PICKUP));
               if (left > 0) {
                  station.perform(new StationAction.Click(target, 0, StationAction.ClickKind.PICKUP));
               }

               if (station.perform(new StationAction.Click(spare, 0, StationAction.ClickKind.PICKUP))) {
                  UiSounds.pickUp(Vec3.atCenterOf(station.pos()));
               }

               return true;
            } else {
               return true;
            }
         } else {
            if ((there.isEmpty() || same && there.getCount() < there.getMaxStackSize())
               && station.perform(new StationAction.Click(target, 1, StationAction.ClickKind.PICKUP))) {
               UiSounds.putDown(Vec3.atCenterOf(station.pos()));
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static StationAction.Target emptyInventorySlot(StationAction.Target not) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null) {
         return null;
      }

      for (int i = 0; i < 36; i++) {
         StationAction.Target slot = new StationAction.Target.Inventory(i);
         if (!slot.equals(not) && player.getInventory().getItem(i).isEmpty()) {
            return slot;
         }
      }

      return null;
   }

   private StationAction.Target targetUnderCursor(ClientStation station) {
      StationAction.Target target = this.hoveredInventory >= 0 ? new StationAction.Target.Inventory(this.hoveredInventory) : null;
      if (target == null && this.hoveredInventory == -1) {
         FocusInput.Picked picked = this.pickAll(station, candidate -> this.isClickable(candidate) && itemTarget(station, candidate.definition()) != null);
         target = picked.inventorySlot() >= 0
            ? new StationAction.Target.Inventory(picked.inventorySlot())
            : (picked.node() == null ? null : itemTarget(station, picked.node().definition()));
      }

      return target;
   }

   private boolean tweakPress(ClientStation station, int button, boolean shift) {
      boolean holding = !carriedStack().isEmpty();
      if (button == 1 && holding && !shift && MouseTweaksMode.rmb()) {
         if (this.hoveredInventory == -1 && this.offerCarried(station, button, false)) {
            return true;
         } else {
            StationAction.Target target = this.targetUnderCursor(station);
            if (target != null && !(target instanceof StationAction.Target.Output)) {
               this.tweak = 1;
               this.tweakLast = target;
               this.lastClicked = target;
               this.lastButton = button;
               this.lastClickTime = Util.getMillis();
               this.putOne(station, target);
               return true;
            } else {
               return false;
            }
         }
      } else {
         if (button == 0 && !holding && shift && MouseTweaksMode.lmbWithoutItem()) {
            this.tweak = 3;
            this.tweakLast = this.targetUnderCursor(station);
         } else if (button == 0 && !holding && !shift && MouseTweaksMode.lmbWithItem()) {
            this.tweak = 2;
            this.tweakLast = this.targetUnderCursor(station);
         }

         return false;
      }
   }

   private void tweakDrag(ClientStation station) {
      StationAction.Target target = this.targetUnderCursor(station);
      if (target == null) {
         this.tweakLast = null;
      } else if (!target.equals(this.tweakLast) && !(target instanceof StationAction.Target.Output)) {
         this.tweakLast = target;
         ItemStack carried = carriedStack();
         ItemStack there = itemAt(station, target);
         switch (this.tweak) {
            case 1:
               if (!carried.isEmpty()) {
                  this.putOne(station, target);
               }
               break;
            case 2:
               if (carried.isEmpty() || there.isEmpty() || !ItemStack.isSameItemSameComponents(there, carried)) {
                  return;
               }

               this.dragFrom = null;
               if (hasShiftDown()) {
                  this.shiftClick(station, target);
               } else if (there.getCount() + carried.getCount() <= carried.getMaxStackSize()) {
                  station.perform(new StationAction.Click(target, 0, StationAction.ClickKind.PICKUP));
                  if (station.perform(new StationAction.Click(target, 0, StationAction.ClickKind.PICKUP))) {
                     UiSounds.pickUp(Vec3.atCenterOf(station.pos()));
                  }
               }
               break;
            case 3:
               if (!there.isEmpty()) {
                  this.shiftClick(station, target);
               }
         }
      }
   }

   private void putOne(ClientStation station, StationAction.Target target) {
      ItemStack carried = carriedStack();
      ItemStack there = itemAt(station, target);
      boolean takes = there.isEmpty() || ItemStack.isSameItemSameComponents(there, carried) && there.getCount() < there.getMaxStackSize();
      if (takes && station.perform(new StationAction.Click(target, 1, StationAction.ClickKind.PICKUP))) {
         UiSounds.putDown(Vec3.atCenterOf(station.pos()));
      }
   }

   private void shiftClick(ClientStation station, StationAction.Target target) {
      if (!(target instanceof StationAction.Target.Inventory inventory && station.inventoryClick(inventory.index(), itemAt(station, target), 0, true))) {
         if (station.perform(new StationAction.Click(target, 0, StationAction.ClickKind.QUICK_MOVE))) {
            UiSounds.pickUp(Vec3.atCenterOf(station.pos()));
         }
      }
   }

   private static boolean hasShiftDown() {
      return Minecraft.getInstance().hasShiftDown();
   }

   void drag(double x, double y, int inventorySlot) {
      inventorySlot = this.unlocked(inventorySlot);
      this.mouseMoved(x, y, inventorySlot);
      ClientStation station = station();
      if (station != null) {
         if (this.gesture != null) {
            this.gesture.drag(x, y);
         } else if (this.tweak != 0 && this.spreadButton < 0) {
            this.tweakDrag(station);
         } else if (this.spreadButton >= 0) {
            StationAction.Target target = inventorySlot >= 0 ? new StationAction.Target.Inventory(inventorySlot) : null;
            if (target == null && inventorySlot == -1) {
               FocusInput.Picked picked = this.pickAll(station, FocusInput::isFixedSlot);
               if (picked.inventorySlot() >= 0) {
                  target = new StationAction.Target.Inventory(picked.inventorySlot());
               } else if (picked.node() != null) {
                  target = new StationAction.Target.Station(picked.node().definition().slot().get().slot());
               }
            }

            ItemStack carried = carriedStack();
            if (target != null
               && !(target instanceof StationAction.Target.Output)
               && !this.spreadTargets.contains(target)
               && (this.spreadButton == 2 || carried.getCount() > this.spreadTargets.size())) {
               ItemStack there = itemAt(station, target);
               if (there.isEmpty() || ItemStack.isSameItemSameComponents(there, carried)) {
                  this.spreadTargets.add(target);
               }
            }
         }
      }
   }

   void release(double x, double y, int button, int inventorySlot) {
      inventorySlot = this.unlocked(inventorySlot);
      this.mouseMoved(x, y, inventorySlot);
      ClientStation station = station();
      if (this.tweak != 0) {
         boolean done = this.tweak == 1 || this.tweak == 3;
         this.tweak = 0;
         this.tweakLast = null;
         if (done && this.gesture == null) {
            return;
         }
      }

      if (this.gesture != null) {
         if (!(this.gesture instanceof FocusInput.NodeGrab grab && grab.keepAfterRelease(x, y))) {
            this.finishGesture();
         }
      } else {
         if (station != null && this.dragFrom != null && button == this.dragButton) {
            this.dropDragged(station, x, y, inventorySlot);
         }

         if (station != null && this.spreadButton >= 0 && button == this.spreadMouseButton) {
            if (this.spreadMouseButton != 0 && this.spreadMouseButton != 1) {
               if (this.spreadTargets.size() > 1 && station.perform(new StationAction.Spread(this.spreadTargets, this.spreadButton))) {
                  UiSounds.putDown(Vec3.atCenterOf(station.pos()));
               }

               this.spreadTargets.clear();
               this.spreadButton = -1;
            } else {
               if (this.spreadTargets.size() > 1) {
                  if (station.perform(new StationAction.Spread(this.spreadTargets, this.spreadButton))) {
                     UiSounds.putDown(station.center());
                  }
               } else if (this.spreadTargets.size() == 1) {
                  StationAction.Target target = this.spreadTargets.get(0);
                  if (station.perform(new StationAction.Click(target, this.spreadButton, StationAction.ClickKind.PICKUP))) {
                     UiSounds.putDown(target instanceof StationAction.Target.Station && this.hovered != null ? this.hovered.worldPosition() : station.center());
                  }
               }

               this.spreadTargets.clear();
               this.spreadButton = -1;
            }
         }
      }
   }

   private void finishGesture() {
      FocusInput.Gesture finished = this.gesture;
      this.gesture = null;
      finished.release();
      this.sendPresence(Presence.NONE, true);
   }

   private void dropDragged(ClientStation station, double x, double y, int inventorySlot) {
      StationAction.Target from = this.dragFrom;
      this.dragFrom = null;
      if (!(Math.hypot(x - this.dragX, y - this.dragY) < 5.0) && !carriedStack().isEmpty()) {
         if (inventorySlot == -1 && this.placer.preview() != null) {
            this.placeCarried(station);
         } else if (inventorySlot != -1 || !this.offerCarried(station, this.dragButton, false)) {
            StationAction.Target to = inventorySlot >= 0 ? new StationAction.Target.Inventory(inventorySlot) : null;
            NodeInstance node = null;
            if (to == null && inventorySlot == -1) {
               FocusInput.Picked picked = this.pickAll(
                  station, candidate -> isFixedSlot(candidate) || candidate.definition().dropZone().isPresent() && this.isClickable(candidate)
               );
               node = picked.node();
               to = picked.inventorySlot() >= 0
                  ? new StationAction.Target.Inventory(picked.inventorySlot())
                  : (node == null ? null : itemTarget(station, node.definition()));
            }

            if (to != null && !to.equals(from) && station.perform(new StationAction.Click(to, this.dragButton, StationAction.ClickKind.PICKUP))) {
               UiSounds.putDown(node != null ? node.worldPosition() : station.center());
            }
         }
      }
   }

   void scroll(double x, double y, double amount) {
      this.mouseMoved(x, y, this.hoveredInventory);
      ClientStation station = station();
      if (this.gesture instanceof FocusInput.NodeGrab grab) {
         grab.scroll(amount);
      } else {
         boolean offered = false;
         if (station != null && this.gesture == null && this.spreadButton < 0 && !carriedStack().isEmpty() && amount != 0.0) {
            if (this.hoveredInventory == -1) {
               offered = true;
               if (station.scroll(this.hovered != null ? this.hovered.id() : null, amount)) {
                  return;
               }
            }

            if (this.wheelWithStack(station, amount)) {
               return;
            }
         }

         if (station != null && this.gesture == null && station.type().authority() == Authority.MENU) {
            StationAction.Target under = this.hoveredInventory >= 0
               ? new StationAction.Target.Inventory(this.hoveredInventory)
               : (this.hovered != null ? itemTarget(station, this.hovered.definition()) : null);
            if (under != null) {
               MenuSession.get().wheel(station, under, amount);
               return;
            }
         }

         if (station != null && this.gesture == null && this.hoveredInventory == -1) {
            if (offered || !station.scroll(this.hovered != null ? this.hovered.id() : null, amount)) {
               if (!this.scrollOnPlacing(station, amount)) {
                  SceneInstance.Hit hit = this.pick(station, this::isClickable);
                  if (hit != null && !hit.node().definition().control().isEmpty()) {
                     NodeInstance node = hit.node();
                     node.definition().control().ifPresent(control -> {
                        ControlSpec spec = station.type().schema().controls().get(control.control());
                        if (spec != null && !spec.isButton() && !spec.isLocked() && control.type() != ControlBinding.Type.BUTTON) {
                           float step = spec.steps() > 0 ? (spec.max() - spec.min()) / spec.steps() : (spec.max() - spec.min()) / 20.0F;
                           float value = spec.sanitize(station.state().getControl(control.control()) + (float)Math.signum(amount) * step);
                           this.setControl(station, node, control, spec, value, true);
                        }
                     });
                  } else {
                     FocusController.get().zoomBy(amount);
                  }
               }
            }
         }
      }
   }

   private boolean scrollOnPlacing(ClientStation station, double amount) {
      PlacingOptions options = Placer.options(station);
      if (options == null) {
         return false;
      }

      boolean tilt = FocusScreen.shift();
      boolean size = FocusScreen.control();
      Vector3f right = screenRight(station);
      if (this.placer.preview() != null) {
         this.placer.scrollCarried(options, amount, tilt, size, right);
      } else {
         if (this.hovered == null || this.hovered.placed() == null) {
            return false;
         }

         this.placer.scrollPlaced(station, this.hovered, amount, tilt, size, right);
      }

      UiSounds.detent(null, station.center(), 0.5F);
      return true;
   }

   private static Vector3f screenRight(ClientStation station) {
      Window window = Minecraft.getInstance().getWindow();
      return new Vector3f(stationRay(station, window.getGuiScaledWidth() / 2.0, window.getGuiScaledHeight() / 2.0).direction)
         .cross(0.0F, 1.0F, 0.0F)
         .normalize();
   }

   public void frameFromRenderer() {
      long now = Util.getNanos();
      float dt = Math.min((float)(now - this.lastFrame) / 1.0E9F, 0.1F);
      this.lastFrame = now;
      ClientStation station = station();
      if (this.stackStation != null && this.stackStation != station) {
         this.endStackContacts();
      }

      if (station != null && station.scene() != null && Projector.isValid()) {
         this.frameDt = dt;
         this.watchGains(station, dt);
         float revealTarget = this.isInventoryShown() ? 1.0F : 0.0F;
         this.inventoryReveal = this.inventoryReveal
            + Math.signum(revealTarget - this.inventoryReveal) * Math.min(Math.abs(revealTarget - this.inventoryReveal), dt * 4.0F);
         this.updateGlance(station, dt);
         if (!this.updateNeighbors(station, dt)) {
            if (this.gesture != null) {
               this.gesture.frame();
               if (this.gesture != null && station.type().authority() == Authority.SERVER) {
                  Presence presence = this.gesture.presence();
                  if (presence != null) {
                     this.sendPresence(presence, false);
                  }
               }
            }

            boolean carrying = !carriedStack().isEmpty();
            if (this.gesture == null || this.gesture instanceof FocusInput.NodeGrab) {
               Predicate<NodeInstance> filter = carrying
                  ? candidate -> isFixedSlot(candidate)
                     || (candidate.definition().dropZone().isPresent() || candidate.definition().takesItems()) && this.isClickable(candidate)
                  : this::isClickable;
               FocusInput.Picked picked = this.hoveredInventory != -1 ? FocusInput.Picked.NONE : this.pickAll(station, filter);
               this.sceneInventory = picked.inventorySlot();
               this.setHovered(picked.node());
            }

            this.updateCarry(station, dt, carrying);
            this.stackContacts(station, dt, carrying);
            this.reportCarry(station);
            if (this.gesture == null && !carrying && this.hovered != null && this.hovered.definition().strokes()) {
               station.onEvent(new SceneEvent.Stroke(this.hovered.id(), SceneEvent.Stroke.Phase.HOVER, -1, this.strokePoint(station, this.hovered)));
            }
         }
      }
   }

   private void stackContacts(ClientStation station, float dt, boolean carrying) {
      if (carrying && this.carryInWorld && !(this.gesture instanceof FocusInput.NodeGrab)) {
         ItemStack stack = carriedStack();
         if (this.stackStation != null && !ItemStack.isSameItemSameComponents(stack, this.stackTouched)) {
            this.endStackContacts();
         }

         if (this.stackStation == null) {
            this.stackStation = station;
            this.stackTouched = stack.copy();
         }

         Vector3fc at = this.carry.value();
         float speed = !Float.isNaN(this.stackLastAt.x) && !(dt <= 0.0F) ? this.stackLastAt.distance(at.x(), at.y(), at.z()) / dt : 0.0F;
         this.stackLastAt.set(at);
         float half = this.carrySize * 0.5F;
         Vector3f eye = stationRay(station, this.mouseX, this.mouseY).origin();
         Vector3f sight = this.stackScratch.set(at).sub(eye);
         float distance = sight.length();
         if (!(distance < 0.001F)) {
            sight.div(distance);
            this.stackSight[0] = sight.x;
            this.stackSight[1] = sight.y;
            this.stackSight[2] = sight.z;

            for (NodeInstance other : station.scene().nodes()) {
               boolean marked = Exposure.canBeMarked(other.definition());
               if (other.collider() != null && (other.definition().trigger() || marked)) {
                  boolean overlaps = false;
                  if (other.isVisible()) {
                     float[] box = CarryContacts.bounds(other, other.collider().from(), other.collider().to(), this.stackOther, this.stackScratch);
                     overlaps = seenIn(eye, this.stackSight, distance, box, half);
                  }

                  if (overlaps && this.stackTouching.add(other)) {
                     station.onEvent(
                        new SceneEvent.ItemContact(stack.copy(), other.id(), true, speed), Reaction.On.ITEM_CONTACT, null, null, other.id(), null, speed, null
                     );
                     if (marked) {
                        this.stackExposure.touch(station, other.id());
                     }
                  } else if (!overlaps && this.stackTouching.remove(other)) {
                     station.onEvent(
                        new SceneEvent.ItemContact(stack.copy(), other.id(), false, speed),
                        Reaction.On.ITEM_CONTACT_END,
                        null,
                        null,
                        other.id(),
                        null,
                        speed,
                        null
                     );
                     this.stackExposure.leave(station, other.id());
                  }
               }
            }
         }
      } else {
         if (this.stackStation != null) {
            this.endStackContacts();
         }

         this.stackLastAt.set(Float.NaN, 0.0F, 0.0F);
      }
   }

   private static boolean seenIn(Vector3f eye, float[] direction, float distance, float[] box, float grow) {
      float near = -Float.MAX_VALUE;
      float far = Float.MAX_VALUE;

      for (int axis = 0; axis < 3; axis++) {
         float lo = box[axis] - grow;
         float hi = box[axis + 3] + grow;
         float d = direction[axis];
         float o = axis == 0 ? eye.x : (axis == 1 ? eye.y : eye.z);
         if (Math.abs(d) < 1.0E-6F) {
            if (o < lo || o > hi) {
               return false;
            }
         } else {
            float t0 = (lo - o) / d;
            float t1 = (hi - o) / d;
            near = Math.max(near, Math.min(t0, t1));
            far = Math.min(far, Math.max(t0, t1));
         }
      }

      return near <= far && far >= 0.0F && distance >= near - 8.0F && distance <= far + 8.0F;
   }

   private void endStackContacts() {
      ClientStation station = this.stackStation;
      this.stackStation = null;
      if (station != null) {
         for (NodeInstance other : this.stackTouching) {
            station.onEvent(
               new SceneEvent.ItemContact(this.stackTouched.copy(), other.id(), false, 0.0F),
               Reaction.On.ITEM_CONTACT_END,
               null,
               null,
               other.id(),
               null,
               0.0F,
               null
            );
         }

         this.stackTouching.clear();
         this.stackExposure.clear(station);
         this.stackTouched = ItemStack.EMPTY;
      }
   }

   private Vector3f strokePoint(ClientStation station, NodeInstance node) {
      FocusInput.StationRay ray = stationRay(station, this.mouseX, this.mouseY);
      Window window = Minecraft.getInstance().getWindow();
      Vector3f facing = new Vector3f(stationRay(station, window.getGuiScaledWidth() / 2.0, window.getGuiScaledHeight() / 2.0).direction);
      facing.y = 0.0F;
      facing.normalize();
      Vector3f origin = node.matrix().transformPosition(new Vector3f());
      float along = ray.direction.dot(facing);
      float t = Math.abs(along) < 1.0E-5F ? 0.0F : new Vector3f(origin).sub(ray.origin).dot(facing) / along;
      return new Vector3f(ray.direction).mul(t).add(ray.origin);
   }

   private void updateGlance(ClientStation station, float dt) {
      List<CameraGlance> glances = station.scene().definition().camera().glances();
      if (!glances.isEmpty()) {
         Window window = Minecraft.getInstance().getWindow();
         float u = (float)(this.mouseX / window.getGuiScaledWidth());
         float v = (float)(this.mouseY / window.getGuiScaledHeight());
         boolean free = !this.isBusy() && this.hoveredInventory == -1 && !this.drawer.isOpen() && !FocusScreen.isCovered();
         CameraGlance before = this.glance.current();
         this.glance.watch(glances, u, v, dt, free, carriedStack());
         this.reportGlance(station, before);
      }
   }

   private void watchGains(ClientStation station, float dt) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         Vector3fc target = FocusController.get().baseTarget();
         Vector2f from = Projector.toScreen(station.toWorld(target.x(), target.y(), target.z()));
         Window window = Minecraft.getInstance().getWindow();
         if (from == null) {
            from = new Vector2f(window.getGuiScaledWidth() / 2.0F, window.getGuiScaledHeight() / 2.0F);
         }

         this.gains.watch(player.getInventory(), carriedStack(), dt, station.scene().definition().gains(), from);
      }
   }

   private boolean updateNeighbors(ClientStation station, float dt) {
      Window window = Minecraft.getInstance().getWindow();
      float u = (float)(this.mouseX / window.getGuiScaledWidth());
      float v = (float)(this.mouseY / window.getGuiScaledHeight());
      Neighbors.Neighbor next = this.neighbors.watch(station, u, v, dt, this.mayGoOver());
      return next != null && StationsClientRuntime.goOver(next.pos(), next.rules().time());
   }

   boolean goOverByKey(InventoryDrawer.Side edge) {
      FocusController focus = FocusController.get();
      ClientStation station = !focus.isInteractive() && !focus.isGoingOver() ? null : focus.station();
      Neighbors.Neighbor next = station != null && station.scene() != null ? this.neighbors.towards(station, edge) : null;
      return next != null
            && next.rules().keys()
            && !this.isBusy()
            && !FocusScreen.isCovered()
            && carriedStack().isEmpty()
            && this.glance.current() == null
            && !(this.glance.amount() > 0.0F)
         ? StationsClientRuntime.goOver(next.pos(), next.rules().time())
         : false;
   }

   boolean mayGoOver() {
      return !this.isBusy()
         && this.hoveredInventory == -1
         && !FocusScreen.isCovered()
         && carriedStack().isEmpty()
         && this.glance.current() == null
         && this.glance.amount() <= 0.0F;
   }

   private void updateCarry(ClientStation station, float dt, boolean carrying) {
      boolean overWorld = this.hoveredInventory == -1 && FocusScreen.isOverWorld(this.mouseX, this.mouseY);
      this.placer
         .update(
            station,
            stationRay(station, this.mouseX, this.mouseY),
            this.mouseX,
            this.mouseY,
            carriedStack(),
            overWorld,
            this.gesture instanceof FocusInput.Turn,
            dt
         );
      if (!carrying) {
         this.carryPlaced = false;
         this.carryInWorld = false;
         this.carriedAsIcon = false;
      } else {
         ItemPose preview = this.placer.preview();
         InterfaceOptions options = station.scene().definition().ui();
         boolean overSlot = options.carryStick() && this.hovered != null && this.hovered.definition().slot().isPresent();
         boolean overInventory = options.carryStick() && this.sceneInventory >= 0;
         Vector3f onSurface = onCarrySurface(stationRay(station, this.mouseX, this.mouseY), station.scene().definition(), "", options.carryLift());
         if (preview != null && this.placer.hopPosition() != null) {
            this.carryTarget.set(this.placer.hopPosition());
            this.carry.setHalfLife(0.004F);
         } else if (preview != null) {
            this.carryTarget.set(preview.x(), preview.y() + preview.lift(), preview.z());
            Matrix4f move = station.scene().surfaceMoveOf(Placer.options(station), preview);
            if (move != null) {
               move.transformPosition(this.carryTarget);
            }

            this.carry.setHalfLife(this.placer.glides() ? 0.004F : 0.02F);
         } else if (overSlot) {
            this.carryTarget.set(this.hovered.matrix().transformPosition(new Vector3f(0.0F, 1.4F, 0.0F)));
            this.carrySize = this.hovered.definition().slot().get().shownItemSize();
            this.carry.setHalfLife(0.045F);
         } else if (overInventory) {
            this.carryTarget.set(station.scene().inventorySlot(this.sceneInventory).transformPosition(new Vector3f(0.0F, 1.4F, 0.0F)));
            this.carrySize = station.scene().inventoryLayout().size();
            this.carry.setHalfLife(0.045F);
         } else {
            if (onSurface != null) {
               this.carryTarget.set(onSurface);
            }

            this.carry.setHalfLife(0.02F);
            if (this.hovered != null && this.hovered.definition().dropZone().isPresent()) {
               this.carrySize = this.zoneItemSize(station, this.hovered.definition().dropZone().get());
            }
         }

         boolean inAir = onSurface != null
            && Placer.options(station) == null
            && onSurface.distance(stationRay(station, this.mouseX, this.mouseY).origin) >= 22.0F;
         this.carryInWorld = overWorld && (preview != null || overSlot || overInventory || this.sceneInventory >= 0 || inAir);
         if (!this.carryPlaced || this.carryInWorld && this.carriedAsIcon) {
            this.carry.snap(this.carryTarget);
            this.carryPlaced = true;
         }

         this.carriedAsIcon = !this.carryInWorld;
         this.carry.update(this.carryTarget, dt);
         Vector3fc velocity = this.carry.velocity();
         float time = (float)Util.getMillis() / 1000.0F;
         float sway = options.carrySway();
         float leanX = sway * (Clamp.clamp(-velocity.z() * 0.9F, -28.0F, 28.0F) + (float)Math.sin(time * 2.1F) * 2.0F);
         float leanZ = sway * (Clamp.clamp(velocity.x() * 0.9F, -28.0F, 28.0F) + (float)Math.sin(time * 1.7F + 1.0F) * 2.0F);
         this.lean.set(Easing.approach(this.lean.x, leanX, 0.06F, dt), 0.0F, Easing.approach(this.lean.z, leanZ, 0.06F, dt));
      }
   }

   private float zoneItemSize(ClientStation station, String group) {
      for (NodeInstance node : station.scene().nodes()) {
         SlotBinding slot = node.definition().slot().orElse(null);
         if (slot != null && slot.slot().group().equals(group)) {
            return slot.shownItemSize();
         }
      }

      return this.carrySize;
   }

   private void snapCarryTo(ClientStation station, StationAction.Target target, NodeInstance node) {
      if (node != null) {
         Vector3f at = node.matrix().transformPosition(new Vector3f());
         this.carry.snap(at);
         this.carryPlaced = true;
         node.definition().slot().ifPresent(slot -> this.carrySize = slot.shownItemSize());
      } else if (target instanceof StationAction.Target.Inventory inventory && station.scene().inventoryLayout() != null) {
         this.carry.snap(station.scene().inventorySlot(inventory.index()).transformPosition(new Vector3f()));
         this.carryPlaced = true;
         this.carrySize = station.scene().inventoryLayout().size();
      } else if (target instanceof StationAction.Target.Inventory) {
         InventoryDrawer drawerOptions = station.scene().definition().inventoryDrawer().orElse(null);
         if (drawerOptions != null && drawerOptions.carrySize().isPresent()) {
            this.carrySize = drawerOptions.carrySize().get();
         }
      }
   }

   private FocusInput.Picked pickAll(ClientStation station, Predicate<NodeInstance> filter) {
      FocusInput.StationRay ray = stationRay(station, this.mouseX, this.mouseY);
      SceneInstance.Hit hit = station.scene().pick(ray.origin, ray.direction, filter);
      SceneInstance.InventoryHit slot = this.isInventoryShown() ? station.scene().pickInventory(ray.origin, ray.direction) : null;
      if (slot == null || hit != null && !(slot.distance() < hit.distance())) {
         return new FocusInput.Picked(hit == null ? null : hit.node(), -1);
      } else {
         return slot.slot() == station.lockedSlot() ? FocusInput.Picked.NONE : new FocusInput.Picked(null, slot.slot());
      }
   }

   private boolean isClickable(NodeInstance node) {
      NodeDefinition definition = node.definition();
      if (definition.trigger() || !node.isEnabled()) {
         return false;
      } else if (definition.dropZone().isPresent()) {
         return zoneSlot(station(), definition.dropZone().get(), carriedStack()) != null;
      } else if (definition.tooltip().isPresent() || node.tooltipOverride() != null) {
         return true;
      } else {
         return definition.control().isPresent() ? !isLockedControl(station(), definition) : definition.isInteractive() || definition.collider().isPresent();
      }
   }

   public static boolean isLockedControl(ClientStation station, NodeDefinition definition) {
      if (station != null && !definition.control().isEmpty()) {
         ControlSpec spec = station.type().schema().controls().get(definition.control().get().control());
         return spec == null || spec.isLocked();
      } else {
         return false;
      }
   }

   private static boolean isFixedSlot(NodeInstance node) {
      return node.definition().slot().isPresent() && node.placed() == null;
   }

   private static SlotRef zoneSlot(ClientStation station, String group, ItemStack stack) {
      StationSchema.SlotGroup slots = station == null ? null : station.type().schema().slotGroups().get(group);
      if (slots != null && !stack.isEmpty() && slots.rules().accepts().test(stack)) {
         SlotRef empty = null;

         for (int i = 0; i < slots.size(); i++) {
            SlotRef ref = slots.ref(i);
            ItemStack there = station.state().getItem(ref);
            if (station.state().storageAccepts(ref, stack)) {
               if (there.isEmpty()) {
                  empty = empty == null ? ref : empty;
               } else if (ItemStack.isSameItemSameComponents(there, stack)
                  && there.getCount() < Math.min(slots.rules().limitFor(there), station.state().storageLimit(ref, there))) {
                  return ref;
               }
            }
         }

         return empty;
      } else {
         return null;
      }
   }

   public static StationAction.Target itemTarget(ClientStation station, NodeDefinition definition) {
      if (definition.dropZone().isPresent()) {
         SlotRef slot = zoneSlot(station, definition.dropZone().get(), carriedStack());
         return slot == null ? null : new StationAction.Target.Station(slot);
      } else if (definition.slot().isPresent()) {
         return new StationAction.Target.Station(definition.slot().get().slot());
      } else {
         return definition.output().isPresent() ? new StationAction.Target.Output(definition.output().get().output()) : null;
      }
   }

   private static ItemStack itemAt(ClientStation station, StationAction.Target target) {
      if (target instanceof StationAction.Target.Station slot) {
         return station.state().getItem(slot.slot());
      } else if (target instanceof StationAction.Target.Output output) {
         return station.state().getOutput(output.output());
      } else {
         return target instanceof StationAction.Target.Inventory inventory && Minecraft.getInstance().player != null
            ? Minecraft.getInstance().player.getInventory().getItem(inventory.index())
            : ItemStack.EMPTY;
      }
   }

   private void setHovered(NodeInstance node) {
      if (node != this.hovered) {
         if (this.hovered != null) {
            this.hovered.setHovered(false);
         }

         this.hovered = node;
         if (node != null) {
            node.setHovered(true);
         }

         ClientStation station = station();
         if (station != null) {
            station.onEvent(new SceneEvent.Hover(node == null ? null : node.id()));
         }
      }
   }

   private void startControl(ClientStation station, NodeInstance node, ControlBinding control, double x, double y) {
      ControlSpec spec = station.type().schema().controls().get(control.control());
      if (spec != null && !spec.isLocked()) {
         switch (control.type()) {
            case BUTTON:
               node.pulse();
               UiSounds.button(node.id(), node.worldPosition());
               if (spec.isButton()) {
                  station.perform(new StationAction.Press(control.control()));
               }

               station.onEvent(new SceneEvent.ButtonPressed(control.control()));
               break;
            case TOGGLE:
               if (!spec.isButton()) {
                  float current = station.state().getControl(control.control());
                  float next = spec.fraction(current) < 0.5F ? spec.max() : spec.min();
                  this.setControl(station, node, control, spec, next, true);
                  UiSounds.toggle(node.id(), node.worldPosition(), next > current);
               }
               break;
            case KNOB:
            case SLIDER:
               if (!spec.isButton()) {
                  this.gesture = new FocusInput.ControlDrag(station, node, control, spec, x, y);
               }
         }
      }
   }

   private void setControl(ClientStation station, NodeInstance node, ControlBinding control, ControlSpec spec, float value, boolean send) {
      float before = station.state().getControl(control.control());
      float sanitized = spec.sanitize(value);
      if (sanitized != before) {
         if (send) {
            station.perform(new StationAction.SetControl(control.control(), sanitized));
         } else {
            station.state().setControl(control.control(), sanitized);
         }

         if (spec.steps() > 0 && control.type() == ControlBinding.Type.KNOB) {
            UiSounds.detent(node.id(), node.worldPosition(), spec.fraction(sanitized));
         }

         station.onEvent(new SceneEvent.ControlMoved(control.control(), sanitized));
      }
   }

   private static ClientStation station() {
      FocusController focus = FocusController.get();
      return focus.isInteractive() ? focus.station() : null;
   }

   private SceneInstance.Hit pick(ClientStation station, Predicate<NodeInstance> filter) {
      FocusInput.StationRay ray = stationRay(station, this.mouseX, this.mouseY);
      return station.scene().pick(ray.origin, ray.direction, filter);
   }

   static FocusInput.StationRay stationRay(ClientStation station, double x, double y) {
      Projector.Ray ray = Projector.rayAt(x, y);
      Matrix4f inverse = station.stationToWorld(new Matrix4f()).invert();
      Matrix4d fromWorld = station.blockToWorld(new Matrix4d()).invert();
      Vector3d origin = fromWorld.transformPosition(new Vector3d(ray.origin().x, ray.origin().y, ray.origin().z));
      Vector3d direction = fromWorld.transformDirection(new Vector3d(ray.direction()));
      Vector3f localOrigin = inverse.transformPosition(new Vector3f((float)origin.x, (float)origin.y, (float)origin.z));
      Vector3f localDirection = inverse.transformDirection(new Vector3f((float)direction.x, (float)direction.y, (float)direction.z));
      return new FocusInput.StationRay(localOrigin, localDirection);
   }

   static Vector3f onPlane(FocusInput.StationRay ray, float height, InterfaceOptions options) {
      if (Math.abs(ray.direction.y) < 1.0E-5F) {
         return null;
      }

      float t = (height - ray.origin.y) / ray.direction.y;
      if (t < 0.0F) {
         return null;
      }

      Vector3f point = new Vector3f(ray.direction).mul(t).add(ray.origin);
      float margin = options.carryMargin().orElse(128.0F);
      point.x = Clamp.clamp(point.x, -margin, 16.0F + margin);
      point.z = Clamp.clamp(point.z, -margin, 16.0F + margin);
      return point;
   }

   static Vector3f onCarrySurface(FocusInput.StationRay ray, SceneDefinition scene, String node, float lift) {
      Vector3f point = surfacePoint(ray, scene, node, lift);
      if (point != null) {
         for (CarryPlane plane : scene.carryPlanes()) {
            if (plane.appliesTo(node)) {
               plane.keepOut(point);
            }
         }
      }

      return point;
   }

   private static Vector3f surfacePoint(FocusInput.StationRay ray, SceneDefinition scene, String node, float lift) {
      float base = scene.workPlane() + lift;
      if (scene.carryPlanes().stream().noneMatch(plane -> plane.height().isPresent())) {
         return onPlane(ray, base, scene.ui());
      }

      Vector3f point = new Vector3f();
      float step = 0.5F;
      float previous = 0.0F;

      for (float t = 0.0F; t < 512.0F; t += step) {
         ray.direction.mul(t, point).add(ray.origin);
         if (point.y <= scene.carryHeight(node, lift, point.x, point.z)) {
            float low = previous;
            float high = t;

            for (int i = 0; i < 14; i++) {
               float mid = (low + high) / 2.0F;
               ray.direction.mul(mid, point).add(ray.origin);
               if (point.y <= scene.carryHeight(node, lift, point.x, point.z)) {
                  high = mid;
               } else {
                  low = mid;
               }
            }

            ray.direction.mul(high, point).add(ray.origin);
            float margin = scene.ui().carryMargin().orElse(128.0F);
            point.x = Clamp.clamp(point.x, -margin, 16.0F + margin);
            point.z = Clamp.clamp(point.z, -margin, 16.0F + margin);
            return point;
         }

         if (point.y < base - 64.0F) {
            break;
         }

         previous = t;
      }

      return onPlane(ray, base, scene.ui());
   }

   private void sendPresence(Presence presence, boolean force) {
      ClientStation station = FocusController.get().station();
      if (station != null && station.type().authority() == Authority.SERVER && ClientPlatform.INSTANCE.serverHasChannel()) {
         long now = System.currentTimeMillis();
         if (force || now - this.lastPresence >= 50L) {
            this.lastPresence = now;
            ClientPlatform.INSTANCE.sendToServer(new Packets.PresenceUpdate(station.pos(), presence));
         }
      }
   }

   private void reportCarry(ClientStation station) {
      if (this.gesture == null) {
         if (!carriedStack().isEmpty() && this.carryInWorld) {
            this.lastReportedCarry = true;
            this.sendPresence(Presence.holding("", 99, ItemStack.EMPTY, new Vector3f(this.carry.value()), new Vector3f(this.lean)), false);
         } else {
            if (this.lastReportedCarry) {
               this.sendPresence(Presence.NONE, true);
               this.lastReportedCarry = false;
            }
         }
      }
   }

   public void holdStroke(ClientStation station) {
      if (this.ending != null && this.ending.station == station && this.gesture == null) {
         this.gesture = new FocusInput.Stroke(station, this.ending.node, this.ending.button, true);
      }
   }

   public record Carried(
      ItemStack stack, Vector3fc stationPos, Vector3fc lean, boolean inWorld, float size, double mouseX, double mouseY, ItemPose preview, ItemPose landing
   ) {
   }

   private final class ControlDrag implements FocusInput.Gesture {
      private final ClientStation station;
      private final NodeInstance node;
      private final ControlBinding control;
      private final ControlSpec spec;
      private final float startFraction;
      private final double startX;
      private final double startY;
      private final Vector2f screenAxis;
      private Vector2f circular;
      private float lastAngle;
      private float handedness = 1.0F;
      private float turned;
      private long lastSent;
      private float sent;

      ControlDrag(ClientStation station, NodeInstance node, ControlBinding control, ControlSpec spec, double x, double y) {
         this.station = station;
         this.node = node;
         this.control = control;
         this.spec = spec;
         this.startFraction = spec.fraction(station.state().getControl(control.control()));
         this.startX = x;
         this.startY = y;
         this.screenAxis = control.type() == ControlBinding.Type.SLIDER ? this.sliderAxis() : null;
         this.sent = station.state().getControl(control.control());
         this.circular = control.type() == ControlBinding.Type.KNOB && control.circular() ? this.knobCentre() : null;
         if (this.circular != null) {
            this.lastAngle = (float)Math.atan2(y - this.circular.y, x - this.circular.x);
            this.handedness = this.handedness();
         }
      }

      private Vector2f knobCentre() {
         Box box = this.node.collider();
         Vector3f middle = box == null ? new Vector3f() : new Vector3f(box.from()).add(box.to()).mul(0.5F);
         Vector3f at = this.node.matrix().transformPosition(middle);
         return Projector.toScreen(this.station.toWorld(at.x, at.y, at.z));
      }

      private float handedness() {
         Vector3f axis = this.node.restMatrix().transformDirection(new Vector3f(this.control.axis()));
         Vector3f at = this.node.matrix().transformPosition(new Vector3f());
         Vector3f toCamera = new Vector3f(FocusInput.stationRay(this.station, this.startX, this.startY).origin).sub(at);
         return axis.dot(toCamera) >= 0.0F ? 1.0F : -1.0F;
      }

      private Vector2f sliderAxis() {
         Matrix4f rest = this.node.restMatrix();
         Vector3f origin = rest.transformPosition(new Vector3f());
         Vector3f end = rest.transformPosition(new Vector3f(this.control.axis()).mul(this.control.range()[1] - this.control.range()[0]));
         Vector2f a = Projector.toScreen(this.station.toWorld(origin.x, origin.y, origin.z));
         Vector2f b = Projector.toScreen(this.station.toWorld(end.x, end.y, end.z));
         return a != null && b != null && !(a.distanceSquared(b) < 1.0F) ? b.sub(a) : new Vector2f(80.0F, 0.0F);
      }

      @Override
      public void drag(double x, double y) {
         float fraction;
         if (this.circular != null) {
            if (Math.hypot(x - this.circular.x, y - this.circular.y) < 4.0) {
               return;
            }

            float angle = (float)Math.atan2(y - this.circular.y, x - this.circular.x);
            float delta = angle - this.lastAngle;
            if (delta > Math.PI) {
               delta -= (float) (Math.PI * 2);
            } else if (delta < -Math.PI) {
               delta += (float) (Math.PI * 2);
            }

            this.lastAngle = angle;
            this.turned = this.turned + (float)Math.toDegrees(-delta) * this.handedness;
            float travel = this.control.range()[1] - this.control.range()[0];
            fraction = Math.abs(travel) < 0.001F ? this.startFraction : this.startFraction + this.turned / travel;
         } else if (this.screenAxis != null) {
            float along = (float)((x - this.startX) * this.screenAxis.x + (y - this.startY) * this.screenAxis.y) / this.screenAxis.lengthSquared();
            fraction = this.startFraction + along;
         } else {
            fraction = this.startFraction + (float)((x - this.startX - (y - this.startY)) / 160.0);
         }

         FocusInput.this.setControl(this.station, this.node, this.control, this.spec, this.spec.valueAt(Clamp.clamp(fraction, 0.0F, 1.0F)), false);
         this.flush(false);
      }

      private void flush(boolean force) {
         float value = this.station.state().getControl(this.control.control());
         long now = System.currentTimeMillis();
         if (value != this.sent && (force || now - this.lastSent >= 60L)) {
            this.lastSent = now;
            this.sent = value;
            this.station.perform(new StationAction.SetControl(this.control.control(), value));
         }
      }

      @Override
      public void frame() {
         this.flush(false);
      }

      @Override
      public void release() {
         this.flush(true);
      }

      @Override
      public void cancel() {
         this.flush(true);
      }

      @Override
      public Presence presence() {
         return null;
      }
   }

   private interface Gesture {
      void drag(double var1, double var3);

      void frame();

      void release();

      void cancel();

      Presence presence();
   }

   record Meter(float fill, int color) {
   }

   private final class NodeGrab implements FocusInput.Gesture {
      private static final float POUR_STEP = 0.1F;
      private static final float ZONE_HEADROOM = 3.0F;
      private static final float ZONE_STICKY = 1.35F;
      private static final float TIP_SPEED = 170.0F;
      private static final float RIGHT_SPEED = 240.0F;
      private static final float TIP_RESPONSE = 70.0F;
      private static final float FLOW_DEFAULT = 0.7F;
      private static final float FLOW_NOTCH = 0.15F;
      private static final float FLOW_MIN = 0.2F;
      private static final float FLOW_AT_LIMIT = 0.45F;
      private final ClientStation station;
      private final NodeInstance node;
      private final Grabbable grabbable;
      private final NodeInstance source;
      private final long pressedAt = Util.getMillis();
      private final double pressX;
      private final double pressY;
      private boolean kept;
      private final List<NodeInstance> candidates = new ArrayList<>();
      private NodeInstance pourTarget;
      private final Vector3f towards = new Vector3f(1.0F, 0.0F, 0.0F);
      private float settled;
      private final Vector3f pourPlace = new Vector3f();
      private float tilt;
      private float tipSpeed;
      private float turn;
      private float flowAsked = 0.7F;
      private float flow;
      private boolean running;
      private float pourClock;
      private float pourDebt;
      private float soundClock;
      private final Vector3f grip;
      private final CarryContacts contacts;

      NodeGrab(ClientStation station, NodeInstance node, Grabbable grabbable, double x, double y) {
         this.contacts = new CarryContacts(station, node, grabbable);
         this.station = station;
         this.node = node;
         this.grabbable = grabbable;
         this.source = node.pourer();
         this.pressX = x;
         this.pressY = y;
         Box box = node.collider();
         this.grip = grabbable.grip()
            .<Vector3f>map(Vector3f::new)
            .orElseGet(() -> box == null ? new Vector3f() : new Vector3f(box.from()).add(box.to()).mul(0.5F));
         node.grab(this.heldPlace());
      }

      boolean isKept() {
         return this.kept;
      }

      boolean keepAfterRelease(double x, double y) {
         boolean click = Util.getMillis() - this.pressedAt < 220L && Math.hypot(x - this.pressX, y - this.pressY) < 5.0;

         this.kept = switch (this.grabbable.hold()) {
            case AUTO -> click;
            case CLICK -> true;
            case DRAG -> false;
         };
         return this.kept;
      }

      void scroll(double amount) {
         this.flowAsked = Clamp.clamp(this.flowAsked + (float)Math.signum(amount) * 0.15F, 0.2F, 1.0F);
      }

      FocusInput.Meter meter() {
         if (this.pourTarget != null && this.station.scene().definition().pouring().meter()) {
            TankBinding to = this.pourTarget.definition().tank().get();
            TankSpec spec = this.station.type().schema().tanks().get(to.tank());
            if (spec != null && spec.capacity() > 0) {
               float fill = Math.min(1.0F, (float)this.station.state().getTank(to.tank()).amount() / spec.capacity());
               return new FocusInput.Meter(fill, this.source.liquid().color() & 16777215);
            } else {
               return null;
            }
         } else {
            return null;
         }
      }

      private boolean isPartOfHeld(NodeInstance other) {
         for (NodeInstance at = other; at != null; at = at.parent()) {
            if (at == this.node) {
               return true;
            }
         }

         return false;
      }

      private void pour(float dt) {
         if (this.source != null) {
            TankBinding from = this.source.definition().tank().get();
            NodeInstance target = this.findTarget(from);
            if (target != this.pourTarget) {
               this.stopRunning();
               this.pourTarget = target;
               if (target != null) {
                  this.chooseDirection(target);
               }
            }

            this.settled = Easing.approach(this.settled, target != null ? 1.0F : 0.0F, 0.07F, dt);
            if (target == null) {
               this.flow = 0.0F;
               this.tilt = Math.max(0.0F, this.tilt - 240.0F * dt);
               this.tipSpeed = 0.0F;
               this.turn = Easing.approach(this.turn, 0.0F, 0.08F, dt);
               this.node.setTilt(this.tiltAxis(), this.tilt, this.turn);
            } else {
               float head = this.liquidOverSpout(from);
               float scale = this.headScale(from);
               this.placeSpout(target, from, head);
               this.turn = this.spoutTurn(from);
               if (this.isDone(target, from)) {
                  this.flow = 0.0F;
                  this.tipSpeed = 0.0F;
                  this.tilt = Math.max(0.0F, this.tilt - 240.0F * dt);
                  this.node.setTilt(this.tiltAxis(), this.tilt, this.turn);
                  this.run(target, from, dt);
               } else {
                  if (this.settled > 0.4F) {
                     float wanted = Clamp.clamp((scale * this.flowAsked - head) * 70.0F, -170.0F, 170.0F);
                     this.tipSpeed = Easing.approach(this.tipSpeed, wanted, 0.05F, dt);
                     this.tilt = Clamp.clamp(this.tilt + this.tipSpeed * dt, 0.0F, from.pourAngle());
                  }

                  this.node.setTilt(this.tiltAxis(), this.tilt, this.turn);
                  this.flow = head > 0.0F ? Math.min(1.0F, head / scale) : 0.0F;
                  if (this.tilt >= from.pourAngle() - 1.0F) {
                     this.flow = Math.max(this.flow, 0.45F * this.flowAsked);
                  }

                  if (this.settled < 0.6F) {
                     this.flow = 0.0F;
                  }

                  this.run(target, from, dt);
               }
            }
         }
      }

      private boolean isDone(NodeInstance target, TankBinding from) {
         TankBinding to = target.definition().tank().get();
         TankSpec spec = this.station.type().schema().tanks().get(to.tank());
         return this.station.state().getTank(from.tank()).isEmpty() || spec == null || this.station.state().getTank(to.tank()).amount() >= spec.capacity();
      }

      private void run(NodeInstance target, TankBinding from, float dt) {
         boolean now = this.flow > 0.0F;
         if (now != this.running) {
            this.running = now;
            this.station.onEvent(new SceneEvent.Pour(this.source.id(), target.id(), now));
         }

         if (now) {
            this.station.pourStreams().feed(this.source, target, this.flow);
            TankBinding to = target.definition().tank().get();
            TankSpec fromSpec = this.station.type().schema().tanks().get(from.tank());
            TankSpec toSpec = this.station.type().schema().tanks().get(to.tank());
            if (fromSpec != null && toSpec != null) {
               this.pourDebt = this.pourDebt + Math.min(fromSpec.pourRate(), toSpec.pourRate()) * this.flow * dt;
               this.pourClock += dt;
               if (this.pourClock >= 0.1F) {
                  this.pourClock -= 0.1F;
                  int amount = (int)this.pourDebt;
                  if (amount > 0) {
                     this.pourDebt -= amount;
                     this.station.perform(new StationAction.Pour(from.tank(), to.tank(), amount));
                  }
               }

               this.soundClock -= dt;
               if (this.soundClock <= 0.0F) {
                  this.soundClock = 0.45F;
                  UiSounds.pour(this.node.id(), target.worldPosition(), this.flow, target.liquid().fraction());
               }
            }
         }
      }

      private void stopRunning() {
         if (this.running && this.pourTarget != null) {
            this.station.onEvent(new SceneEvent.Pour(this.source.id(), this.pourTarget.id(), false));
         }

         this.running = false;
         this.pourDebt = 0.0F;
      }

      private float liquidOverSpout(TankBinding from) {
         Box inner = from.inner();
         TankSpec spec = this.station.type().schema().tanks().get(from.tank());
         if (spec != null && spec.capacity() > 0) {
            float cx = (inner.from().x() + inner.to().x()) / 2.0F;
            float cy = (inner.from().y() + inner.to().y()) / 2.0F;
            float cz = (inner.from().z() + inner.to().z()) / 2.0F;
            Vector3f up = this.source.matrix().invert(new Matrix4f()).transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
            float fill = Math.min(1.0F, (float)this.station.state().getTank(from.tank()).amount() / spec.capacity());
            float level = LiquidVolume.level(
               (inner.to().x() - inner.from().x()) / 2.0F,
               (inner.to().y() - inner.from().y()) / 2.0F,
               (inner.to().z() - inner.from().z()) / 2.0F,
               up.x,
               up.y,
               up.z,
               fill
            );
            Vector3fc spout = from.spout().get();
            return level - up.dot(spout.x() - cx, spout.y() - cy, spout.z() - cz);
         } else {
            return -1.0F;
         }
      }

      private float headScale(TankBinding from) {
         return Math.max(0.8F, (from.inner().to().y() - from.inner().from().y()) * 0.12F);
      }

      private NodeInstance findTarget(TankBinding from) {
         this.candidates.clear();
         FocusInput.StationRay ray = FocusInput.stationRay(this.station, FocusInput.this.mouseX, FocusInput.this.mouseY);
         Vector3f direction = new Vector3f(ray.direction).normalize();
         NodeInstance best = null;
         float bestShare = Float.MAX_VALUE;

         for (NodeInstance other : this.station.scene().nodes()) {
            if (!other.definition().tank().isEmpty()
               && other.isVisible()
               && !this.isPartOfHeld(other)
               && this.accepts(other.definition().tank().get(), other == this.pourTarget)) {
               this.candidates.add(other);
               TankBinding tank = other.definition().tank().get();
               float[] box = CarryContacts.bounds(other, tank.inner());
               float x = (box[0] + box[3]) / 2.0F;
               float z = (box[2] + box[5]) / 2.0F;
               float top = Math.max(box[4], other.matrix().transformPosition(tank.mouth()).y) + from.pourHeight() + 3.0F;
               float radius = Math.max(box[3] - box[0], box[5] - box[2]) / 2.0F + from.pourRange();
               float distance = rayToUpright(ray.origin, direction, x, box[1], top, z);
               float share = distance / (radius * (other == this.pourTarget ? 1.35F : 1.0F));
               if (share <= 1.0F && share < bestShare) {
                  bestShare = share;
                  best = other;
               }
            }
         }

         return best;
      }

      private static float rayToUpright(Vector3fc origin, Vector3fc direction, float x, float low, float high, float z) {
         float length = high - low;
         float wx = origin.x() - x;
         float wy = origin.y() - low;
         float wz = origin.z() - z;
         float along = direction.y() * length;
         float d = direction.x() * wx + direction.y() * wy + direction.z() * wz;
         float e = length * wy;
         float denominator = length * length - along * along;
         float s = denominator > 1.0E-5F ? Clamp.clamp((e - d * along) / denominator, 0.0F, 1.0F) : 0.0F;
         float t = Math.max(0.0F, along * s - d);
         float dx = wx + direction.x() * t;
         float dy = wy + direction.y() * t - length * s;
         float dz = wz + direction.z() * t;
         return (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      }

      private void chooseDirection(NodeInstance target) {
         Vector3f mouth = target.matrix().transformPosition(target.definition().tank().get().mouth());
         Vector3fc holder = this.node.carryPosition();
         Vector3f view = new Vector3f(mouth).sub(FocusInput.stationRay(this.station, FocusInput.this.mouseX, FocusInput.this.mouseY).origin);
         this.towards.set(-view.z, 0.0F, view.x);
         if (this.towards.lengthSquared() < 1.0E-6F) {
            this.towards.set(1.0F, 0.0F, 0.0F);
         }

         this.towards.normalize();
         if (this.towards.dot(mouth.x - holder.x(), 0.0F, mouth.z - holder.z()) < 0.0F) {
            this.towards.negate();
         }
      }

      private Vector3f tiltAxis() {
         return new Vector3f(this.towards.z, 0.0F, -this.towards.x);
      }

      private void placeSpout(NodeInstance target, TankBinding from, float head) {
         TankBinding to = target.definition().tank().get();
         Vector3f goal = target.matrix().transformPosition(to.mouth()).add(0.0F, from.pourHeight(), 0.0F);
         Vector3f hand = this.heldPoint();
         if (hand != null) {
            float dx = Clamp.clamp((hand.x - goal.x) * 0.06F, -0.6F, 0.6F);
            float dz = Clamp.clamp((hand.z - goal.z) * 0.06F, -0.6F, 0.6F);
            goal.add(dx, 0.0F, dz);
         }

         Vector3f origin = this.node.matrix().getTranslation(new Vector3f());
         Vector3f spoutFromOrigin = PourStreams.spout(this.source).sub(origin);
         float[] own = CarryContacts.bounds(this.source, from.inner());
         float[] theirs = CarryContacts.bounds(target, to.inner());
         float clearance = (Math.max(own[3] - own[0], own[5] - own[2]) + Math.max(theirs[3] - theirs[0], theirs[5] - theirs[2])) / 2.0F + 0.6F;
         float height = from.inner().to().y() - from.inner().from().y();
         float away = Clamp.clamp(-head / (height * 0.7F), 0.0F, 1.0F);
         goal.fma(-clearance * away, this.towards);
         goal.y = Math.max(goal.y, this.station.scene().definition().workPlane() + spoutFromOrigin.y + 0.5F);
         this.pourPlace.set(goal).sub(spoutFromOrigin);
      }

      private float spoutTurn(TankBinding from) {
         Box inner = from.inner();
         Vector3fc spout = from.spout().get();
         float sx = spout.x() - (inner.from().x() + inner.to().x()) / 2.0F;
         float sz = spout.z() - (inner.from().z() + inner.to().z()) / 2.0F;
         if (Math.hypot(sx, sz) < 0.5) {
            return 0.0F;
         }

         Quaternionf own = Transform.toQuaternion(this.node.definition().transform().rotation(), new Quaternionf()).invert();
         Vector3f wanted = own.transform(new Vector3f(this.towards));
         return Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(wanted.x, wanted.z) - Math.atan2(sx, sz)));
      }

      private Vector3f heldPoint() {
         SceneDefinition scene = this.station.scene().definition();
         FocusInput.StationRay ray = FocusInput.stationRay(this.station, FocusInput.this.mouseX, FocusInput.this.mouseY);
         return this.grabbable.plane().isPresent()
            ? this.grabbable.plane().get().intersect(ray.origin, ray.direction)
            : FocusInput.onCarrySurface(ray, scene, this.node.id(), this.grabbable.lift());
      }

      private Vector3f heldPlace() {
         Vector3f point = this.heldPoint();
         return point == null ? this.node.homePosition() : point.sub(this.node.matrix().transformDirection(new Vector3f(this.grip)));
      }

      private boolean accepts(TankBinding to, boolean current) {
         TankBinding from = this.source.definition().tank().get();
         TankSpec toSpec = this.station.type().schema().tanks().get(to.tank());
         TankContents contents = this.station.state().getTank(from.tank());
         if (toSpec != null && !to.tank().equals(from.tank())) {
            return current || !contents.isEmpty() && this.station.state().getTank(to.tank()).amount() < toSpec.capacity()
               ? contents.portions().stream().allMatch(portion -> toSpec.accepts().test(portion.liquid()))
               : false;
         } else {
            return false;
         }
      }

      @Override
      public void drag(double x, double y) {
      }

      @Override
      public void frame() {
         this.pour(FocusInput.this.frameDt);
         Vector3f place = this.heldPlace();
         this.node.carryTo(this.settled > 0.001F ? place.lerp(this.pourPlace, this.settled) : place);
         this.contacts.step(FocusInput.this.frameDt);
         this.contacts.shake(place, FocusInput.this.frameDt);
      }

      @Override
      public void release() {
         String target = FocusInput.this.hovered != null && FocusInput.this.hovered != this.node ? FocusInput.this.hovered.id() : null;
         this.letGo();
         this.node.release(this.grabbable.stay());
         UiSounds.setDown(this.node.id(), this.node.worldPosition());
         this.station.onEvent(new SceneEvent.Release(this.node.id(), target));
      }

      @Override
      public void cancel() {
         this.letGo();
         this.node.release(false);
      }

      private void letGo() {
         this.contacts.end();
         this.stopRunning();
         this.pourTarget = null;
         this.candidates.clear();
         this.node.setTilt(this.tiltAxis(), 0.0F, 0.0F);
      }

      @Override
      public Presence presence() {
         Vector3f tipped = this.tiltAxis().mul(this.tilt);
         return new Presence(
            this.node.id(),
            -1,
            ItemStack.EMPTY,
            new Vector3f(this.node.carryPosition()),
            new Vector3f(this.node.lean()),
            tipped,
            this.turn,
            this.pourTarget != null && !(this.flow <= 0.0F) ? this.pourTarget.id() : "",
            this.flow
         );
      }
   }

   private final class Orbit implements FocusInput.Gesture {
      private static final double CLICK_SLOP = 3.0;
      private final ClientStation station;
      private final NodeInstance node;
      private final double startX;
      private final double startY;
      private double lastX;
      private double lastY;
      private boolean turned;

      Orbit(ClientStation station, NodeInstance node, double x, double y) {
         this.station = station;
         this.node = node;
         this.startX = x;
         this.startY = y;
         this.lastX = x;
         this.lastY = y;
      }

      @Override
      public void drag(double x, double y) {
         this.turned = this.turned | Math.abs(x - this.startX) + Math.abs(y - this.startY) > 3.0;
         if (this.turned) {
            double height = Math.max(1, Minecraft.getInstance().getWindow().getGuiScaledHeight());
            FocusController.get().orbitBy((float)((x - this.lastX) / height), (float)((y - this.lastY) / height));
         }

         this.lastX = x;
         this.lastY = y;
      }

      @Override
      public void frame() {
      }

      @Override
      public void release() {
         if (!this.turned && this.node != null) {
            this.station.onEvent(new SceneEvent.Click(this.node.id(), 0));
         }
      }

      @Override
      public void cancel() {
      }

      @Override
      public Presence presence() {
         return null;
      }
   }

   private record Picked(NodeInstance node, int inventorySlot) {
      static final FocusInput.Picked NONE = new FocusInput.Picked(null, -1);
   }

   private final class Shove implements FocusInput.Gesture {
      private static final double START = 3.0;
      private static final float FOLLOW = 0.03F;
      private static final float PRESS = 0.5F;
      private static final float GRAZE = 0.05F;
      private final ClientStation station;
      private final NodeInstance node;
      private final double startX;
      private final double startY;
      private boolean moving;
      private long lastFrame = Util.getNanos();
      private PlaceSurface surface;
      private float[] grabbed;
      private float level = Float.NaN;

      Shove(ClientStation station, NodeInstance node, double x, double y) {
         this.station = station;
         this.node = node;
         this.startX = x;
         this.startY = y;
      }

      private int index() {
         return this.node.placed().slot().index();
      }

      @Override
      public void drag(double x, double y) {
         if (!this.moving && Math.hypot(x - this.startX, y - this.startY) >= 3.0) {
            this.moving = true;
            this.station.scene().physics().hold(this.index());
            UiSounds.grab(this.node.id(), this.node.worldPosition());
         }
      }

      @Override
      public void frame() {
         long now = Util.getNanos();
         float dt = Math.min((float)(now - this.lastFrame) / 1.0E9F, 0.1F);
         this.lastFrame = now;
         ItemPose pose = this.node.placed().pose();
         if (this.moving && pose != null) {
            PlacingOptions options = Placer.options(this.station);
            if (this.surface == null) {
               this.surface = this.station.scene().surfaceOf(options, pose);
               if (this.surface == null) {
                  return;
               }
            }

            if (this.grabbed == null) {
               FocusInput.StationRay press = FocusInput.stationRay(this.station, this.startX, this.startY);
               Placing.Aim start = Placing.aimOn(options, this.surface, press.origin(), press.direction(), this.station.scene());
               float blend = options.handling().gripBlend();
               this.grabbed = start != null && !(blend <= 0.0F) ? new float[]{pose.x() - start.x(), pose.z() - start.z()} : new float[2];
            }

            FocusInput.StationRay ray = FocusInput.stationRay(this.station, FocusInput.this.mouseX, FocusInput.this.mouseY);
            Placing.Aim aim = Placing.aimOn(options, this.surface, ray.origin(), ray.direction(), this.station.scene());
            if (aim != null) {
               boolean weighed = options.physics().isPresent();
               float share = Placing.gripShare(
                  Math.hypot(FocusInput.this.mouseX - this.startX, FocusInput.this.mouseY - this.startY), options.handling().gripBlend()
               );
               float aimX = aim.x() + this.grabbed[0] * share;
               float aimZ = aim.z() + this.grabbed[1] * share;
               float x = weighed ? aimX : Easing.approach(pose.x(), aimX, 0.03F, dt);
               float z = weighed ? aimZ : Easing.approach(pose.z(), aimZ, 0.03F, dt);
               ItemPose moved = Placing.standing(
                  options, this.node.placed().shape(), this.surface, x, this.surface.height(), z, pose.rotation(), pose.scale(), -1
               );
               if (weighed) {
                  if (Float.isNaN(this.level)) {
                     this.level = pose.y();
                  }

                  Vector3f extents = this.node.placed().shape().extents(pose.rotation(), options.itemSize() * pose.scale());
                  float midX = Math.max(0.0F, extents.x - 0.05F);
                  float midZ = Math.max(0.0F, extents.z - 0.05F);
                  PlacedPhysics.Ground ground = this.station.scene().physics().groundUnder(this.surface, x - midX, x + midX, z - midZ, z + midZ);
                  this.level = Placing.shoveLevel(this.level, ground.top(), extents.y * 2.0F, this.surface.height() + this.surface.liftRoom());
                  moved = new ItemPose(moved.x(), this.level, moved.z(), moved.lift(), moved.rotation(), moved.scale(), -1);
               }

               float keptX = (!(x < this.surface.from().x()) || !this.surface.open().contains(PlaceSurface.Side.RIGHT))
                     && (!(x > this.surface.to().x()) || !this.surface.open().contains(PlaceSurface.Side.LEFT))
                  ? Clamp.clamp(x, this.surface.from().x() + 0.5F, Math.max(this.surface.from().x() + 0.5F, this.surface.to().x() - 0.5F))
                  : x;
               float keptZ = (!(z < this.surface.from().y()) || !this.surface.open().contains(PlaceSurface.Side.FRONT))
                     && (!(z > this.surface.to().y()) || !this.surface.open().contains(PlaceSurface.Side.BACK))
                  ? Clamp.clamp(z, this.surface.from().y() + 0.5F, Math.max(this.surface.from().y() + 0.5F, this.surface.to().y() - 0.5F))
                  : z;
               ItemPose steered = new ItemPose(keptX, moved.y(), keptZ, moved.lift(), moved.rotation(), moved.scale(), -1, pose.wanted());
               this.station.state().setPose(this.node.placed().slot(), steered);
               this.station.scene().physics().steer(this.index(), steered);
            }
         }
      }

      @Override
      public void release() {
         if (this.moving) {
            this.station.scene().physics().release(this.index());
            if (!FocusInput.landingSounds(this.station)) {
               UiSounds.putDown(this.node.worldPosition());
            }
         } else {
            StationAction.Target target = FocusInput.itemTarget(this.station, this.node.definition());
            if (target != null) {
               FocusInput.this.clickItem(this.station, target, 0, false, this.node);
               FocusInput.this.dragFrom = null;
            }
         }
      }

      @Override
      public void cancel() {
         if (this.moving) {
            this.station.scene().physics().release(this.index());
         }
      }

      @Override
      public Presence presence() {
         return null;
      }
   }

   record StationRay(Vector3f origin, Vector3f direction) {
   }

   private final class Stroke implements FocusInput.Gesture {
      private final ClientStation station;
      private final NodeInstance node;
      private final int button;
      private final boolean held;

      Stroke(ClientStation station, NodeInstance node, int button, boolean held) {
         this.station = station;
         this.node = node;
         this.button = button;
         this.held = held;
         this.report(SceneEvent.Stroke.Phase.START);
      }

      private void report(SceneEvent.Stroke.Phase phase) {
         this.station.onEvent(new SceneEvent.Stroke(this.node.id(), phase, this.button, FocusInput.this.strokePoint(this.station, this.node)));
      }

      @Override
      public void drag(double x, double y) {
      }

      @Override
      public void frame() {
         this.report(SceneEvent.Stroke.Phase.MOVE);
      }

      @Override
      public void release() {
         FocusInput.this.ending = this;

         try {
            this.report(SceneEvent.Stroke.Phase.END);
         } finally {
            FocusInput.this.ending = null;
         }
      }

      @Override
      public void cancel() {
         this.report(SceneEvent.Stroke.Phase.END);
      }

      @Override
      public Presence presence() {
         return null;
      }
   }

   private final class Turn implements FocusInput.Gesture {
      private static final double CLICK_SLOP = 3.0;
      private final ClientStation station;
      private final NodeInstance node;
      private final double startX;
      private final double startY;
      private double lastX;
      private double lastY;
      private long lastSent;
      private boolean turned;

      Turn(ClientStation station, NodeInstance node, double x, double y) {
         this.station = station;
         this.node = node;
         this.startX = x;
         this.startY = y;
         this.lastX = x;
         this.lastY = y;
      }

      @Override
      public void drag(double x, double y) {
         this.turned = this.turned | Math.abs(x - this.startX) + Math.abs(y - this.startY) > 3.0;
         float dx = (float)(x - this.lastX);
         float dy = (float)(y - this.lastY);
         this.lastX = x;
         this.lastY = y;
         Vector3f right = FocusInput.screenRight(this.station);
         if (this.node == null) {
            FocusInput.this.placer.dragCarried(Placer.options(this.station), dx, dy, right);
         } else {
            long now = Util.getMillis();
            boolean send = now - this.lastSent >= 60L;
            if (send) {
               this.lastSent = now;
            }

            if (this.station.scene() != null && this.station.scene().physics() != null) {
               this.station.scene().physics().hold(this.node.placed().slot().index(), true);
               send = false;
            }

            FocusInput.this.placer.dragPlaced(this.station, this.node, dx, dy, right, send);
         }
      }

      @Override
      public void frame() {
      }

      @Override
      public void release() {
         PlacingOptions options = Placer.options(this.station);
         if (this.node == null && options != null) {
            FocusInput.this.placer.settleCarried(options);
            if (!this.turned && options.handling().rightPutsOne() && FocusInput.this.placer.preview() != null && !FocusInput.carriedStack().isEmpty()) {
               FocusInput.this.placeCarried(this.station, 1);
            }
         }

         if (this.node != null) {
            FocusInput.this.placer.commit(this.station, this.node);
            if (this.station.scene() != null && this.station.scene().physics() != null) {
               this.station.scene().physics().release(this.node.placed().slot().index());
            }
         }
      }

      @Override
      public void cancel() {
         this.release();
      }

      @Override
      public Presence presence() {
         return null;
      }
   }

   public record Work(Vector3f point, NodeInstance node, boolean held, boolean worked) {
   }
}
