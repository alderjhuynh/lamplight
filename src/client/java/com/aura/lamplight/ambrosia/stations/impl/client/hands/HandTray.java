package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.book.SceneText;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.vr.VrSupport;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class HandTray {
   private static final int COLUMNS = 9;
   private static final int ROWS = 4;
   private static final double STEP = 0.1;
   private static final float SIZE = 0.078F;
   private static final float SIZE_AT = 0.095F;
   private static final double AT_WITHIN = 0.08;
   private static final double REACH = 0.3;
   private static final double BEHIND = 0.1;
   private static final double TURN_BEYOND = Math.toRadians(25.0);
   private static final double TURN_AFTER = 0.4;
   private static final double TURN_AT_ONCE = Math.toRadians(60.0);
   private static final double TURN_DOWN = Math.toRadians(75.0);
   private static final double TURN_DONE = Math.toRadians(3.0);
   private static final double LOOK_EASE = 0.15;
   private static final double TURN_EASE = 0.25;
   private static final double LOOKS_DOWN = 0.87;
   private static final double FLOOR_SAME = 0.06;
   private static final int FLOOR_TICKS = 5;
   private static final double HEIGHT_EASE = 0.3;
   private static final double STANDS_TALLER = 0.03;
   private static final double LEVEL_LOOK = 0.35;
   private static final double NECK = 0.2;
   private static final double LEAN_AT = 0.7;
   private static final double STEP_ASIDE = 0.05;
   private static final double STEP_HELD = 0.45;
   private static final double SETTLED = 0.01;
   private static final double BODY_EASE = 0.1;
   private static final double LAG = 0.3;
   private static final double EASE = 0.12;
   private static final double[] ASIDE = new double[]{Math.toRadians(50.0), Math.toRadians(75.0)};
   private static final int ASIDE_EVERY = 10;
   private static final int ASIDE_ASKED = 2;
   private static final double BACK_MARGIN = 0.08;
   private static final double HIDES_BEYOND = 0.04;
   private static final float PLATE = 0.044F;
   private static final float PLATE_BEHIND = 0.03F;
   private static final int PLATE_COLOR = 1611665424;
   private static final int PLATE_AT_COLOR = -1325400065;
   private static final float COUNT_PIXEL = 0.05F;
   private static final float COUNT_BEFORE = 0.3F;
   private static final double HANDLE_OUT = 0.075;
   private static final float HANDLE_HALF = 0.011F;
   private static final double HANDLE_WITHIN = 0.05;
   private static final int HANDLE_COLOR = -1595351872;
   private static final int HANDLE_AT_COLOR = -251658241;
   private static InteractionHand moving;
   private static Vec3 movingOffset = Vec3.ZERO;
   private static double movedTurn;
   private static double movedAhead;
   private static final boolean[] AT_HANDLE = new boolean[2];
   private static ClientStation shownFor;
   private static boolean lowered;
   private static double scale = 1.0;
   private static final double WRIST_SCALE = 0.45;
   private static final double WRIST_SHOWN = 0.6;
   private static final double WRIST_LOWERED = 0.35;
   private static final double WRIST_ABOVE = 0.04;
   private static Vec3 middle = Vec3.ZERO;
   private static Vec3 across = new Vec3(1.0, 0.0, 0.0);
   private static Vec3 up = new Vec3(0.0, 1.0, 0.0);
   private static Vec3 out = new Vec3(0.0, 0.0, 1.0);
   static int aimed = -1;
   private static final Quaternionf FACING = new Quaternionf();
   private static int selectedBefore = -1;
   private static final int[] AT = new int[]{-1, -1};
   private static int cursorFullFor;
   private static boolean placed;
   private static double heading;
   private static double headingWanted;
   private static boolean turning;
   private static double offFor;
   private static double look;
   private static Vec3 base = Vec3.ZERO;
   private static boolean stepping;
   private static double feet;
   private static double floorSeen;
   private static int floorSeenFor;
   private static double height;
   private static double standing = 1.62;
   private static double worldScale = 1.0;
   private static boolean reportPending;
   private static double swing;
   private static double swingWanted;
   private static int asideIn;
   private static int hidingFor;
   private static int clearFor;
   private static long lastFrame;

   private HandTray() {
   }

   public static boolean isShown() {
      return !isHidden();
   }

   private static boolean isHidden() {
      return shownFor == null || lowered;
   }

   public static boolean isAtStack(InteractionHand hand) {
      return AT[hand.ordinal()] >= 0;
   }

   public static void tick() {
      LocalPlayer player = Minecraft.getInstance().player;
      ClientStation station = HandsSession.station();
      boolean paused = Hands.isPaused();
      if (player != null && station != null && !paused) {
         shownFor = station;
         if (HandsConfig.wristBoard()) {
            placed = false;
            wrist(player);
         } else {
            if (scale != 1.0) {
               scale = 1.0;
               lowered = false;
            }

            if (!placed) {
               follow(player, 1.0F);
            }

            measure(player);
            if (!HandsConfig.boardAside()) {
               swingWanted = 0.0;
            } else if (--asideIn <= 0) {
               asideIn = 10;
               swingAside(player, station);
            }
         }

         emptyHand(player, station);
         cursorFullFor = !player.containerMenu.getCarried().isEmpty() && HandsSession.isAt(station) ? cursorFullFor + 1 : 0;
         if (cursorFullFor >= 3) {
            HandItems.emptyCursor(station, player);
            cursorFullFor = 0;
         }

         if (moving != null && (Hands.pose(moving) == null || !Hands.isClosed(moving))) {
            Hands.feel(moving, HandFeel.THUD, 0.5F);
            moving = null;
            HandsConfig.saveBoard((height - feet) / standing, movedAhead, Math.toDegrees(movedTurn));
         }

         for (InteractionHand hand : InteractionHand.values()) {
            HandPose pose = Hands.pose(hand);
            boolean handle = pose != null && moving == null && !HandProps.holds(hand) && !HandsSession.isBusy(hand) && atHandle(pose.position());
            if (handle && !AT_HANDLE[hand.ordinal()]) {
               Hands.feel(hand, HandFeel.TICK);
            }

            AT_HANDLE[hand.ordinal()] = handle;
            int at = pose != null && !handle && !HandProps.holds(hand) && !HandsSession.isBusy(hand) ? slotAt(player, pose.position()) : -1;
            if (at != AT[hand.ordinal()] && at >= 0) {
               Hands.feel(hand, HandFeel.TICK);
            }

            AT[hand.ordinal()] = at;
         }
      } else {
         if (shownFor != null) {
            shownFor = null;
            giveBackSelected(player);
         }

         if (!paused) {
            placed = false;
         }

         AT[0] = AT[1] = -1;
         AT_HANDLE[0] = AT_HANDLE[1] = false;
         moving = null;
         cursorFullFor = 0;
      }
   }

   private static VrSupport.Head head(LocalPlayer player, float partialTick) {
      VrSupport.Head head = VrSupport.head();
      return head != null
         ? head
         : new VrSupport.Head(player.getEyePosition(partialTick), player.getViewVector(partialTick), player.getUpVector(partialTick), 0.0);
   }

   private static double yawOf(VrSupport.Head head) {
      Vec3 right = head.forward().cross(head.up());
      double x = right.z;
      double z = -right.x;
      return x * x + z * z < 1.0E-6 ? Math.atan2(-head.forward().x, head.forward().z) : Math.atan2(-x, z);
   }

   private static double wrap(double angle) {
      return Math.atan2(Math.sin(angle), Math.cos(angle));
   }

   private static boolean isHeld() {
      return moving != null || AT[0] >= 0 || AT[1] >= 0 || HandProps.holds(InteractionHand.MAIN_HAND) || HandProps.holds(InteractionHand.OFF_HAND);
   }

   @SuppressWarnings("unused")
   private static void follow(LocalPlayer player, float partialTick) {
      VrSupport.Head head = head(player, partialTick);
      worldScale = VrSupport.worldScale();
      Vec3 eye = head.position();
      double now = yawOf(head) - head.turn();
      long time = System.nanoTime();
      if (!placed) {
         placed = true;
         look = now;
         headingWanted = now;
         heading = now;
         base = body(head);
         feet = floorSeen = floorUnder(player, base);
         floorSeenFor = 0;
         turning = false;
         stepping = false;
         offFor = 0.0;
         standing = Math.max(0.5 * worldScale, head.position().y - feet);
         height = heightWanted();
         swingWanted = 0.0;
         swing = 0.0;
         asideIn = 0;
         clearFor = 0;
         hidingFor = 0;
         lastFrame = time;
         hangAtBody(head);
         reportPending = true;
      } else {
         double seconds = Math.min(0.1, (time - lastFrame) / 1.0E9);
         lastFrame = time;
         if (seconds <= 0.0) {
            hangAtBody(head);
         } else {
            look = look + wrap(now - look) * (1.0 - Math.exp(-seconds / 0.15));
            double share = 1.0 - Math.exp(-seconds / 0.12);
            boolean held = isHeld();
            double off = wrap(look - heading);
            if (held) {
               turning = false;
               headingWanted = heading;
               offFor = 0.0;
            } else if (turning) {
               headingWanted = look;
               turning = Math.abs(off) > TURN_DONE;
            } else {
               boolean down = head.forward().y < -0.87;
               double aside = HandsConfig.boardTurn();
               boolean atBoard = Math.abs(aside) > TURN_BEYOND && Math.abs(wrap(off - aside)) < TURN_BEYOND;
               offFor = !atBoard && Math.abs(off) > (down ? TURN_DOWN : TURN_BEYOND) ? offFor + seconds : 0.0;
               if (offFor >= 0.4 || !down && !atBoard && Math.abs(off) > TURN_AT_ONCE) {
                  turning = true;
                  offFor = 0.0;
                  headingWanted = look;
                  swingWanted = 0.0;
                  clearFor = 0;
                  hidingFor = 0;
               }
            }

            heading = heading + wrap(headingWanted - heading) * (1.0 - Math.exp(-seconds / 0.25));
            Vec3 body = body(head);
            double along = Math.hypot(body.x - base.x, body.z - base.z);
            if (!stepping && along > (held ? 0.45 : 0.05) * worldScale) {
               stepping = true;
            }

            if (stepping) {
               double follows = 1.0 - Math.exp(-seconds / 0.1);
               base = new Vec3(base.x + (body.x - base.x) * follows, base.y, base.z + (body.z - base.z) * follows);
               Vec3 behind = new Vec3(base.x - body.x, 0.0, base.z - body.z);
               if (behind.length() > 0.3 * worldScale) {
                  behind = behind.normalize().scale(0.3 * worldScale);
                  base = new Vec3(body.x + behind.x, base.y, body.z + behind.z);
               }

               stepping = behind.length() > 0.01 * worldScale && (!held || !(along < 0.45 * worldScale));
            }

            swing = swing + (swingWanted - swing) * share;
            if (moving != null) {
               moveByHandle(head);
            } else {
               height = height + (heightWanted() - height) * (1.0 - Math.exp(-seconds / 0.3));
               hangAtBody(head);
            }
         }
      }
   }

   private static Vec3 body(VrSupport.Head head) {
      Vec3 eye = head.position();
      double yaw = yawOf(head);
      double lean = 0.2 * worldScale * (Math.max(0.0, -head.forward().y) - 0.7);
      return new Vec3(eye.x + Math.sin(yaw) * lean, eye.y, eye.z - Math.cos(yaw) * lean);
   }

   private static double heightWanted() {
      return feet + standing * HandsConfig.boardLevel();
   }

   private static void measure(LocalPlayer player) {
      VrSupport.Head head = head(player, 1.0F);
      Vec3 eye = head.position();
      double floor = Math.min(floorUnder(player, new Vec3(base.x, eye.y, base.z)), floorUnder(player, eye));
      if (Math.abs(floor - floorSeen) > 0.06) {
         floorSeen = floor;
         floorSeenFor = 0;
      } else if (++floorSeenFor >= 5 && Math.abs(floorSeen - feet) > 0.06) {
         feet = floorSeen;
      }

      double over = eye.y - feet;
      if (Math.abs(head.forward().y) < 0.35 && over > standing + 0.03 * worldScale && over < 2.4 * worldScale) {
         standing = over;
      }
   }

   private static double floorUnder(LocalPlayer player, Vec3 eye) {
      double far = 3.0 * worldScale;
      BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.subtract(0.0, far, 0.0), Block.COLLIDER, Fluid.NONE, player));
      return hit.getType() == Type.BLOCK ? hit.getLocation().y : eye.y - 1.62 * worldScale;
   }

   private static void hangAtBody(VrSupport.Head head) {
      set(bodyBoard(base, heading + head.turn() + swing + HandsConfig.boardTurn(), HandsConfig.boardAhead()));
   }

   private static void moveByHandle(VrSupport.Head head) {
      HandPose pose = Hands.pose(moving);
      if (pose != null) {
         Vec3 wanted = pose.position().add(movingOffset);
         double dx = wanted.x - base.x;
         double dz = wanted.z - base.z;
         double straight = heading + head.turn() + swing;
         movedTurn = Math.max(-Math.toRadians(150.0), Math.min(Math.toRadians(150.0), wrap(Math.atan2(-dx, dz) - straight)));
         movedAhead = Math.max(0.2, Math.min(0.7, Math.hypot(dx, dz) / worldScale));
         height = Math.max(feet + standing * 0.3, Math.min(feet + standing * 0.9, wanted.y));
         set(bodyBoard(base, straight + movedTurn, movedAhead));
      }
   }

   public static boolean isAtHandle(InteractionHand hand) {
      HandPose pose = Hands.pose(hand);
      return moving == null && pose != null && !HandProps.holds(hand) && atHandle(pose.position());
   }

   static boolean grabHandle(InteractionHand hand, HandPose pose) {
      if (!isAtHandle(hand)) {
         return false;
      }

      moving = hand;
      movingOffset = middle.subtract(pose.position());
      movedTurn = HandsConfig.boardTurn();
      movedAhead = HandsConfig.boardAhead();
      return true;
   }

   private static boolean atHandle(Vec3 point) {
      if (!isHidden() && !HandsConfig.wristBoard() && placed) {
         Vec3 from = point.subtract(middle);
         double before = from.dot(out);
         return Math.abs(from.dot(across) - handleAcross()) < 0.05 && Math.abs(from.dot(up)) < 4.0 * step() / 2.0 + 0.03 && before > -0.1 && before < 0.3;
      } else {
         return false;
      }
   }

   private static double handleAcross() {
      return 9.0 * step() / 2.0 + 0.075 * scale;
   }

   private static Vec3[] bodyBoard(Vec3 from, double yaw, double aheadMetres) {
      Vec3 ahead = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
      Vec3 at = new Vec3(from.x, height, from.z).add(ahead.scale(aheadMetres * worldScale));
      double tilt = HandsConfig.boardTilt();
      Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
      Vec3 rows = new Vec3(0.0, Math.cos(tilt), 0.0).add(ahead.scale(Math.sin(tilt)));
      return new Vec3[]{at, right, rows, right.cross(rows)};
   }

   private static void set(Vec3[] board) {
      middle = board[0];
      across = board[1];
      up = board[2];
      out = board[3];
      FACING.setFromNormalized(
         new Matrix3f((float)across.x, (float)across.y, (float)across.z, (float)up.x, (float)up.y, (float)up.z, (float)out.x, (float)out.y, (float)out.z)
      );
   }

   private static void swingAside(LocalPlayer player, ClientStation station) {
      if (placed && !turning && !stepping && !isHeld() && HandsSession.isAt(station)) {
         VrSupport.Head head = head(player, 1.0F);
         Vec3 eye = head.position();
         double yaw = headingWanted + head.turn() + HandsConfig.boardTurn();
         if (!hides(eye, station, bodyBoard(base, yaw, HandsConfig.boardAhead()), swingWanted == 0.0 ? 0.0 : 0.08)) {
            hidingFor = 0;
            if (++clearFor >= 2) {
               swingWanted = 0.0;
            }
         } else {
            clearFor = 0;
            if (swingWanted != 0.0) {
               if (hides(eye, station, bodyBoard(base, yaw + swingWanted, HandsConfig.boardAhead()), 0.0) && Math.abs(swingWanted) < ASIDE[ASIDE.length - 1]) {
                  swingWanted = Math.signum(swingWanted) * ASIDE[ASIDE.length - 1];
               }
            } else if (++hidingFor >= 2) {
               hidingFor = 0;
               Vec3 block = Vec3.atCenterOf(station.pos());
               double right = (block.x - eye.x) * Math.cos(yaw) * -1.0 + (block.z - eye.z) * -Math.sin(yaw);
               double away = right > 0.0 ? -1.0 : 1.0;

               for (double side : new double[]{away, -away}) {
                  for (double angle : ASIDE) {
                     if (!hides(eye, station, bodyBoard(base, yaw + side * angle, HandsConfig.boardAhead()), 0.0)) {
                        swingWanted = side * angle;
                        return;
                     }
                  }
               }

               swingWanted = away * ASIDE[ASIDE.length - 1];
            }
         }
      }
   }

   private static void wrist(LocalPlayer player) {
      scale = 0.45;
      HandPose pose = Hands.pose(InteractionHand.OFF_HAND);
      if (pose == null) {
         lowered = true;
      } else {
         Vec3 eye = player.getEyePosition();
         Vec3 at = pose.position();
         Vector3f palm = new Quaternionf(pose.rotation()).transform(new Vector3f(1.0F, 0.0F, 0.0F));
         Vec3 toEye = eye.subtract(at).normalize();
         double facing = palm.x * toEye.x + palm.y * toEye.y + palm.z * toEye.z;
         if (lowered && facing > 0.6) {
            lowered = false;
         } else if (!lowered && facing < 0.35 && AT[0] < 0 && AT[1] < 0) {
            lowered = true;
         }

         if (!lowered) {
            hangFacing(at.add(0.0, 4.0 * step() / 2.0 + 0.04, 0.0), eye);
         }
      }
   }

   private static void hangFacing(Vec3 at, Vec3 eye) {
      Vec3 ahead = at.subtract(eye);
      if (!(ahead.lengthSqr() < 1.0E-6)) {
         ahead = ahead.normalize();
         Vec3 level = new Vec3(-ahead.z, 0.0, ahead.x);
         Vec3 right = level.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : level.normalize();
         Vec3 face = ahead.scale(-1.0);
         set(new Vec3[]{at, right, face.cross(right), face});
      }
   }

   private static double step() {
      return 0.1 * scale;
   }

   private static void emptyHand(LocalPlayer player, ClientStation station) {
      Inventory inventory = player.getInventory();
      if (!inventory.getSelectedItem().isEmpty()) {
         for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (inventory.getItem(slot).isEmpty() && slot != station.lockedSlot()) {
               if (selectedBefore < 0) {
                  selectedBefore = inventory.getSelectedSlot();
               }

               inventory.setSelectedSlot(slot);
               return;
            }
         }
      }
   }

   private static void giveBackSelected(LocalPlayer player) {
      if (player != null && selectedBefore >= 0 && player.getInventory().getSelectedItem().isEmpty()) {
         player.getInventory().setSelectedSlot(selectedBefore);
      }

      selectedBefore = -1;
   }

   static Vec3 placeOf(int slot) {
      int column = slot % 9;
      int row = slot < 9 ? 0 : 4 - slot / 9;
      return middle.add(across.scale((column - 4.0) * step())).add(up.scale((row - 1.5) * step()));
   }

   private static boolean hides(Vec3 eye, ClientStation station, Vec3[] board, double margin) {
      SceneInstance scene = station.scene();
      if (scene == null) {
         return false;
      }

      for (NodeInstance node : scene.nodes()) {
         Box box = node.collider();
         NodeDefinition definition = node.definition();
         if (box != null
            && node.isEnabled()
            && !node.isPointedAt()
            && (!definition.slot().isEmpty() || !definition.dropZone().isEmpty() || !definition.control().isEmpty() || !definition.grabbable().isEmpty())) {
            Vector3f middleOf = node.matrix().transformPosition(new Vector3f(box.from()).add(box.to()).mul(0.5F));
            if (crosses(eye, station.toWorld(middleOf.x, middleOf.y, middleOf.z), board, margin)) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean crosses(Vec3 from, Vec3 to, Vec3[] board, double margin) {
      Vec3 way = to.subtract(from);
      double towards = way.dot(board[3]);
      if (Math.abs(towards) < 1.0E-6) {
         return false;
      } else {
         double t = board[0].subtract(from).dot(board[3]) / towards;
         if (!(t <= 0.0) && !(t >= 1.0)) {
            Vec3 on = from.add(way.scale(t)).subtract(board[0]);
            return Math.abs(on.dot(board[1])) <= 9.0 * step() / 2.0 + 0.04 + margin && Math.abs(on.dot(board[2])) <= 4.0 * step() / 2.0 + 0.04 + margin;
         } else {
            return false;
         }
      }
   }

   static int cellAt(Vec3 point) {
      if (!isHidden() && !(point.distanceToSqr(middle) > 1.0)) {
         double before = point.subtract(middle).dot(out);
         if (!(before < -0.1) && !(before > 0.3)) {
            int best = -1;
            double bestDistance = step() * 0.75;

            for (int slot = 0; slot < 36; slot++) {
               double distance = slot == shownFor.lockedSlot() ? Double.MAX_VALUE : along(slot, point);
               if (distance <= bestDistance) {
                  best = slot;
                  bestDistance = distance;
               }
            }

            return best;
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   static int slotAt(LocalPlayer player, Vec3 point) {
      if (!isHidden() && !(point.distanceToSqr(middle) > 1.0)) {
         double before = point.subtract(middle).dot(out);
         if (!(before < -0.1) && !(before > 0.3)) {
            int best = -1;
            double bestDistance = 0.08 * scale;

            for (int slot = 0; slot < 36; slot++) {
               ItemStack stack = player.getInventory().getItem(slot);
               double distance = !stack.isEmpty() && slot != shownFor.lockedSlot() ? along(slot, point) : Double.MAX_VALUE;
               if (distance <= bestDistance && HandProps.out(slot) < stack.getCount()) {
                  best = slot;
                  bestDistance = distance;
               }
            }

            return best;
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   private static double along(int slot, Vec3 point) {
      Vec3 from = point.subtract(placeOf(slot));
      return Math.hypot(from.dot(across), from.dot(up));
   }

   static Vec3 meets(Vec3 origin, Vec3 direction) {
      if (isHidden()) {
         return null;
      }

      double towards = direction.dot(out);
      if (Math.abs(towards) < 1.0E-6) {
         return null;
      }

      double t = middle.subtract(origin).dot(out) / towards;
      return t <= 0.0 ? null : origin.add(direction.scale(t));
   }

   static boolean isNear(int slot, Vec3 point) {
      double before = point.subtract(middle).dot(out);
      return !isHidden() && before >= -0.1 && before <= 0.3 && along(slot, point) <= 0.08 * scale * 1.5;
   }

   static boolean isAt(Vec3 point) {
      if (isHidden()) {
         return false;
      }

      Vec3 from = point.subtract(middle);
      return Math.abs(from.dot(across)) < 9.0 * step() / 2.0 + 0.05
         && Math.abs(from.dot(up)) < 4.0 * step() / 2.0 + 0.05
         && from.dot(out) > -0.12
         && from.dot(out) < 0.3;
   }

   public static void render(PoseStack poseStack, SceneBuffers buffers, Vec3 camera) {
      Minecraft minecraft = Minecraft.getInstance();
      LocalPlayer player = minecraft.player;
      if (shownFor != null && player != null) {
         if (HandsConfig.wristBoard()) {
            wrist(player);
         } else if (placed) {
            follow(player, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true));
         }
      }

      if (!isHidden() && player != null && minecraft.level != null) {
         if (reportPending && !HandsConfig.wristBoard()) {
            reportPending = false;
            VrSupport.Head head = VrSupport.head();
            StationsMod.LOGGER
               .info(
                  String.format(
                     Locale.ROOT,
                     "[hands] board hung: floor %.2f, eyes over it %.2f, entity feet %.2f%s, entity eyes %.2f, headset %s, turn %.1f, drawn from camera %.2f %.2f %.2f, board middle %.2f %.2f %.2f, world scale %.2f",
                     feet,
                     standing,
                     player.getY(),
                     player.onGround() ? " on ground" : "",
                     player.getEyeY(),
                     head == null ? "none" : String.format(Locale.ROOT, "%.2f %.2f %.2f", head.position().x, head.position().y, head.position().z),
                     head == null ? 0.0 : Math.toDegrees(head.turn()),
                     camera.x,
                     camera.y,
                     camera.z,
                     middle.x,
                     middle.y,
                     middle.z,
                     VrSupport.worldScale()
                  )
               );
         }

         if (!HandsConfig.wristBoard()) {
            poseStack.pushPose();
            poseStack.translate(middle.x - camera.x, middle.y - camera.y, middle.z - camera.z);
            poseStack.mulPose(FACING);
            bar(
               buffers.getBuffer(RenderTypes.debugQuads()),
               poseStack.last().pose(),
               (float)handleAcross(),
               (float)(4.0 * step() / 2.0),
               -0.03F,
               moving == null && !AT_HANDLE[0] && !AT_HANDLE[1] ? -1595351872 : -251658241
            );
            poseStack.popPose();
         }

         VertexConsumer plates = buffers.getBuffer(RenderTypes.debugQuads());

         for (int slot = 0; slot < 36; slot++) {
            Vec3 at = placeOf(slot);
            poseStack.pushPose();
            poseStack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            poseStack.mulPose(FACING);
            plate(plates, poseStack.last().pose(), 0.044F * (float)scale, -0.03F, slot != AT[0] && slot != AT[1] && slot != aimed ? 1611665424 : -1325400065);
            poseStack.popPose();
         }

         for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            int left = stack.getCount() - HandProps.out(slot);
            if (!stack.isEmpty() && left > 0) {
               Vec3 at = placeOf(slot);
               float size = slot != AT[0] && slot != AT[1] && slot != aimed ? 0.078F * (float)scale : 0.095F * (float)scale;
               poseStack.pushPose();
               poseStack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
               poseStack.mulPose(FACING);
               poseStack.scale(size, size, size);
               SceneDraw.item(
                  stack,
                  ItemDisplayContext.FIXED,
                  LightCoordsUtil.getLightCoords(minecraft.level, BlockPos.containing(at)),
                  OverlayTexture.NO_OVERLAY,
                  poseStack,
                  buffers,
                  minecraft.level,
                  0
               );
               if (left > 1) {
                  count(poseStack, buffers, minecraft.font, Integer.toString(left));
               }

               poseStack.popPose();
            }
         }
      }
   }

   private static void plate(VertexConsumer buffer, Matrix4f pose, float half, float z, int color) {
      for (int side = 0; side < 2; side++) {
         float x = side == 0 ? half : -half;
         buffer.addVertex(pose, -x, -half, z).setColor(color);
         buffer.addVertex(pose, x, -half, z).setColor(color);
         buffer.addVertex(pose, x, half, z).setColor(color);
         buffer.addVertex(pose, -x, half, z).setColor(color);
      }
   }

   private static void bar(VertexConsumer buffer, Matrix4f pose, float x, float half, float z, int color) {
      for (int side = 0; side < 2; side++) {
         float a = side == 0 ? x - 0.011F : x + 0.011F;
         float b = side == 0 ? x + 0.011F : x - 0.011F;
         buffer.addVertex(pose, a, -half, z).setColor(color);
         buffer.addVertex(pose, b, -half, z).setColor(color);
         buffer.addVertex(pose, b, half, z).setColor(color);
         buffer.addVertex(pose, a, half, z).setColor(color);
      }
   }

   public static Vec3 handle() {
      return middle.add(across.scale(handleAcross()));
   }

   private static void count(PoseStack poseStack, SceneBuffers buffers, Font font, String text) {
      poseStack.pushPose();
      poseStack.translate(0.55F - font.width(text) * 0.05F, -0.5F + 9.0F * 0.05F, 0.3F);
      poseStack.scale(0.05F, -0.05F, 0.05F);
      SceneText.drawInBatch(Component.literal(text), 0.0F, 0.0F, -1, true, poseStack.last().pose(), buffers, DisplayMode.NORMAL, 0, 15728880);
      poseStack.popPose();
   }

   public static Vec3 cell(int slot) {
      return placeOf(slot);
   }

   public static String describe() {
      LocalPlayer player = Minecraft.getInstance().player;
      Vec3 eye = player == null ? middle : player.getEyePosition();
      return isHidden()
         ? "tray none"
         : String.format(
            Locale.ROOT,
            "tray at %.2f %.2f %.2f (from eyes: %.2f along, %.2f down) heading %.0f swing %.0f%s slot0 %s slot9 %s selectedBefore=%d",
            middle.x,
            middle.y,
            middle.z,
            Math.hypot(middle.x - eye.x, middle.z - eye.z),
            eye.y - middle.y,
            Math.toDegrees(heading),
            Math.toDegrees(swing),
            turning ? " turning" : "",
            placeOf(0),
            placeOf(9),
            selectedBefore
         );
   }
}
