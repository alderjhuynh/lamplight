package com.aura.lamplight.ambrosia.stations.impl.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.api.client.ModelWork;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerGesture;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerGrip;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerOptions;
import com.aura.lamplight.ambrosia.stations.api.station.Authority;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientRegistry;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStations;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusInput;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandPose;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.Hands;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandsSession;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.network.BodyState;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class BodyAnimator {
   private static final BodyAnimator INSTANCE = new BodyAnimator();
   private static final float SEND_MOVE = 0.75F;
   private static final float TURN_LINGER = 0.3F;
   private static final String BY_CODE = "code";
   private static final float SELF_GONE = 0.45F;
   private static final float SIDE_BY_SIDE = 0.95F;
   private static final float REACH_LINGER = 0.7F;
   private static final float ACT_REACH = 0.6F;
   private static final float POCKET_APART = 0.45F;
   private static final float POCKET_AFTER_TAKE = 0.45F;
   private static final float BOOK_GRACE = 0.3F;
   private static final float IDLE_FIRST = 3.0F;
   private static final float IDLE_EVERY = 3.0F;
   private static final float IDLE_MORE = 3.0F;
   private static final int WATCH_FRAMES = 3;
   private final Map<UUID, BodyAnimation> animations = new HashMap<>();
   private final Map<UUID, BodyAnimator.Remote> remotes = new HashMap<>();
   private ClientLevel level;
   private long lastFrame = Util.getNanos();
   private ClientStation localStation;
   private BodyState sent = BodyState.NONE;
   private long sentAt;
   private final Vector3f lastTarget = new Vector3f();
   private float idleFor = -1.0F;
   private float acted = Float.MAX_VALUE;
   private Item lastCarried;
   private ItemStack handItem = ItemStack.EMPTY;
   private float sincePocket = Float.MAX_VALUE;
   private String queuedPocket = "";
   private float queuedIn;
   private String asked = "";
   private float sinceBook = Float.MAX_VALUE;
   private boolean askedReading;
   private String heldGesture = "";
   private String heldBy = "";
   private float heldFor;
   private String shot = "";
   private int beat;
   private float fidgetIn = 3.0F;
   private String lastIdle = "";
   private Vec3 looked;
   private final Map<EntityRenderState, BodyAnimation> drawn = new WeakHashMap<>();
   private final Set<UUID> drawnByOthers = new HashSet<>();
   private final Map<EntityRenderState, UUID> watched = new WeakHashMap<>();
   private final Map<UUID, BodyAnimator.Watch> watches = new HashMap<>();
   private int frameCount;
   private LivingEntity turned;
   private float bodyRot;
   private float bodyRotOld;
   private float headRot;
   private float headRotOld;
   private PlayerOptions.Self selfOverride;

   private BodyAnimator() {
   }

   public static BodyAnimator get() {
      return INSTANCE;
   }

   public void frame() {
      this.frameCount++;
      long now = Util.getNanos();
      float dt = Math.min((float)(now - this.lastFrame) / 1.0E9F, 0.1F);
      this.lastFrame = now;
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.player != null) {
         if (minecraft.level != this.level) {
            this.tellLeft();
            this.clear();
            this.level = minecraft.level;
         }

         this.driveLocal(minecraft.player, dt);
         if (!this.animations.isEmpty() || !this.remotes.isEmpty()) {
            this.driveRemotes(minecraft.player);
            ClientStations.get().keepModelOnly(this::worksAt);
            float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            Iterator<BodyAnimation> iterator = this.animations.values().iterator();

            while (iterator.hasNext()) {
               BodyAnimation animation = iterator.next();
               if (!animation.player().isRemoved() && animation.player().level() == this.level) {
                  animation.update(dt, partialTick);
                  if (animation.isFinished()) {
                     animation.dropWork();
                     iterator.remove();
                  }
               } else {
                  animation.dropWork();
                  iterator.remove();
               }
            }
         }
      } else {
         this.clear();
      }
   }

   private void clear() {
      this.animations.values().forEach(BodyAnimation::dropWork);
      this.animations.clear();
      this.remotes.clear();
      this.drawnByOthers.clear();
      this.watched.clear();
      this.watches.clear();
      this.localStation = null;
      this.sent = BodyState.NONE;
      this.turned = null;
   }

   private void driveLocal(LocalPlayer player, float dt) {
      FocusController focus = FocusController.get();
      ClientStation byHand = handStation(focus);
      ClientStation station = byHand != null ? byHand : focus.station();
      boolean active = (byHand != null || focus.isActive() && !focus.isExiting() && station != null && station.isFocused())
         && station != null
         && station.scene() != null
         && station.scene().definition().player().animation();
      if (!active) {
         if (this.localStation != null) {
            BodyAnimation animation = this.animations.get(player.getUUID());
            if (animation != null) {
               animation.leave();
            }

            this.tellLeft();
            this.localStation = null;
         }

         if (!focus.isActive() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            BodyAnimation own = this.animations.remove(player.getUUID());
            if (own != null) {
               own.dropWork();
            }
         }
      } else {
         BodyAnimation animation = this.animations.get(player.getUUID());
         if (station != this.localStation || animation == null || animation.station() != station || animation.isLeaving()) {
            if (station != this.localStation) {
               this.tellLeft();
            }

            BodyAnimation next = body(player, station);
            if (animation != null && animation.player() == player) {
               next.carryOn(animation);
            }

            if (animation != null) {
               animation.dropWork();
            }

            this.animations.put(player.getUUID(), next);
            animation = next;
            this.localStation = station;
            this.heldGesture = "";
            this.heldBy = "";
            this.shot = "";
            this.sent = BodyState.NONE;
            this.idleFor = -1.0F;
            this.acted = Float.MAX_VALUE;
            this.lastCarried = null;
            this.handItem = ItemStack.EMPTY;
            this.sincePocket = Float.MAX_VALUE;
            this.queuedPocket = "";
            this.asked = "";
            this.sinceBook = Float.MAX_VALUE;
            this.askedReading = false;
         }

         if (!this.heldGesture.isEmpty() && this.heldFor != Float.POSITIVE_INFINITY) {
            this.heldFor -= dt;
            if (this.heldFor <= 0.0F) {
               this.heldGesture = "";
               this.heldBy = "";
            }
         }

         PlayerOptions options = station.scene().definition().player();
         FocusInput.Work work = focus.isInteractive() ? FocusInput.get().work(station) : null;
         boolean onBook = work != null && work.node() != null && !work.held() && options.book().isBook(work.node().id());
         if (onBook) {
            work = null;
         }

         NodeInstance tool = focus.isInteractive() ? this.tool(station, options) : null;
         String grip = "";
         if (tool != null) {
            Vector3fc at = options.grip(tool.id()).orElse(PlayerGrip.ORIGIN).at();
            this.lastTarget.set(tool.toScene(at.x(), at.y(), at.z()));
            grip = tool.id();
         } else if (work != null) {
            this.lastTarget.set(work.point());
            grip = work.held() ? work.node().id() : "";
         }

         Item carried = focus.isInteractive() ? player.containerMenu.getCarried().getItem() : Items.AIR;
         this.acted = Math.min(this.acted + dt, 1000000.0F);
         this.sincePocket = Math.min(this.sincePocket + dt, 1000000.0F);
         if (this.lastCarried != null && carried != this.lastCarried && FocusInput.get().hoveredInventorySlot() >= 0) {
            if (this.lastCarried == Items.AIR) {
               this.pocket(options, "pocket_out");
            } else if (carried == Items.AIR) {
               this.pocket(options, "pocket_in");
            }
         }

         this.lastCarried = carried;
         if (!this.queuedPocket.isEmpty()) {
            this.queuedIn -= dt;
            if (this.queuedIn <= 0.0F) {
               String queued = this.queuedPocket;
               this.queuedPocket = "";
               this.pocket(options, queued);
            }
         }

         boolean busy = tool != null || work != null && (work.worked() || carried != Items.AIR) || !this.heldGesture.isEmpty() || this.acted < 0.6F;
         this.idleFor = busy ? 0.0F : (this.idleFor < 0.0F ? this.idleFor : this.idleFor + dt);
         Vector3fc target = station.scene().definition().camera().target();
         this.looked = work != null
            ? station.toWorld(work.point().x(), work.point().y(), work.point().z())
            : station.toWorldSteady(target.x(), target.y(), target.z());
         BodyAnimation walking = this.animations.get(player.getUUID());
         this.fidget(options, dt, busy || onBook || this.askedReading || walking != null && walking.occupied());
         this.sinceBook = !onBook && !this.askedReading ? Math.min(this.sinceBook + dt, 1000000.0F) : 0.0F;
         boolean reading = options.book().enabled()
            && focus.isInteractive()
            && tool == null
            && carried == Items.AIR
            && this.sinceBook < (busy ? 0.3F : options.book().linger());
         boolean reaching = !reading && (busy || this.idleFor >= 0.0F && this.idleFor < 0.7F);
         Item inHand = carried;
         boolean asTool = carried.components().has(DataComponents.TOOL);
         if (carried == Items.AIR && !this.handItem.isEmpty() && focus.isInteractive()) {
            inHand = this.handItem.getItem();
            asTool = true;
         }

         BodyState next = new BodyState(
            true, reaching, this.lastTarget, this.heldGesture, this.shot, this.beat, inHand, grip, reading, asTool && options.reach().tool().enabled()
         );
         BodyState mine = station == handStation(focus) ? next.withHands(trackedHands(station)) : next;
         animation.setState(mine);
         this.share(station, ClientStations.get().serverHasFeature(4) ? mine : next);
      }
   }

   private static ClientStation handStation(FocusController focus) {
      if (Hands.isActive() && !focus.isActive()) {
         ClientStation station = HandsSession.station();
         return station != null && HandsSession.isAt(station) ? station : null;
      } else {
         return null;
      }
   }

   private static BodyState.Hands trackedHands(ClientStation station) {
      HandPose main = Hands.pose(InteractionHand.MAIN_HAND);
      HandPose off = Hands.pose(InteractionHand.OFF_HAND);
      Vector3f mainAt = main == null ? new Vector3f() : Hands.palmAt(station, main, new Matrix4f());
      Vector3f offAt = off == null ? new Vector3f() : Hands.palmAt(station, off, new Matrix4f());
      return new BodyState.Hands(mainAt, offAt, main != null, off != null);
   }

   private NodeInstance tool(ClientStation station, PlayerOptions options) {
      if (!this.asked.isEmpty()) {
         NodeInstance node = station.scene().node(this.asked);
         if (node != null && node.isVisible()) {
            return node;
         }
      }

      for (Entry<String, PlayerGrip> entry : options.grips().entrySet()) {
         if (entry.getValue().when() == PlayerGrip.When.SHOWN) {
            NodeInstance node = station.scene().node(entry.getKey());
            if (node != null && node.isVisible()) {
               return node;
            }
         }
      }

      return null;
   }

   public boolean holdNode(ClientStation station, String node) {
      if (station == this.localStation && station.scene() != null && station.scene().node(node) != null) {
         this.asked = node;
         return true;
      } else {
         return false;
      }
   }

   public void setHandItem(ClientStation station, ItemStack tool) {
      if (station == this.localStation) {
         this.handItem = tool == null ? ItemStack.EMPTY : tool;
      }
   }

   public void releaseNode(ClientStation station) {
      if (station == this.localStation) {
         this.asked = "";
      }
   }

   public boolean setReading(ClientStation station, boolean reading) {
      if (station == this.localStation && station.scene() != null && station.scene().definition().player().book().enabled()) {
         this.askedReading = reading;
         return true;
      } else {
         return false;
      }
   }

   private static boolean canShare(ClientStation station) {
      return station.type().authority() == Authority.SERVER || !station.isHeld() && !station.isEntity()
         ? ClientPlatform.INSTANCE.serverHasChannel() && ClientStations.get().serverHasFeature(1)
         : false;
   }

   private void share(ClientStation station, BodyState next) {
      long now = Util.getMillis();
      if (canShare(station) && !next.isNear(this.sent, 0.75F) && BodyState.isDue(this.sent, next, now - this.sentAt)) {
         this.sent = next;
         this.sentAt = now;
         ClientPlatform.INSTANCE.sendToServer(new Packets.BodyUpdate(station.pos(), station.facing(), Math.round(station.turn()), next));
      }
   }

   private void tellLeft() {
      if (this.localStation != null && this.sent.active() && Minecraft.getInstance().getConnection() != null && canShare(this.localStation)) {
         ClientPlatform.INSTANCE
            .sendToServer(new Packets.BodyUpdate(this.localStation.pos(), this.localStation.facing(), Math.round(this.localStation.turn()), BodyState.NONE));
         this.sentAt = Util.getMillis();
      }

      this.sent = BodyState.NONE;
   }

   public void onEvent(ClientStation station, SceneEvent event) {
      if (station == this.localStation && station.scene() != null) {
         PlayerOptions options = station.scene().definition().player();
         if (event instanceof SceneEvent.Click click) {
            this.play(options, "click", click.node());
         } else if (event instanceof SceneEvent.ButtonPressed) {
            this.play(options, "press", null);
         } else if (event instanceof SceneEvent.Grab grab) {
            this.play(options, "grab", grab.node());
         } else if (event instanceof SceneEvent.Release release) {
            this.play(options, "release", release.node());
         } else if (event instanceof SceneEvent.Shake shake) {
            this.play(options, "shake", shake.node());
         } else if (event instanceof SceneEvent.Pour pour) {
            if (pour.pouring()) {
               this.hold(options, "pour", pour.node(), Float.POSITIVE_INFINITY);
            } else {
               this.release("pour");
            }
         } else if (event instanceof SceneEvent.ControlMoved) {
            this.hold(options, "turn", null, 0.3F);
         } else if (event instanceof SceneEvent.Stroke stroke) {
            if (stroke.phase() == SceneEvent.Stroke.Phase.END) {
               this.release("stroke");
            } else if (stroke.phase() != SceneEvent.Stroke.Phase.HOVER && !this.heldBy.equals("stroke")) {
               this.hold(options, "stroke", stroke.node(), Float.POSITIVE_INFINITY);
            }
         }
      }
   }

   public void onAction(ClientStation station, StationAction action, boolean handEmpty) {
      if (station == this.localStation && station.scene() != null) {
         PlayerOptions options = station.scene().definition().player();
         if (action instanceof StationAction.Click click && click.kind() == StationAction.ClickKind.PUT_AWAY) {
            if (!handEmpty) {
               this.pocket(options, "pocket_in");
            }
         } else if (action instanceof StationAction.Click click && click.kind() == StationAction.ClickKind.QUICK_MOVE) {
            if (click.target() instanceof StationAction.Target.Inventory) {
               this.pocket(options, "pocket_out");
            } else {
               this.play(options, "take", null);
               this.queuedPocket = "pocket_in";
               this.queuedIn = 0.45F;
            }
         } else if (action instanceof StationAction.Place) {
            this.play(options, "place", null);
         } else if (action instanceof StationAction.Click click
            && !(click.target() instanceof StationAction.Target.Inventory)
            && click.kind() != StationAction.ClickKind.PUT_AWAY) {
            this.play(options, handEmpty ? "take" : "place", null);
         }
      }
   }

   public boolean queueWork(BlockPos pos, UUID player, ModelWork work) {
      BodyAnimation animation = this.animations.get(player);
      if (animation != null && animation.station().pos().equals(pos) && !animation.isLeaving() && animation.fits() && this.of(animation.player()) != null) {
         animation.queue(work);
         return true;
      } else {
         return false;
      }
   }

   public boolean cancelWork(BlockPos pos, UUID player, ModelWork work) {
      BodyAnimation animation = this.animations.get(player);
      return animation != null && animation.station().pos().equals(pos) && animation.cancel(work);
   }

   public boolean playGesture(ClientStation station, String name) {
      if (station == this.localStation && station.scene() != null) {
         Optional<PlayerGesture> gesture = station.scene().definition().player().gesture(name);
         if (gesture.isEmpty()) {
            return false;
         }

         if (gesture.get().hold()) {
            this.heldGesture = name;
            this.heldBy = "code";
            this.heldFor = Float.POSITIVE_INFINITY;
         } else {
            this.shoot(station.scene().definition().player(), name);
         }

         return true;
      } else {
         return false;
      }
   }

   public void stopGesture(ClientStation station) {
      if (station == this.localStation) {
         this.release("code");
      }
   }

   private void pocket(PlayerOptions options, String action) {
      if (!(this.sincePocket < 0.45F)) {
         this.sincePocket = 0.0F;
         this.play(options, action, null);
      }
   }

   private void play(PlayerOptions options, String action, String node) {
      Optional<String> name = options.gestureFor(action, node);
      if (!name.isEmpty()) {
         Optional<PlayerGesture> gesture = options.gesture(name.get());
         if (gesture.isPresent() && gesture.get().hold()) {
            this.heldGesture = name.get();
            this.heldBy = action;
            this.heldFor = gesture.get().seconds();
         } else if (gesture.isPresent()) {
            this.shoot(options, name.get());
         }
      }
   }

   private void fidget(PlayerOptions options, float dt, boolean busy) {
      if (busy) {
         this.fidgetIn = Math.max(this.fidgetIn, 3.0F);
      } else {
         this.fidgetIn -= dt;
         if (!(this.fidgetIn > 0.0F)) {
            Random random = ThreadLocalRandom.current();
            this.fidgetIn = 3.0F + random.nextFloat() * 3.0F;
            String names = options.on().get("idle");
            if (names != null && !names.isEmpty() && !names.equals("none")) {
               String name = choose(names, this.lastIdle, random);
               if (options.gesture(name).isPresent() && !options.gesture(name).get().hold()) {
                  float rest = options.gesture(name).get().rest();
                  if (rest >= 0.0F) {
                     this.fidgetIn = rest;
                  }

                  this.lastIdle = name;
                  this.shot = name;
                  this.beat = this.beat + 1 & 0xFF;
               }
            }
         }
      }
   }

   static String choose(String names, String last, Random random) {
      if (names != null && !names.isEmpty() && !names.equals("none")) {
         String[] each = names.split(",");
         String[] name = new String[each.length];
         float[] weight = new float[each.length];
         float total = 0.0F;
         int kinds = 0;

         for (int i = 0; i < each.length; i++) {
            String entry = each[i].trim();
            int star = entry.indexOf(42);
            name[i] = (star < 0 ? entry : entry.substring(0, star)).trim();
            float w = 1.0F;
            if (star >= 0) {
               try {
                  w = Math.max(0.0F, Float.parseFloat(entry.substring(star + 1).trim()));
               } catch (NumberFormatException e) {
                  w = 1.0F;
               }
            }

            weight[i] = name[i].isEmpty() ? 0.0F : w;
            if (weight[i] > 0.0F && !name[i].equals(last)) {
               kinds++;
            }
         }

         for (int i = 0; i < each.length; i++) {
            if (kinds > 0 && name[i].equals(last)) {
               weight[i] = 0.0F;
            }

            total += weight[i];
         }

         if (total <= 0.0F) {
            return "";
         }

         float at = random.nextFloat() * total;

         for (int i = 0; i < each.length; i++) {
            at -= weight[i];
            if (at < 0.0F && weight[i] > 0.0F) {
               return name[i];
            }
         }

         for (int i = each.length - 1; i >= 0; i--) {
            if (weight[i] > 0.0F) {
               return name[i];
            }
         }

         return "";
      } else {
         return "";
      }
   }

   private void shoot(PlayerOptions options, String name) {
      this.shot = name;
      this.acted = 0.0F;
      this.beat = this.beat + 1 & 0xFF;
   }

   private void hold(PlayerOptions options, String action, String node, float seconds) {
      Optional<String> name = options.gestureFor(action, node);
      if (name.isPresent() && options.gesture(name.get()).isPresent()) {
         this.heldGesture = name.get();
         this.heldBy = action;
         this.heldFor = seconds;
      }
   }

   private void release(String by) {
      if (this.heldBy.equals(by)) {
         this.heldGesture = "";
         this.heldBy = "";
      }
   }

   public void remote(BlockPos pos, UUID player, BodyState state) {
      this.remote(pos, player, Direction.NORTH, 0, state);
   }

   public void remote(BlockPos pos, UUID player, Direction facing, int turn, BodyState state) {
      BodyAnimator.Remote known = this.remotes.get(player);
      if (!state.active()) {
         if (known != null && known.pos.equals(pos)) {
            this.remotes.remove(player);
            BodyAnimation animation = this.animations.get(player);
            if (animation != null) {
               animation.leave();
            }
         }
      } else {
         if (known != null && known.pos.equals(pos)) {
            known.facing = facing;
            known.turn = turn;
            known.state = state;
         } else {
            this.remotes.put(player, new BodyAnimator.Remote(pos.immutable(), facing, turn, state));
         }
      }
   }

   public void forget(BlockPos pos) {
      Iterator<Entry<UUID, BodyAnimator.Remote>> iterator = this.remotes.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<UUID, BodyAnimator.Remote> entry = iterator.next();
         if (entry.getValue().pos.equals(pos)) {
            BodyAnimation animation = this.animations.get(entry.getKey());
            if (animation != null) {
               animation.leave();
            }

            iterator.remove();
         }
      }
   }

   private boolean worksAt(BlockPos pos) {
      for (BodyAnimator.Remote remote : this.remotes.values()) {
         if (remote.pos.equals(pos)) {
            return true;
         }
      }

      return false;
   }

   private void driveRemotes(LocalPlayer local) {
      Iterator<Entry<UUID, BodyAnimator.Remote>> iterator = this.remotes.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<UUID, BodyAnimator.Remote> entry = iterator.next();
         UUID id = entry.getKey();
         if (!id.equals(local.getUUID())) {
            BodyAnimator.Remote remote = entry.getValue();
            BodyAnimation animation = this.animations.get(id);
            if (this.level.isLoaded(remote.pos)) {
               remote.seen = true;
            } else if (remote.seen) {
               if (animation != null) {
                  animation.leave();
               }

               iterator.remove();
               continue;
            }

            if (this.level.getPlayerByUUID(id) instanceof AbstractClientPlayer client) {
               ClientStation station = ClientStations.get().forModel(remote.pos, remote.facing, remote.turn);
               if (station == null) {
                  if (animation != null && remote.seen && animation.station().pos().equals(remote.pos)) {
                     animation.leave();
                  }
               } else {
                  if (animation == null || animation.station() != station || animation.player() != client || animation.isLeaving()) {
                     BodyAnimation next = body(client, station);
                     if (animation != null && animation.player() == client) {
                        next.carryOn(animation);
                     }

                     if (animation != null) {
                        animation.dropWork();
                     }

                     this.animations.put(id, next);
                     animation = next;
                  }

                  animation.setState(entry.getValue().state);
               }
            }
         }
      }
   }

   float aside(BodyAnimation animation) {
      if (this.animations.size() < 2) {
         return 0.0F;
      }

      int count = 0;
      int before = 0;
      UUID own = animation.player().getUUID();

      for (BodyAnimation other : this.animations.values()) {
         if (other.station().pos().equals(animation.station().pos()) && !other.isLeaving()) {
            count++;
            if (other.player().getUUID().compareTo(own) < 0) {
               before++;
            }
         }
      }

      return count < 2 ? 0.0F : (before - (count - 1) / 2.0F) * 0.95F;
   }

   List<BodyAnimation> at(ClientStation station) {
      List<BodyAnimation> at = new ArrayList<>();

      for (BodyAnimation animation : this.animations.values()) {
         if (animation.station().pos().equals(station.pos()) && !animation.isLeaving()) {
            at.add(animation);
         }
      }

      at.sort(Comparator.comparing(animationx -> animationx.player().getUUID()));
      return at;
   }

   public Vec3 workerEyes(ClientStation station) {
      List<BodyAnimation> working = this.at(station);
      return working.isEmpty() ? null : working.get(0).player().getEyePosition();
   }

   public Vec3 heldOut(ClientStation station) {
      for (BodyAnimation animation : this.at(station)) {
         BodyState state = animation.bodyState();
         if (state.active() && state.reaching() && (state.carried() != Items.AIR || !state.grip().isEmpty())) {
            return station.toWorld(state.target().x(), state.target().y(), state.target().z());
         }
      }

      return null;
   }

   Vec3 localEye(ClientStation station) {
      FocusController focus = FocusController.get();
      return this.localStation != null && this.localStation.pos().equals(station.pos()) && focus.isActive() && !focus.isExiting()
         ? Minecraft.getInstance().gameRenderer.mainCamera().position()
         : null;
   }

   Vec3 localLooked(ClientStation station) {
      return this.localStation != null && this.localStation.pos().equals(station.pos()) ? this.looked : null;
   }

   public boolean fadesItself(Entity entity) {
      if (this.animations.isEmpty()) {
         return false;
      }

      BodyAnimation animation = this.of(entity);
      return animation != null && animation.station().scene() != null && animation.station().scene().definition().player().fade() < 1.0F;
   }

   public float drawnFade(Object state) {
      BodyAnimation animation = this.drawn.isEmpty() ? null : this.drawn.get(state);
      return animation == null ? 1.0F : animation.fade();
   }

   public BodyAnimation of(Entity entity) {
      if (!this.animations.isEmpty() && entity instanceof Player) {
         BodyAnimation animation = this.animations.get(entity.getUUID());
         if (animation == null || animation.player() != entity) {
            return null;
         } else if (this.drawnByOthers.contains(entity.getUUID())) {
            return null;
         } else {
            return !animation.shows() && BodyCompat.yields(animation.player()) ? null : animation;
         }
      } else {
         return null;
      }
   }

   public Vec3 headShift(Entity entity) {
      BodyAnimation animation = this.of(entity);
      return animation == null ? null : animation.headShift();
   }

   public Vec3 offset(Entity entity) {
      BodyAnimation animation = this.of(entity);
      return animation == null ? null : animation.offset();
   }

   public void beforeDraw(Entity entity) {
      BodyAnimation animation = this.of(entity);
      if (animation != null && animation.turns() && this.turned == null) {
         LivingEntity living = animation.player();
         this.turned = living;
         this.bodyRot = living.yBodyRot;
         this.bodyRotOld = living.yBodyRotO;
         this.headRot = living.yHeadRot;
         this.headRotOld = living.yHeadRotO;
         float head = Mth.wrapDegrees(this.headRot - this.bodyRot);
         living.yBodyRot = animation.yaw();
         living.yBodyRotO = animation.yaw();
         living.yHeadRot = animation.yaw() + head;
         living.yHeadRotO = animation.yaw() + head;
      }
   }

   public void afterDraw(Entity entity) {
      if (this.turned == entity && this.turned != null) {
         this.turned.yBodyRot = this.bodyRot;
         this.turned.yBodyRotO = this.bodyRotOld;
         this.turned.yHeadRot = this.headRot;
         this.turned.yHeadRotO = this.headRotOld;
         this.turned = null;
      }
   }

   public void extracted(Entity entity, EntityRenderState state) {
      if (state instanceof ArmedEntityRenderState armed && entity instanceof LivingEntity living) {
         leaveToScene(living, armed);
      }

      this.watch(entity, state);
      BodyAnimation animation = this.of(entity);
      if (animation != null && state != null) {
         Vec3 offset = animation.offset();
         ModelShadow.cast(entity, state, offset, animation.groundOffset(), animation.airborne());
         state.x = state.x + offset.x;
         state.y = state.y + offset.y;
         state.z = state.z + offset.z;
         this.drawn.put(state, animation);
         BodyCompat.keepOut(animation.player(), state, animation.others());
         if (state.nameTagAttachment != null) {
            state.nameTagAttachment = state.nameTagAttachment.add(animation.headShift());
         }

         if (state instanceof ArmedEntityRenderState armed) {
            hands(animation, armed);
         }
      }
   }

   private void watch(Entity entity, EntityRenderState state) {
      if (state != null && entity instanceof Player && entity != Minecraft.getInstance().player && this.animations.containsKey(entity.getUUID())) {
         UUID player = entity.getUUID();
         BodyAnimator.Watch watch = this.watches.get(player);
         if (watch == null || this.frameCount - watch.read > 3) {
            watch = new BodyAnimator.Watch(this.frameCount);
            this.watches.put(player, watch);
         }

         watch.read = this.frameCount;
         this.watched.put(state, player);
         if (this.frameCount - watch.posed >= 3) {
            this.drawnByOthers.add(player);
         } else {
            this.drawnByOthers.remove(player);
         }
      }
   }

   private static void leaveToScene(LivingEntity entity, ArmedEntityRenderState state) {
      InteractionHand inScene = ClientStations.get().handInScene(entity);
      if (inScene != null) {
         boolean right = inScene == InteractionHand.MAIN_HAND == (entity.getMainArm() == HumanoidArm.RIGHT);
         if (right) {
            state.rightHandItemState.clear();
            state.rightHandItemStack = ItemStack.EMPTY;
         } else {
            state.leftHandItemState.clear();
            state.leftHandItemStack = ItemStack.EMPTY;
         }
      }
   }

   private static void hands(BodyAnimation animation, ArmedEntityRenderState state) {
      boolean hides = animation.hidesHeld();
      if (hides && animation instanceof PuppetBody puppet) {
         hold(puppet.held(HumanoidArm.RIGHT), HumanoidArm.RIGHT, animation.player(), state);
         hold(puppet.held(HumanoidArm.LEFT), HumanoidArm.LEFT, animation.player(), state);
      } else {
         if (hides) {
            state.rightHandItemState.clear();
            state.leftHandItemState.clear();
            state.rightHandItemStack = ItemStack.EMPTY;
            state.leftHandItemStack = ItemStack.EMPTY;
         }

         ItemStack carried = animation.carried();
         if (!carried.isEmpty()) {
            boolean right = animation.workingSide() == HumanoidArm.RIGHT;
            if (hides || (right ? state.rightHandItemStack : state.leftHandItemStack).isEmpty()) {
               hold(carried, right ? HumanoidArm.RIGHT : HumanoidArm.LEFT, animation.player(), state);
            }
         }
      }
   }

   private static void hold(ItemStack stack, HumanoidArm arm, LivingEntity player, ArmedEntityRenderState state) {
      boolean right = arm == HumanoidArm.RIGHT;
      Minecraft.getInstance()
         .getItemModelResolver()
         .updateForLiving(
            right ? state.rightHandItemState : state.leftHandItemState,
            stack,
            right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
            player
         );
      if (right) {
         state.rightHandItemStack = stack;
      } else {
         state.leftHandItemStack = stack;
      }
   }

   public void pose(HumanoidModel<?> model, Object state) {
      if (!this.watched.isEmpty()) {
         UUID player = this.watched.get(state);
         BodyAnimator.Watch watch = player == null ? null : this.watches.get(player);
         if (watch != null) {
            watch.posed = this.frameCount;
         }
      }

      if (!this.drawn.isEmpty()) {
         BodyAnimation animation = this.drawn.get(state);
         if (animation != null) {
            animation.apply(model);
         }
      }
   }

   public void drawStool(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, double x, double y, double z) {
      if (!this.drawn.isEmpty()) {
         BodyAnimation animation = this.drawn.get(state);
         if (animation != null && !(animation.stool() <= 0.0F)) {
            float yaw = !animation.turns() && state instanceof LivingEntityRenderState living ? living.bodyRot : animation.yaw();
            poseStack.pushPose();
            poseStack.translate(x, y + animation.seated() * 0.05859375F, z);
            StoolRenderer.draw(poseStack, collector, state.lightCoords, yaw, animation.stool());
            poseStack.popPose();
         }
      }
   }

   public void drawBook(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, double x, double y, double z) {
      if (!this.drawn.isEmpty()) {
         BodyAnimation animation = this.drawn.get(state);
         if (animation != null && !(animation.bookSize() <= 0.01F)) {
            float yaw = !animation.turns() && state instanceof LivingEntityRenderState living ? living.bodyRot : animation.yaw();
            poseStack.pushPose();
            poseStack.translate(x, y, z);
            BookRenderer.draw(poseStack, collector, state.lightCoords, yaw, animation);
            poseStack.popPose();
         }
      }
   }

   private static BodyAnimation body(AbstractClientPlayer player, ClientStation station) {
      return ClientRegistry.puppet(station.type().id())
         .<BodyAnimation>map(factory -> new PuppetBody(player, station, factory))
         .orElseGet(() -> new BodyAnimation(player, station));
   }

   public void tip(Object state, PoseStack poseStack) {
      if (this.puppet(state) instanceof PuppetBody puppet) {
         puppet.tip(poseStack);
      }
   }

   public void toBack(Object state, PoseStack poseStack) {
      if (this.puppet(state) instanceof PuppetBody puppet) {
         puppet.toBack(poseStack);
      }
   }

   public float puppetHeldSize(Object state) {
      return this.puppet(state) instanceof PuppetBody puppet && puppet.hidesHeld() ? puppet.heldSize() : 1.0F;
   }

   private BodyAnimation puppet(Object state) {
      return this.drawn.isEmpty() ? null : this.drawn.get(state);
   }

   public void holdCarried(Object state, ItemStack stack, HumanoidArm arm, PoseStack poseStack) {
      if (!this.drawn.isEmpty()) {
         BodyAnimation animation = this.drawn.get(state);
         if (animation != null && arm == animation.workingSide()) {
            ItemStack carried = animation.carried();
            if (!carried.isEmpty() && stack.getItem() == carried.getItem()) {
               animation.holdCarried(poseStack);
            }
         }
      }
   }

   public void onModelsReloaded() {
      BookRenderer.reload();
   }

   public PlayerOptions.Self self(ClientStation station) {
      if (this.selfOverride != null) {
         return this.selfOverride;
      } else {
         return station != null && station.scene() != null ? station.scene().definition().player().self() : PlayerOptions.Self.HIDDEN;
      }
   }

   public boolean drawsSelf(FocusController focus, boolean thirdPerson, boolean cameraOutOfHead) {
      return this.self(focus.station()) != PlayerOptions.Self.BODY && !ridesStationEntity(focus.station())
         ? thirdPerson && focus.arrival() < 0.45F
         : thirdPerson || cameraOutOfHead;
   }

   private static boolean ridesStationEntity(ClientStation station) {
      LocalPlayer player = Minecraft.getInstance().player;
      Entity vehicle = player == null ? null : player.getVehicle();
      return vehicle != null && station != null && station.isEntity() && station.entity().<Boolean>map(vehicle::equals).orElse(false);
   }

   public boolean holdsCarried(ClientStation station) {
      LocalPlayer player = Minecraft.getInstance().player;
      BodyAnimation animation = player == null ? null : this.of(player);
      return animation != null && animation.station() == station && this.self(station) == PlayerOptions.Self.BODY && animation.holdsItems();
   }

   public BodyAnimation ownHands(ClientStation station) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && station == this.localStation && this.self(station) == PlayerOptions.Self.HANDS) {
         BodyAnimation animation = this.of(player);
         return animation != null && animation.station() == station && animation.weight() > 0.02F ? animation : null;
      } else {
         return null;
      }
   }

   public void overrideSelf(PlayerOptions.Self self) {
      this.selfOverride = self;
   }

   private static final class Remote {
      final BlockPos pos;
      Direction facing;
      int turn;
      BodyState state;
      boolean seen;

      Remote(BlockPos pos, Direction facing, int turn, BodyState state) {
         this.pos = pos;
         this.facing = facing;
         this.turn = turn;
         this.state = state;
      }
   }

   private static final class Watch {
      int read;
      int posed;

      Watch(int frame) {
         this.read = frame;
         this.posed = frame;
      }
   }
}
