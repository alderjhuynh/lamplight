package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStations;
import com.aura.lamplight.ambrosia.stations.impl.client.StationsClientRuntime;
import com.aura.lamplight.ambrosia.stations.impl.client.book.SceneText;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneRenderer;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.PlacedShape;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class HandProps {
   private static final double CATCH_WITHIN = 0.35;
   private static final double TAKE_WITHIN = 0.3;
   private static final float HOLD_OFF = 0.12F;
   private static final float GRIP_OFF = 0.3F;
   private static final double GRAVITY = 0.04;
   private static final double DRAG = 0.98;
   private static final double BOUNCE = 0.35;
   private static final double SLIDE = 0.7;
   private static final double LIES_UNDER = 0.07;
   private static final double FASTEST = 1.4;
   private static final double GONE_BEYOND = 8.0;
   private static final float DIP_REACH = 2.0F;
   private static final int GIVEN_WITHIN = 40;
   private static final int MORE_AFTER = 10;
   private static final int MORE_EVERY = 4;
   private static final float SOW_ON = 2.0F;
   private static final int SOW_DWELL = 3;
   private static final double SOW_PRESSED = 0.01;
   private static final float SOW_OFF = 4.0F;
   private static final int WAIT_TICKS = 60;
   private static final double ONTO_BLOCK = 0.12;
   private static final float COUNT_PIXEL = 0.009F;
   private static final double COUNT_OVER = 0.2;
   private static final float SIZE = 0.4F;
   private static final float BLOCK_GROWN = 1.3F;
   private static final int PULL_TICKS = 9;
   private static final double PULL_ARC = 0.18;
   private static final double AIM_WITHIN = 0.2;
   private static final Quaternionf IN_FIST = new Quaternionf().rotateX((float)Math.toRadians(-90.0)).rotateZ((float)Math.toRadians(-45.0));
   private static final List<HandProps.Prop> PROPS = new ArrayList<>();
   private static final boolean[] WAS_CLOSED = new boolean[InteractionHand.values().length];
   private static final HandProps.Expected[] EXPECTED = new HandProps.Expected[InteractionHand.values().length];
   private static ClientLevel level;
   private static final long[] HIDDEN_UNTIL = new long[InteractionHand.values().length];
   private static final long HIDDEN_FOR = 100000000L;
   private static HandProps.Prop lettingGo;
   private static InteractionHand lettingGoFrom;
   private static final double HOP = 0.2;
   private static final float TIP_POURS = 100.0F;
   private static final float TIP_FULL = 150.0F;
   private static final float TIP_RIGHTED = 60.0F;
   private static final float TIP_REACH = 14.0F;
   private static final NodeInstance[] GLOWS = new NodeInstance[InteractionHand.values().length];
   private static final int FOLLOWED = 30;
   private static final float HOLLOW_PAST = 0.5F;

   private HandProps() {
   }

   public static boolean holds(InteractionHand hand) {
      for (HandProps.Prop prop : PROPS) {
         if (prop.holder == hand) {
            return true;
         }
      }

      return false;
   }

   public static boolean wants(InteractionHand hand) {
      LocalPlayer player = Minecraft.getInstance().player;
      HandPose pose = Hands.pose(hand);
      return player != null && pose != null && (nearest(pose.position()) != null || passed(hand, pose.position()) != null || source(player, hand, pose) >= 0);
   }

   public static int count() {
      return PROPS.size();
   }

   public static void putBack() {
      PROPS.clear();
      Arrays.fill(EXPECTED, null);
   }

   public static List<String> describe() {
      List<String> lines = new ArrayList<>();

      for (HandProps.Prop prop : PROPS) {
         lines.add(
            String.format(
               Locale.ROOT,
               "prop %s x" + prop.stack.getCount() + " slot=%d at %.3f %.3f %.3f %s",
               prop.stack.getItem(),
               prop.slot,
               prop.position.x,
               prop.position.y,
               prop.position.z,
               prop.holder != null ? "in " + prop.holder : (prop.pulledTo != null ? "pulled to " + prop.pulledTo : (prop.lies ? "lies" : "flies"))
            )
         );
         Vector3f euler = prop.turn.getEulerAnglesYXZ(new Vector3f());
         lines.add(
            String.format(
               Locale.ROOT,
               "  size %.4f inside %.2f wanted %.2f turn yxz %.1f %.1f %.1f%s",
               drawnSize(prop, prop.inside),
               prop.inside,
               prop.wanted,
               Math.toDegrees(euler.y),
               Math.toDegrees(euler.x),
               Math.toDegrees(euler.z),
               prop.look == null
                  ? ""
                  : String.format(
                     Locale.ROOT,
                     " would stand %.2f %.2f %.2f scale %.2f",
                     prop.look.pose().x(),
                     prop.look.pose().y() + prop.look.pose().lift(),
                     prop.look.pose().z(),
                     prop.look.pose().scale()
                  )
            )
         );
      }

      lines.add(HandBelt.describe());

      for (InteractionHand hand : InteractionHand.values()) {
         if (GLOWS[hand.ordinal()] != null) {
            lines.add("glow " + hand + " " + GLOWS[hand.ordinal()].id());
         }

         HandPose pose = Hands.pose(hand);
         if (pose != null) {
            lines.add(String.format(Locale.ROOT, "speed %s %.3f %.3f %.3f", hand, pose.velocity().x, pose.velocity().y, pose.velocity().z));
         }
      }

      return lines;
   }

   public static void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      LocalPlayer player = minecraft.player;
      if (minecraft.level != level || player == null) {
         level = minecraft.level;
         PROPS.clear();
      }

      if (player != null && level != null) {
         if (!Hands.isActive()) {
            PROPS.clear();
         } else if (Hands.isPaused()) {
            putBack();

            for (InteractionHand hand : InteractionHand.values()) {
               WAS_CLOSED[hand.ordinal()] = Hands.isClosed(hand);
            }
         } else {
            for (InteractionHand hand : InteractionHand.values()) {
               boolean closed = Hands.isClosed(hand);
               boolean shut = closed && !WAS_CLOSED[hand.ordinal()];
               WAS_CLOSED[hand.ordinal()] = closed;
               HandPose pose = Hands.pose(hand);
               if (shut && pose != null && !holds(hand) && !HandsSession.isBusy(hand)) {
                  grip(player, hand, pose);
               }
            }

            for (InteractionHand hand : InteractionHand.values()) {
               expected(player, hand);
            }

            HandPull.tick(player);
            HandBelt.tick(player);
            glow();
            Iterator<HandProps.Prop> iterator = PROPS.iterator();
            int[] out = new int[player.getInventory().getContainerSize()];

            while (iterator.hasNext()) {
               HandProps.Prop prop = iterator.next();
               given(player, prop);
               ItemStack inSlot = player.getInventory().getItem(prop.slot);
               if (prop.holder != null && prop.tipped && !inSlot.isEmpty() && !ItemStack.isSameItemSameComponents(inSlot, prop.stack) && pours(prop.stack)) {
                  prop.stack = inSlot.copyWithCount(1);
               }

               if (ItemStack.isSameItemSameComponents(inSlot, prop.stack)
                  && (out[prop.slot] = out[prop.slot] + prop.stack.getCount()) <= inSlot.getCount()
                  && !(prop.position.distanceTo(player.position()) > 8.0)) {
                  prop.before = prop.position;
                  prop.insideBefore = prop.inside;
                  if (prop.holder != null) {
                     held(player, prop);
                  } else if (!prop.lies) {
                     fly(player, prop);
                  }

                  if (prop.velocity != null) {
                     lookAgain(prop);
                  }

                  if (prop.holder == null && (prop.velocity == null || prop.lies && drop(player, prop))) {
                     iterator.remove();
                  }
               } else {
                  iterator.remove();
               }
            }
         }
      }
   }

   private static void grip(LocalPlayer player, InteractionHand hand, HandPose pose) {
      HandBelt.Hung hung = HandBelt.take(player, pose.position());
      if (hung != null) {
         hold(player, hand, hung.slot(), hung.stack().getCount(), pose);
         if (holds(hand)) {
            Hands.feel(hand, HandFeel.POP);
            return;
         }

         HandBelt.put(player, hung.slot(), hung.stack(), pose.position());
      }

      HandProps.Prop passed = passed(hand, pose.position());
      if (passed != null) {
         InteractionHand from = passed.holder;
         takeInto(passed, pose);
         Hands.feel(hand, HandFeel.POP);
         Hands.feel(from, HandFeel.TICK);
      } else {
         HandProps.Prop near = nearest(pose.position());
         if (near != null) {
            takeInto(near, pose);
            near.lies = false;
            Hands.feel(hand, HandFeel.POP);
         } else {
            int slot = source(player, hand, pose);
            if (slot >= 0) {
               ItemStack one = player.getInventory().getItem(slot).copyWithCount(1);
               PROPS.add(new HandProps.Prop(one, slot, pose.position(), hand));
               Hands.feel(hand, HandFeel.POP);
            }
         }
      }
   }

   private static int source(LocalPlayer player, InteractionHand hand, HandPose pose) {
      return !player.containerMenu.getCarried().isEmpty() ? -1 : HandTray.slotAt(player, pose.position());
   }

   static int out(int slot) {
      int out = 0;

      for (HandProps.Prop prop : PROPS) {
         if (prop.slot == slot) {
            out += prop.stack.getCount();
         }
      }

      return out;
   }

   public static Vector3f heldDirection(InteractionHand hand, HandPose pose) {
      for (HandProps.Prop prop : PROPS) {
         if (prop.holder == hand) {
            Quaternionf turn = new Quaternionf(pose.rotation()).mul(prop.inHand).mul(new Quaternionf(IN_FIST).conjugate());
            return turn.transform(new Vector3f(0.0F, 0.0F, -1.0F));
         }
      }

      return null;
   }

   public static ItemStack heldStack(InteractionHand hand) {
      for (HandProps.Prop prop : PROPS) {
         if (prop.holder == hand) {
            return prop.stack;
         }
      }

      return ItemStack.EMPTY;
   }

   public static int layFrom(ClientStation station, InteractionHand hand, String nodeId, int count) {
      LocalPlayer player = Minecraft.getInstance().player;
      NodeInstance node = station.scene() == null ? null : station.scene().node(nodeId);
      if (player != null && node != null && count > 0 && HandsSession.isAt(station)) {
         for (HandProps.Prop prop : PROPS) {
            if ((prop.holder == hand || prop == lettingGo && hand == lettingGoFrom) && !prop.stack.isEmpty()) {
               int laid = HandItems.lay(station, node, player, prop.slot, Math.min(count, prop.stack.getCount()));
               prop.stack.shrink(laid);
               return laid;
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   public static void hideAWhile(InteractionHand hand) {
      HIDDEN_UNTIL[hand.ordinal()] = System.nanoTime() + 100000000L;
   }

   private static boolean letGoToStation(InteractionHand hand, HandProps.Prop prop) {
      lettingGo = prop;
      lettingGoFrom = hand;

      try {
         return HandsSession.offerLetGo(hand, prop.stack.copy());
      } finally {
         lettingGo = null;
         lettingGoFrom = null;
      }
   }

   public static boolean passes(InteractionHand hand) {
      HandPose pose = Hands.pose(hand);
      return pose != null && !holds(hand) && passed(hand, pose.position()) != null;
   }

   private static HandProps.Prop passed(InteractionHand hand, Vec3 palm) {
      HandProps.Prop best = null;
      double bestDistance = 0.3;

      for (HandProps.Prop prop : PROPS) {
         double distance = prop.position.distanceTo(palm);
         if (prop.holder != null && prop.holder != hand && distance <= bestDistance) {
            best = prop;
            bestDistance = distance;
         }
      }

      return best;
   }

   private static void takeInto(HandProps.Prop prop, HandPose pose) {
      Quaternionf hand = new Quaternionf(pose.rotation());
      prop.inHand.set(hand).conjugate().mul(prop.turn).normalize();
      Vec3 from = prop.position.subtract(pose.position());
      Vector3f off = new Vector3f((float)from.x, (float)from.y, (float)from.z);
      if (off.length() > 0.12F) {
         off.normalize(0.12F);
      }

      hand.transformInverse(off, prop.offHand);
      prop.offSize = drawnSize(prop, prop.inside);
      prop.holder = pose.hand();
      prop.velocity = Vec3.ZERO;
      prop.atSource = false;
   }

   private static Vec3 inFist(HandProps.Prop prop, HandPose pose) {
      return inFist(prop, pose, prop.inside);
   }

   private static Vec3 inFist(HandProps.Prop prop, HandPose pose, float inside) {
      prop.turn.set(pose.rotation()).mul(prop.inHand);
      Vector3f off = pose.rotation().transform(prop.offHand, new Vector3f());
      if (prop.offSize > 0.0F) {
         off.mul(drawnSize(prop, inside) / prop.offSize);
      }

      return pose.position().add(off.x, off.y, off.z);
   }

   private static void lookAgain(HandProps.Prop prop) {
      prop.look = prop.pulledTo == null && !prop.lies ? HandPlace.look(prop.position, prop.turn, prop.stack, prop.wanted) : null;
      prop.inside = prop.look == null ? 0.0F : prop.look.inside();
   }

   private static float handScale(ItemStack stack) {
      return stack.getItem() instanceof BlockItem ? 0.52F : 0.4F;
   }

   private static PlacedShape handShape(ItemStack stack) {
      return PlacedShape.of(stack, level, false, true);
   }

   private static float drawnSize(HandProps.Prop prop, float inside) {
      float own = handScale(prop.stack) * handShape(prop.stack).longest();
      HandPlace.Look look = prop.look;
      return look != null && !(inside <= 0.0F) ? own + (look.scale() * look.shape().longest() - own) * Math.min(1.0F, inside) : own;
   }

   private static HandProps.Prop nearest(Vec3 palm) {
      HandProps.Prop best = null;
      double bestDistance = 0.35;

      for (HandProps.Prop prop : PROPS) {
         double distance = prop.position.distanceTo(palm);
         if (prop.holder == null && distance <= bestDistance) {
            best = prop;
            bestDistance = distance;
         }
      }

      return best;
   }

   private static void held(LocalPlayer player, HandProps.Prop prop) {
      HandPose pose = Hands.pose(prop.holder);
      if (pose == null) {
         prop.holder = null;
      } else {
         prop.position = inFist(prop, pose);
         if (Hands.isClosed(prop.holder)) {
            more(player, prop, pose);
            moreFromStation(player, prop, pose);
            dip(player, prop, pose);
            tip(player, prop, pose);
            sow(player, prop);
         } else {
            prop.atSource = false;
            InteractionHand hand = prop.holder;
            prop.holder = null;
            if (prop.stack.isEmpty()) {
               prop.velocity = null;
            } else if (HandBelt.put(player, prop.slot, prop.stack, pose.position())) {
               Hands.feel(hand, HandFeel.THUD, 0.5F);
               prop.velocity = null;
            } else if (!HandTray.isAt(pose.position()) && letGoToStation(hand, prop)) {
               Hands.feel(hand, HandFeel.THUD, 0.5F);
               prop.velocity = null;
            } else if (HandTray.isAt(pose.position())) {
               int cell = HandTray.cellAt(pose.position());
               ClientStation station = HandsSession.station();
               if (cell >= 0
                  && cell != prop.slot
                  && station != null
                  && HandsSession.isAt(station)
                  && HandItems.moveInInventory(station, player, prop.slot, cell, prop.stack.getCount())) {
                  Hands.feel(hand, HandFeel.THUD, 0.5F);
               }

               prop.velocity = null;
            } else {
               Hands.Touch touch = Hands.touch(pose);
               prop.refusedBy = null;
               if (touch != null && !HandsSession.isAt(touch.station()) && waitFor(player, prop, touch.station().pos(), prop.position, touch.node().id())) {
                  Hands.feel(hand, HandFeel.THUD, 0.5F);
               } else {
                  boolean atSlot = touch != null && HandsSession.isAt(touch.station()) && takesItems(touch.station(), touch.node());
                  if (!atSlot && HandPlace.put(player, prop.slot, prop.stack.getCount(), prop.position, prop.turn, pose.velocity(), prop.wanted)) {
                     prop.velocity = null;
                     Hands.feel(hand, HandFeel.THUD, 0.5F);
                  } else if (touch != null
                     && HandsSession.isAt(touch.station())
                     && !fallsIn(touch.station(), pose.position())
                     && HandItems.lay(touch.station(), touch.node(), player, prop.slot, prop.stack.getCount()) > 0) {
                     prop.velocity = null;
                     Hands.feel(hand, HandFeel.THUD);
                  } else {
                     Vec3 speed = pose.velocity();
                     prop.velocity = speed.length() > 1.4 ? speed.normalize().scale(1.4) : speed;
                     Vec3 across = prop.velocity.cross(new Vec3(0.0, 1.0, 0.0));
                     if (across.lengthSqr() > 1.0E-6) {
                        prop.spinAxis.set((float)across.x, (float)across.y, (float)across.z).normalize();
                     }

                     prop.spin = (float)Math.min(0.9, prop.velocity.length() * 1.6);
                  }
               }
            }
         }
      }
   }

   private static void more(LocalPlayer player, HandProps.Prop prop, HandPose pose) {
      if (prop.atSource) {
         if (!HandTray.isNear(prop.slot, pose.position())) {
            prop.atSource = false;
         } else if (++prop.atSourceFor >= 10 && --prop.moreIn <= 0) {
            int taken = prop.stack.getCount();
            if (out(prop.slot) < player.getInventory().getItem(prop.slot).getCount()) {
               prop.stack.setCount(taken + 1);
               prop.moreIn = Math.max(1, 4 - taken / 3);
               Hands.feel(prop.holder, HandFeel.TICK, 0.8F);
            }
         }
      }
   }

   private static void sow(LocalPlayer player, HandProps.Prop prop) {
      ClientStation station = HandsSession.stationAt(prop.position);
      SceneInstance scene = station == null ? null : station.scene();
      if (scene != null && HandsSession.isAt(station) && !prop.atSource && !prop.stack.isEmpty()) {
         Vector3f at = sowPoint(station, prop);
         if (prop.sownAt == null || !within(prop.sownAt, at, 4.0F)) {
            prop.sownAt = null;
            NodeInstance on = slotUnder(scene, at);
            if (on != prop.sowingOver) {
               prop.sowingOver = on;
               prop.sowingFor = 0;
               if (on != null) {
                  Hands.feel(prop.holder, HandFeel.TICK);
               }
            }

            if (on == null) {
               prop.sowReady = true;
            } else if (++prop.sowingFor >= 3 || !(HandSolid.depth(prop.holder) < 0.01)) {
               prop.sownAt = on;
               if (prop.sowReady && HandItems.mayTake(station, on, prop.stack)) {
                  if (HandItems.lay(station, on, player, prop.slot, 1) > 0) {
                     prop.stack.shrink(1);
                     Hands.feel(prop.holder, HandFeel.THUD, 0.7F);
                  }
               }
            }
         }
      } else {
         prop.sownAt = null;
      }
   }

   private static Vector3f sowPoint(ClientStation station, HandProps.Prop prop) {
      return stationPoint(station, prop.holder == null ? prop.position : prop.position.add(HandSolid.offset(prop.holder)));
   }

   private static NodeInstance slotUnder(SceneInstance scene, Vector3f at) {
      for (NodeInstance node : scene.nodes()) {
         if (node.definition().slot().isPresent() && node.placed() == null && node.isEnabled() && within(node, at, 2.0F)) {
            return node;
         }
      }

      return null;
   }

   private static boolean within(NodeInstance node, Vector3f at, float above) {
      Box box = node.collider();
      if (box == null) {
         return false;
      }

      Vector3f local = node.matrix().invert(new Matrix4f()).transformPosition(at, new Vector3f());
      return local.x >= box.from().x()
         && local.x <= box.to().x()
         && local.z >= box.from().z()
         && local.z <= box.to().z()
         && local.y >= box.from().y() - 0.05F
         && local.y <= box.to().y() + above;
   }

   private static void moreFromStation(LocalPlayer player, HandProps.Prop prop, HandPose pose) {
      NodeInstance from = prop.takenFrom;
      ClientStation station = HandsSession.stationAt(pose.position());
      if (from != null) {
         Hands.Touch touch = Hands.touch(pose);
         if (station == null || !HandsSession.isAt(station) || touch == null || touch.node() != from) {
            prop.takenFrom = null;
         } else if (++prop.atSourceFor >= 10 && --prop.moreIn <= 0) {
            int before = player.getInventory().getItem(prop.slot).getCount();
            int slot = HandItems.takeInto(station, from, player);
            if (slot != prop.slot) {
               prop.takenFrom = null;
            } else {
               int taken = player.getInventory().getItem(prop.slot).getCount() - before;
               prop.stack.grow(taken > 0 ? taken : HandItems.lastTaken);
               prop.moreIn = Math.max(1, 4 - prop.atSourceFor / 30);
               Hands.feel(prop.holder, HandFeel.POP, 0.6F);
            }
         }
      }
   }

   static void hold(LocalPlayer player, InteractionHand hand, int slot, int taken, HandPose pose) {
      hold(player, hand, slot, taken, pose, null);
   }

   static void hold(LocalPlayer player, InteractionHand hand, int slot, int taken, HandPose pose, NodeInstance from) {
      hold(player, hand, slot, taken, pose, from, null);
   }

   static void hold(LocalPlayer player, InteractionHand hand, int slot, int taken, HandPose pose, NodeInstance from, HandPlace.Taken lay) {
      ItemStack stack = player.getInventory().getItem(slot);
      int count = Math.min(taken, stack.getCount() - out(slot));
      if (!stack.isEmpty() && count > 0 && !holds(hand)) {
         HandProps.Prop prop = new HandProps.Prop(stack.copyWithCount(count), slot, pose.position(), hand);
         if (lay != null) {
            Quaternionf palm = new Quaternionf(pose.rotation());
            prop.turn.set(lay.turn());
            prop.inHand.set(palm).conjugate().mul(lay.turn()).normalize();
            Vec3 from2 = lay.center().subtract(pose.position());
            Vector3f off = new Vector3f((float)from2.x, (float)from2.y, (float)from2.z);
            if (off.length() > 0.3F) {
               off.normalize(0.3F);
            }

            palm.transformInverse(off, prop.offHand);
            prop.wanted = lay.wanted();
            prop.position = pose.position().add(off.x, off.y, off.z);
            prop.before = prop.position;
            lookAgain(prop);
            prop.insideBefore = prop.inside;
            prop.offSize = drawnSize(prop, prop.inside);
         }

         prop.atSource = false;
         prop.takenFrom = from;
         prop.dipped = true;
         PROPS.add(prop);
      }
   }

   private static void dip(LocalPlayer player, HandProps.Prop prop, HandPose pose) {
      ClientStation station = HandsSession.stationAt(prop.position);
      SceneInstance scene = station == null ? null : station.scene();
      if (scene != null && HandsSession.isAt(station)) {
         Vector3f at = stationPoint(station, prop.position);
         Vector3f local = new Vector3f();
         Matrix4f toNode = new Matrix4f();
         NodeInstance under = null;

         for (NodeInstance node : scene.nodes()) {
            if (node.liquid() != null && !node.definition().tank().isEmpty() && node.isVisible() && !(node.liquid().fraction() <= 0.01F)) {
               Box inner = node.definition().tank().get().inner();
               float surface = inner.from().y() + (inner.to().y() - inner.from().y()) * node.liquid().fraction();
               node.matrix().invert(toNode).transformPosition(at, local);
               if (local.x >= inner.from().x()
                  && local.x <= inner.to().x()
                  && local.z >= inner.from().z()
                  && local.z <= inner.to().z()
                  && local.y >= inner.from().y() - 2.0F
                  && local.y <= surface + 2.0F) {
                  under = node;
                  break;
               }
            }
         }

         if (under == null) {
            prop.dipped = false;
         } else if (!prop.dipped) {
            prop.dipped = true;
            NodeInstance clicked = under;
            float smallest = Float.MAX_VALUE;

            for (NodeInstance node : scene.nodes()) {
               Box box = node.collider();
               if (box != null && node.isEnabled() && node.definition().pickable()) {
                  node.matrix().invert(toNode).transformPosition(at, local);
                  float size = (box.to().x() - box.from().x()) * (box.to().y() - box.from().y()) * (box.to().z() - box.from().z());
                  if (size < smallest
                     && local.x >= box.from().x()
                     && local.x <= box.to().x()
                     && local.y >= box.from().y()
                     && local.y <= box.to().y()
                     && local.z >= box.from().z()
                     && local.z <= box.to().z()) {
                     clicked = node;
                     smallest = size;
                  }
               }
            }

            if (HandItems.lay(station, clicked, player, prop.slot, 1) > 0) {
               Hands.feel(prop.holder, HandFeel.THICK);
               Inventory inventory = player.getInventory();
               prop.dippedWith = new ItemStack[36];

               for (int slot = 0; slot < prop.dippedWith.length; slot++) {
                  prop.dippedWith[slot] = inventory.getItem(slot).copy();
               }

               prop.givenWithin = 40;
            }
         }
      } else {
         prop.dipped = false;
      }
   }

   public static void expect(InteractionHand hand, ItemStack stack) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && hand != null && !stack.isEmpty() && !holds(hand)) {
         Inventory inventory = player.getInventory();
         ItemStack[] before = new ItemStack[36];

         for (int slot = 0; slot < before.length; slot++) {
            before[slot] = inventory.getItem(slot).copy();
         }

         EXPECTED[hand.ordinal()] = new HandProps.Expected(stack.copy(), before);
      }
   }

   private static void expected(LocalPlayer player, InteractionHand hand) {
      HandProps.Expected expected = EXPECTED[hand.ordinal()];
      if (expected != null) {
         HandPose pose = Hands.pose(hand);
         if (pose != null && Hands.isClosed(hand) && !holds(hand) && --expected.within > 0) {
            Inventory inventory = player.getInventory();

            for (int slot = 0; slot < expected.before.length; slot++) {
               ItemStack now = inventory.getItem(slot);
               ItemStack then = expected.before[slot];
               int gained = now.isEmpty() || !now.is(expected.stack.getItem())
                  ? 0
                  : (ItemStack.isSameItemSameComponents(then, now) ? now.getCount() - then.getCount() : now.getCount());
               if (gained > 0) {
                  EXPECTED[hand.ordinal()] = null;
                  hold(player, hand, slot, gained, pose);
                  Hands.feel(hand, HandFeel.POP);
                  return;
               }
            }
         } else {
            EXPECTED[hand.ordinal()] = null;
         }
      }
   }

   private static void given(LocalPlayer player, HandProps.Prop prop) {
      if (prop.givenWithin > 0 && prop.holder != null) {
         prop.givenWithin--;
         Inventory inventory = player.getInventory();

         for (int slot = 0; slot < prop.dippedWith.length; slot++) {
            ItemStack now = inventory.getItem(slot);
            ItemStack then = prop.dippedWith[slot];
            if (!now.isEmpty()
               && (!ItemStack.isSameItemSameComponents(now, then) || now.getCount() > then.getCount())
               && !ItemStack.isSameItemSameComponents(now, prop.stack)) {
               prop.slot = slot;
               prop.stack = now.copyWithCount(1);
               prop.givenWithin = 0;
               return;
            }
         }
      } else {
         prop.givenWithin = 0;
      }
   }

   private static Vector3f stationPoint(ClientStation station, Vec3 point) {
      BlockPos pos = station.pos();
      return station.stationToWorld(new Matrix4f())
         .invert()
         .transformPosition(new Vector3f((float)(point.x - pos.getX()), (float)(point.y - pos.getY()), (float)(point.z - pos.getZ())));
   }

   private static boolean drop(LocalPlayer player, HandProps.Prop prop) {
      BlockPos in = BlockPos.containing(prop.position);
      BlockPos under = BlockPos.containing(prop.position.subtract(0.0, 0.05, 0.0));
      if (!HandsSession.isOpen(in)
         && !HandsSession.isOpen(under)
         && StationsClientRuntime.handStationAt(player, in) == null
         && StationsClientRuntime.handStationAt(player, under) == null) {
         if (ClientPlatform.INSTANCE.serverHasChannel() && ClientStations.get().serverHasFeature(2)) {
            ClientPlatform.INSTANCE.sendToServer(new Packets.DropAt(prop.slot, prop.stack.getCount(), prop.position.x, prop.position.y, prop.position.z));
            player.getInventory().removeItem(prop.slot, prop.stack.getCount());
            return true;
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   private static void fly(LocalPlayer player, HandProps.Prop prop) {
      if (prop.pulledTo != null) {
         pulled(prop);
      } else if (prop.waitsAt != null) {
         waiting(player, prop);
      } else if (land(player, prop)) {
         prop.velocity = null;
      } else {
         Vec3 velocity = prop.velocity.add(0.0, -0.04, 0.0).scale(0.98);
         if (prop.into != null) {
            velocity = new Vec3(velocity.x * 0.6, velocity.y, velocity.z * 0.6);
            Vec3 down = prop.position.add(velocity);
            prop.position = new Vec3(down.x, Math.max(down.y, prop.intoFloor), down.z);
            prop.velocity = velocity;
         } else {
            Vec3 next = prop.position.add(velocity);
            BlockHitResult hit = level.clip(new ClipContext(prop.position, next, Block.COLLIDER, Fluid.NONE, player));
            BlockHitResult cube = stationCube(player, prop.position, hit.getType() == Type.BLOCK ? hit.getLocation() : next);
            if (cube != null) {
               if (intoStation(player, prop, cube, velocity)) {
                  return;
               }

               hit = cube;
            } else if (hit.getType() == Type.BLOCK && intoHollow(player, prop, hit, velocity)) {
               prop.velocity = null;
               return;
            }

            if (cube != null
               || hit.getType() != Type.BLOCK
               || !waitFor(
                  player,
                  prop,
                  hit.getBlockPos(),
                  hit.getLocation().add(new Vec3(hit.getDirection().getStepX(), hit.getDirection().getStepY(), hit.getDirection().getStepZ()).scale(0.02)),
                  null
               )) {
               if (hit.getType() == Type.BLOCK) {
                  Direction face = hit.getDirection();
                  Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
                  double into = velocity.dot(normal);
                  Vec3 along = velocity.subtract(normal.scale(into)).scale(0.7);
                  velocity = along.add(normal.scale(-into * 0.35));
                  next = hit.getLocation().add(normal.scale(0.02));
                  prop.spin *= 0.5F;
                  if (face == Direction.UP && velocity.length() < 0.07) {
                     velocity = Vec3.ZERO;
                     prop.lies = true;
                     prop.spin = 0.0F;
                  }
               }

               BlockPos within = BlockPos.containing(prop.position);
               AABB block = new AABB(within);
               if (HandsSession.openAt(within) != null && block.contains(prop.position) && !block.contains(next) && next.y < block.maxY) {
                  double x = Math.max(block.minX + 0.02, Math.min(block.maxX - 0.02, next.x));
                  double z = Math.max(block.minZ + 0.02, Math.min(block.maxZ - 0.02, next.z));
                  velocity = new Vec3(x == next.x ? velocity.x : 0.0, velocity.y, z == next.z ? velocity.z : 0.0);
                  double y = next.y;
                  if (y < block.minY + 0.02) {
                     y = block.minY + 0.02;
                     velocity = Vec3.ZERO;
                     prop.lies = true;
                     prop.spin = 0.0F;
                  }

                  next = new Vec3(x, y, z);
               }

               prop.position = next;
               prop.velocity = velocity;
               if (prop.spin > 0.001F) {
                  prop.turn.premul(new Quaternionf().rotationAxis(prop.spin, prop.spinAxis));
               }
            }
         }
      }
   }

   private static BlockHitResult stationCube(LocalPlayer player, Vec3 from, Vec3 to) {
      BlockHitResult best = null;
      double nearest = Double.MAX_VALUE;

      for (BlockPos pos : BlockPos.betweenClosed(
         BlockPos.containing(Math.min(from.x, to.x), Math.min(from.y, to.y), Math.min(from.z, to.z)),
         BlockPos.containing(Math.max(from.x, to.x), Math.max(from.y, to.y), Math.max(from.z, to.z))
      )) {
         AABB block = new AABB(pos);
         if (!block.contains(from) && (HandsSession.isOpen(pos) || StationsClientRuntime.handStationAt(player, pos) != null)) {
            BlockHitResult hit = Shapes.block().clip(from, to, pos);
            if (hit != null && hit.getType() == Type.BLOCK && hit.getLocation().distanceToSqr(from) < nearest) {
               nearest = hit.getLocation().distanceToSqr(from);
               best = new BlockHitResult(hit.getLocation(), hit.getDirection(), pos.immutable(), false);
            }
         }
      }

      return best;
   }

   private static boolean intoStation(LocalPlayer player, HandProps.Prop prop, BlockHitResult cube, Vec3 velocity) {
      BlockPos pos = cube.getBlockPos();
      ClientStation open = HandsSession.openAt(pos);
      if (open == null) {
         Direction face = cube.getDirection();
         return waitFor(player, prop, pos, cube.getLocation().add(new Vec3(face.getStepX(), face.getStepY(), face.getStepZ()).scale(0.02)), null);
      }

      if (HandsSession.isAt(open) && open.scene() != null) {
         prop.position = cube.getLocation().add(velocity.normalize().scale(0.01));
         prop.velocity = velocity;
         if (land(player, prop)) {
            prop.velocity = null;
         }

         return true;
      } else {
         return false;
      }
   }

   private static void pulled(HandProps.Prop prop) {
      HandPose pose = Hands.pose(prop.pulledTo);
      if (pose == null) {
         prop.pulledTo = null;
      } else {
         prop.pullTick++;
         double t = Math.min(1.0, prop.pullTick / 9.0);
         double eased = 1.0 - (1.0 - t) * (1.0 - t);
         Vec3 target = pose.position();
         double lift = prop.pullFrom.distanceTo(target) * 0.18 * 4.0 * t * (1.0 - t);
         Vec3 next = prop.pullFrom.lerp(target, eased).add(0.0, lift, 0.0);
         prop.velocity = next.subtract(prop.position);
         prop.position = next;
         prop.turn.premul(new Quaternionf().rotationAxis(0.25F, prop.spinAxis));
         if (!(t < 1.0)) {
            InteractionHand hand = prop.pulledTo;
            prop.pulledTo = null;
            if (Hands.isClosed(hand) && !holds(hand)) {
               takeInto(prop, pose);
               Hands.feel(hand, HandFeel.POP);
            }
         }
      }
   }

   static boolean pull(LocalPlayer player, InteractionHand hand, int slot, int count, Vec3 from) {
      ItemStack stack = player.getInventory().getItem(slot);
      int shown = Math.min(count, stack.getCount() - out(slot));
      if (!stack.isEmpty() && shown > 0 && !holds(hand)) {
         HandProps.Prop prop = new HandProps.Prop(stack.copyWithCount(shown), slot, from, null);
         prop.atSource = false;
         startPull(prop, hand);
         PROPS.add(prop);
         return true;
      } else {
         return false;
      }
   }

   static Vec3 lyingAlong(Vec3 origin, Vec3 direction, double reach) {
      Vec3 best = null;
      double bestAlong = reach;

      for (HandProps.Prop prop : PROPS) {
         if (prop.holder == null && prop.pulledTo == null) {
            Vec3 to = prop.position.subtract(origin);
            double along = to.dot(direction);
            if (along > 0.0 && along < bestAlong && to.subtract(direction.scale(along)).length() <= 0.2) {
               best = prop.position;
               bestAlong = along;
            }
         }
      }

      return best;
   }

   static boolean pullLying(InteractionHand hand, Vec3 at) {
      for (HandProps.Prop prop : PROPS) {
         if (prop.holder == null && prop.pulledTo == null && prop.position.distanceToSqr(at) < 1.0E-4 && !holds(hand)) {
            prop.lies = false;
            startPull(prop, hand);
            return true;
         }
      }

      return false;
   }

   private static void startPull(HandProps.Prop prop, InteractionHand hand) {
      prop.pulledTo = hand;
      prop.pullFrom = prop.position;
      prop.pullTick = 0;
      prop.into = null;
      prop.velocity = Vec3.ZERO;
   }

   static boolean pulling(InteractionHand hand) {
      for (HandProps.Prop prop : PROPS) {
         if (prop.pulledTo == hand) {
            return true;
         }
      }

      return false;
   }

   private static boolean waitFor(LocalPlayer player, HandProps.Prop prop, BlockPos pos, Vec3 at, String node) {
      if (!pos.equals(prop.waitedAt) && HandsSession.openAt(pos) == null && HandsSession.wakeFor(player, pos)) {
         prop.waitsAt = pos.immutable();
         prop.waitedAt = prop.waitsAt;
         prop.waitsFor = 60;
         prop.waitNode = node;
         prop.position = at;
         prop.velocity = Vec3.ZERO;
         prop.lies = false;
         prop.into = null;
         return true;
      } else {
         return false;
      }
   }

   private static void waiting(LocalPlayer player, HandProps.Prop prop) {
      ClientStation open = HandsSession.openAt(prop.waitsAt);
      if (open == null) {
         if (--prop.waitsFor <= 0 || !HandsSession.isOpen(prop.waitsAt)) {
            prop.velocity = null;
         }
      } else {
         prop.waitsAt = null;
         NodeInstance node = prop.waitNode != null && open.scene() != null ? open.scene().node(prop.waitNode) : null;
         if ((node == null || !takesItems(open, node) || HandItems.lay(open, node, player, prop.slot, prop.stack.getCount()) <= 0)
            && prop.waitNode == null
            && !land(player, prop)) {
            Vec3 middle = Vec3.atCenterOf(prop.waitedAt);
            prop.velocity = new Vec3((middle.x - prop.position.x) * 0.2, 0.12, (middle.z - prop.position.z) * 0.2);
         } else {
            prop.velocity = null;
         }
      }
   }

   private static boolean land(LocalPlayer player, HandProps.Prop prop) {
      prop.into = null;
      ClientStation station = HandsSession.stationAt(prop.position);
      SceneInstance scene = station == null ? null : station.scene();
      if (scene != null
         && HandsSession.isAt(station)
         && !(prop.position.distanceToSqr(Vec3.atCenterOf(station.pos())) > 2.25)
         && player.containerMenu.getCarried().isEmpty()) {
         if (prop.velocity.y <= 0.0
            && HandPlace.isOver(prop.position)
            && HandPlace.put(player, prop.slot, prop.stack.getCount(), prop.position, prop.turn, prop.velocity, prop.wanted)) {
            return true;
         }

         Vector3f at = stationPoint(station, prop.position);
         if (ontoBlock(player, station, scene, prop, at)) {
            return true;
         }

         if (prop.velocity.y > 0.0) {
            return false;
         }

         HandProps.Taker taker = taker(station, scene, at, 0.0F);
         if (taker != null && taker.node() != prop.refusedBy) {
            if (at.y > taker.floor() + 0.5F) {
               prop.into = taker.node();
               prop.intoFloor = station.toWorld(at.x, taker.floor(), at.z).y;
               return false;
            }

            if (HandItems.lay(station, taker.node(), player, prop.slot, prop.stack.getCount()) > 0) {
               return true;
            }

            prop.refusedBy = taker.node();
            return false;
         } else {
            SceneInstance.Hit hit = scene.pick(at.add(0.0F, 1.0F, 0.0F), new Vector3f(0.0F, -1.0F, 0.0F), node -> node.isEnabled() && takesItems(station, node));
            Box under = hit == null ? null : hit.node().collider();
            boolean flat = under == null || under.to().y() - under.from().y() <= 2.0F;
            return hit != null && flat && hit.distance() <= 3.0F && HandItems.lay(station, hit.node(), player, prop.slot, prop.stack.getCount()) > 0;
         }
      } else {
         return false;
      }
   }

   private static void tip(LocalPlayer player, HandProps.Prop prop, HandPose pose) {
      if (!pours(prop.stack)) {
         prop.tipped = false;
      } else {
         Vector3f up = new Quaternionf(pose.rotation()).transform(new Vector3f(0.0F, 1.0F, 0.0F));
         float tilt = (float)Math.toDegrees(Math.acos(Math.max(-1.0F, Math.min(1.0F, up.y))));
         if (tilt < 60.0F) {
            prop.tipped = false;
         } else if (!(tilt < 100.0F)) {
            float flow = Math.min(1.0F, 0.3F + 0.7F * (tilt - 100.0F) / 50.0F);
            Vec3 neck = prop.position.add(up.x * 0.12, up.y * 0.12, up.z * 0.12);
            stream(prop.stack, neck, flow);
            Hands.feel(pose.hand(), HandFeel.THICK, 0.6F * flow);
            ClientStation station = HandsSession.stationAt(neck);
            SceneInstance scene = station == null ? null : station.scene();
            if (!prop.tipped && scene != null && HandsSession.isAt(station) && player.containerMenu.getCarried().isEmpty()) {
               SceneInstance.Hit under = scene.pick(
                  stationPoint(station, neck),
                  new Vector3f(0.0F, -1.0F, 0.0F),
                  node -> node.isEnabled() && (takesItems(station, node) || node.definition().tank().isPresent())
               );
               if (under != null && !(under.distance() > 14.0F)) {
                  prop.tipped = true;
                  if (HandItems.lay(station, under.node(), player, prop.slot, 1) > 0) {
                     Hands.feel(pose.hand(), HandFeel.THUD, 0.6F);
                  }
               }
            }
         }
      }
   }

   private static boolean pours(ItemStack stack) {
      Item item = stack.getItem();
      return item instanceof BucketItem && !stack.is(Items.BUCKET) || stack.is(Items.MILK_BUCKET) || item instanceof PotionItem || stack.is(Items.HONEY_BOTTLE);
   }

   private static void stream(ItemStack stack, Vec3 neck, float flow) {
      ParticleOptions drop;
      if (stack.is(Items.LAVA_BUCKET)) {
         drop = ParticleTypes.FALLING_LAVA;
      } else if (stack.is(Items.HONEY_BOTTLE)) {
         drop = ParticleTypes.FALLING_HONEY;
      } else if (!(stack.getItem() instanceof PotionItem) && !stack.is(Items.MILK_BUCKET)) {
         drop = ParticleTypes.FALLING_WATER;
      } else {
         int color = stack.getItem() instanceof PotionItem
            ? ((PotionContents)stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)).getColor()
            : 16053488;
         drop = new DustParticleOptions(color & 16777215, 0.8F);
      }

      int count = 1 + Math.round(2.0F * flow);

      for (int i = 0; i < count; i++) {
         double spread = 0.02 * flow;
         level.addParticle(
            drop,
            neck.x + (level.getRandom().nextDouble() - 0.5) * spread,
            neck.y - i * 0.05,
            neck.z + (level.getRandom().nextDouble() - 0.5) * spread,
            0.0,
            -0.2 * flow,
            0.0
         );
      }
   }

   private static void glow() {
      for (InteractionHand hand : InteractionHand.values()) {
         HandProps.Prop held = null;

         for (HandProps.Prop prop : PROPS) {
            if (prop.holder == hand && !prop.stack.isEmpty()) {
               held = prop;
            }
         }

         HandPose pose = Hands.pose(hand);
         NodeInstance now = held != null && pose != null && Hands.isClosed(hand) ? landing(held, pose) : null;
         InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
         NodeInstance before = GLOWS[hand.ordinal()];
         GLOWS[hand.ordinal()] = now;
         if (before != null && before != now && before != GLOWS[other.ordinal()] && before != Hands.at(hand) && before != Hands.at(other)) {
            before.setHovered(false);
         }

         if (now != null) {
            now.setHovered(true);
         }
      }
   }

   private static NodeInstance landing(HandProps.Prop prop, HandPose pose) {
      ClientStation station = HandsSession.stationAt(prop.position);
      SceneInstance scene = station == null ? null : station.scene();
      if (scene != null && HandsSession.isAt(station)) {
         NodeInstance sowing = prop.atSource ? null : slotUnder(scene, sowPoint(station, prop));
         if (sowing != null) {
            return HandItems.wouldTake(station, sowing, prop.stack) ? sowing : null;
         }

         Hands.Touch touch = Hands.touch(pose);
         if (touch != null && touch.station() == station) {
            return takesItems(station, touch.node()) && HandItems.wouldTake(station, touch.node(), prop.stack) ? touch.node() : null;
         }

         Vec3 position = prop.position;
         Vec3 speed = pose.velocity();
         if (speed.length() > 1.4) {
            speed = speed.normalize().scale(1.4);
         }

         Vec3 middle = Vec3.atCenterOf(station.pos());
         AABB onto = new AABB(station.pos()).inflate(0.03, 0.0, 0.03).expandTowards(0.0, 0.12, 0.0);

         for (int step = 0; step < 30; step++) {
            speed = speed.add(0.0, -0.04, 0.0).scale(0.98);
            Vec3 next = position.add(speed);
            if (next.distanceToSqr(middle) <= 2.25) {
               Vector3f at = stationPoint(station, next);
               HandProps.Taker taker = taker(station, scene, new Vector3f(at), 0.0F);
               if (taker != null) {
                  return HandItems.wouldTake(station, taker.node(), prop.stack) ? taker.node() : null;
               }

               if (speed.y <= 0.0) {
                  SceneInstance.Hit hit = scene.pick(
                     new Vector3f(at).add(0.0F, 1.0F, 0.0F), new Vector3f(0.0F, -1.0F, 0.0F), node -> node.isEnabled() && takesItems(station, node)
                  );
                  Box under = hit == null ? null : hit.node().collider();
                  if (hit != null && (under == null || under.to().y() - under.from().y() <= 2.0F) && hit.distance() <= 3.0F) {
                     return HandItems.wouldTake(station, hit.node(), prop.stack) ? hit.node() : null;
                  }
               }

               if (onto.contains(next)) {
                  return nearestTaking(station, scene, prop.stack, at);
               }
            }

            BlockHitResult hit = level.clip(new ClipContext(position, next, Block.COLLIDER, Fluid.NONE, Minecraft.getInstance().player));
            if (hit.getType() == Type.BLOCK) {
               if (!hit.getBlockPos().equals(station.pos())) {
                  return null;
               }

               Vec3 inside = hit.getLocation().add(speed.normalize().scale(0.03125));
               HandProps.Taker taker = taker(station, scene, stationPoint(station, inside), 0.0F);
               if (taker != null) {
                  return HandItems.wouldTake(station, taker.node(), prop.stack) ? taker.node() : null;
               }

               return hit.getDirection() == Direction.UP ? nearestTaking(station, scene, prop.stack, stationPoint(station, hit.getLocation())) : null;
            }

            position = next;
         }

         return null;
      } else {
         return null;
      }
   }

   private static NodeInstance nearestTaking(ClientStation station, SceneInstance scene, ItemStack stack, Vector3f at) {
      NodeInstance nearest = null;
      float best = Float.MAX_VALUE;

      for (NodeInstance node : scene.nodes()) {
         if (node.definition().slot().isPresent()
            && node.placed() == null
            && node.isEnabled()
            && node.collider() != null
            && HandItems.wouldTake(station, node, stack)) {
            float distance = middleOf(node).distanceSquared(at);
            if (distance < best) {
               best = distance;
               nearest = node;
            }
         }
      }

      return nearest;
   }

   private static boolean intoHollow(LocalPlayer player, HandProps.Prop prop, BlockHitResult hit, Vec3 velocity) {
      ClientStation station = HandsSession.openAt(hit.getBlockPos());
      SceneInstance scene = station == null ? null : station.scene();
      if (scene != null && HandsSession.isAt(station) && hit.getBlockPos().equals(station.pos()) && player.containerMenu.getCarried().isEmpty()) {
         Vec3 inside = hit.getLocation().add(velocity.normalize().scale(0.03125));
         HandProps.Taker taker = taker(station, scene, stationPoint(station, inside), 0.0F);
         if (taker != null && taker.node() != prop.refusedBy) {
            if (HandItems.lay(station, taker.node(), player, prop.slot, prop.stack.getCount()) > 0) {
               return true;
            }

            prop.refusedBy = taker.node();
            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean ontoBlock(LocalPlayer player, ClientStation station, SceneInstance scene, HandProps.Prop prop, Vector3f at) {
      AABB block = new AABB(station.pos()).inflate(0.03, 0.0, 0.03).expandTowards(0.0, 0.12, 0.0);
      if (!block.contains(prop.position)) {
         prop.refusedOnBlock = false;
         return false;
      }

      if (!prop.refusedOnBlock
         && (
            taker(station, scene, new Vector3f(at), 16.0F) == null
               || !taker(station, scene, new Vector3f(at), 16.0F).node().definition().dropZone().isPresent()
         )) {
         List<NodeInstance> slots = new ArrayList<>();

         for (NodeInstance node : scene.nodes()) {
            if (node.definition().slot().isPresent()
               && node.placed() == null
               && node.isEnabled()
               && node.collider() != null
               && HandItems.mayTake(station, node, prop.stack)) {
               slots.add(node);
            }
         }

         slots.sort(Comparator.comparingDouble(nodex -> middleOf(nodex).distanceSquared(at)));

         for (NodeInstance node : slots) {
            if (HandItems.lay(station, node, player, prop.slot, prop.stack.getCount()) > 0) {
               return true;
            }
         }

         prop.refusedOnBlock = true;
         return false;
      } else {
         return false;
      }
   }

   private static Vector3f middleOf(NodeInstance node) {
      Box box = node.collider();
      return node.matrix().transformPosition(new Vector3f(box.from()).add(box.to()).mul(0.5F));
   }

   private static boolean fallsIn(ClientStation station, Vec3 point) {
      SceneInstance scene = station.scene();
      if (scene == null) {
         return false;
      }

      Vector3f at = stationPoint(station, point);
      HandProps.Taker taker = taker(station, scene, at, 16.0F);
      return taker != null && taker.node().definition().dropZone().isPresent() && at.y > taker.floor() + 1.5F;
   }

   private static HandProps.Taker taker(ClientStation station, SceneInstance scene, Vector3f at, float above) {
      Vector3f local = new Vector3f();
      Matrix4f toNode = new Matrix4f();

      for (NodeInstance node : scene.nodes()) {
         Box box = node.collider();
         if (box != null && node.isEnabled() && takesItems(station, node)) {
            node.matrix().invert(toNode).transformPosition(at, local);
            if (!(local.x < box.from().x())
               && !(local.x > box.to().x())
               && !(local.y < box.from().y() - 0.05F)
               && !(local.y > box.to().y() + above)
               && !(local.z < box.from().z())
               && !(local.z > box.to().z())) {
               float floor = node.matrix().transformPosition(new Vector3f(local.x, box.from().y(), local.z)).y;

               for (NodeInstance tank : scene.nodes()) {
                  if (tank.liquid() != null && !tank.definition().tank().isEmpty() && tank.isVisible() && !(tank.liquid().fraction() <= 0.01F)) {
                     Box inner = tank.definition().tank().get().inner();
                     tank.matrix().invert(toNode).transformPosition(at, local);
                     if (local.x >= inner.from().x() && local.x <= inner.to().x() && local.z >= inner.from().z() && local.z <= inner.to().z()) {
                        float surface = inner.from().y() + (inner.to().y() - inner.from().y()) * tank.liquid().fraction();
                        floor = Math.max(floor, tank.matrix().transformPosition(new Vector3f(local.x, surface, local.z)).y);
                     }
                  }
               }

               return new HandProps.Taker(node, floor);
            }
         }
      }

      return null;
   }

   private static boolean takesItems(ClientStation station, NodeInstance node) {
      return node.placed() == null && (node.definition().dropZone().isPresent() || node.definition().slot().isPresent());
   }

   public static void render(PoseStack poseStack, SceneBuffers buffers, Vec3 camera, float partialTick) {
      if (Hands.isActive()) {
         HandBelt.render(poseStack, buffers, camera, partialTick);
      }

      if (!PROPS.isEmpty() && level != null) {
         Minecraft minecraft = Minecraft.getInstance();
         long now = System.nanoTime();

         for (HandProps.Prop prop : PROPS) {
            if (prop.holder == null || now >= HIDDEN_UNTIL[prop.holder.ordinal()]) {
               float inside = prop.insideBefore + (prop.inside - prop.insideBefore) * partialTick;
               Vec3 at = prop.holder != null ? heldNow(prop, inside) : prop.before.lerp(prop.position, partialTick);
               int light = LightCoordsUtil.getLightCoords(level, BlockPos.containing(at));
               poseStack.pushPose();
               poseStack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
               poseStack.mulPose(prop.turn);
               HandPlace.Look look = prop.look;
               if (look != null && inside >= 0.5F) {
                  light = SceneRenderer.stationLight(level, look.station().pos());
               }

               float size = handScale(prop.stack);
               if (look != null && !(inside <= 0.0F)) {
                  Vector3f shift = new Vector3f(handShape(prop.stack).center()).mul(size * (1.0F - Math.min(1.0F, inside)));
                  poseStack.translate(shift.x, shift.y, shift.z);
                  float drawn = drawnSize(prop, inside) / Math.max(1.0E-4F, look.shape().longest());
                  poseStack.scale(drawn, drawn, drawn);
                  look.shape().draw(prop.stack, poseStack, buffers, light, level, 0);
               } else {
                  poseStack.scale(size, size, size);
                  SceneDraw.item(prop.stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, poseStack, buffers, level, 0);
               }

               poseStack.popPose();
               if (prop.stack.getCount() > 1) {
                  count(poseStack, buffers, minecraft, at.subtract(camera), Integer.toString(prop.stack.getCount()));
               }
            }
         }
      }
   }

   private static void count(PoseStack poseStack, SceneBuffers buffers, Minecraft minecraft, Vec3 at, String text) {
      Font font = minecraft.font;
      poseStack.pushPose();
      poseStack.translate(at.x, at.y + 0.2, at.z);
      poseStack.mulPose(minecraft.gameRenderer.mainCamera().rotation());
      poseStack.scale(0.009F, -0.009F, 0.009F);
      SceneText.drawInBatch(Component.literal(text), -font.width(text) / 2.0F, -9, -1, true, poseStack.last().pose(), buffers, DisplayMode.NORMAL, 0, 15728880);
      poseStack.popPose();
   }

   private static Vec3 heldNow(HandProps.Prop prop, float inside) {
      HandPose pose = Hands.pose(prop.holder);
      return pose == null ? prop.position : inFist(prop, pose, inside);
   }

   private static final class Expected {
      final ItemStack stack;
      final ItemStack[] before;
      int within = 40;

      Expected(ItemStack stack, ItemStack[] before) {
         this.stack = stack;
         this.before = before;
      }
   }

   private static final class Prop {
      ItemStack stack;
      int slot;
      Vec3 position;
      Vec3 before;
      Vec3 velocity = Vec3.ZERO;
      final Quaternionf turn = new Quaternionf();
      final Quaternionf inHand = new Quaternionf(HandProps.IN_FIST);
      final Vector3f offHand = new Vector3f();
      float offSize;
      float wanted = 1.0F;
      HandPlace.Look look;
      float inside;
      float insideBefore;
      final Vector3f spinAxis = new Vector3f(1.0F, 0.0F, 0.0F);
      float spin;
      InteractionHand holder;
      boolean lies;
      boolean atSource = true;
      int atSourceFor;
      int moreIn = 4;
      NodeInstance into;
      double intoFloor;
      NodeInstance refusedBy;
      boolean dipped;
      NodeInstance sownAt;
      boolean sowReady;
      NodeInstance sowingOver;
      int sowingFor;
      boolean tipped;
      NodeInstance takenFrom;
      boolean refusedOnBlock;
      ItemStack[] dippedWith;
      int givenWithin;
      InteractionHand pulledTo;
      Vec3 pullFrom;
      int pullTick;
      BlockPos waitsAt;
      int waitsFor;
      String waitNode;
      BlockPos waitedAt;

      Prop(ItemStack stack, int slot, Vec3 position, InteractionHand holder) {
         this.stack = stack;
         this.slot = slot;
         this.position = position;
         this.before = position;
         this.holder = holder;
      }
   }

   private record Taker(NodeInstance node, float floor) {
   }
}
