package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStations;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Hands {
   private static final boolean ENABLED = !"false".equalsIgnoreCase(System.getProperty("ambrosia.stations.hands"));
   private static final float BEHIND = 2.0F;
   private static final float AHEAD = 3.0F;
   private static final double NEAR = 2.5;
   private static final int MOST_NODES = 8;
   private static HandSource source;
   private static final boolean[] CLOSED = new boolean[InteractionHand.values().length];
   private static final NodeInstance[] AT = new NodeInstance[InteractionHand.values().length];
   private static final long[][] FELT_AT = new long[InteractionHand.values().length][HandFeel.values().length];
   private static final float PLAIN_TICK = 0.6F;
   private static final float POINT_REACH = 32.0F;
   public static final float PRESS_REACH = 3.5F;

   private Hands() {
   }

   public static void install(HandSource value) {
      if (source == null) {
         source = value;
      }
   }

   public static boolean isEnabled() {
      return ENABLED;
   }

   public static void tick() {
      boolean on = isActive() && !FocusController.get().isActive();

      for (InteractionHand hand : InteractionHand.values()) {
         HandWarmth.tick(Minecraft.getInstance().level, hand, isActive() ? source.pose(hand) : null);
         Hands.Touch touch = on ? touch(hand) : null;
         NodeInstance node = touch == null ? null : touch.node();
         NodeInstance before = AT[hand.ordinal()];
         if (node != before) {
            AT[hand.ordinal()] = node;
            if (before != null && before != AT[other(hand).ordinal()]) {
               before.setHovered(false);
            }

            if (node != null) {
               node.setHovered(true);
               NodeDefinition definition = node.definition();
               boolean worked = isWorked(node) || definition.slot().isPresent() || definition.dropZone().isPresent();
               feel(hand, HandFeel.TICK, worked ? 1.0F : 0.6F);
            }
         }
      }
   }

   public static NodeInstance at(InteractionHand hand) {
      return AT[hand.ordinal()];
   }

   private static InteractionHand other(InteractionHand hand) {
      return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
   }

   public static boolean isTracking() {
      return source != null && source.isTracking();
   }

   public static boolean isVr() {
      return source != null && source.isVr();
   }

   public static boolean isActive() {
      return ENABLED && source != null && source.isTracking();
   }

   public static boolean isPaused() {
      return Minecraft.getInstance().gui.screen() != null;
   }

   public static HandPose pose(InteractionHand hand) {
      return isActive() && !isPaused() ? source.pose(hand) : null;
   }

   public static void pulse(InteractionHand hand, float seconds, float strength) {
      if (isActive()) {
         source.pulse(hand, seconds, strength);
      }
   }

   public static void feel(InteractionHand hand, HandFeel feel) {
      feel(hand, feel, 1.0F);
   }

   public static void feel(InteractionHand hand, HandFeel feel, float share) {
      if (isActive() && hand != null && !(share <= 0.0F)) {
         long now = Util.getMillis();
         long[] felt = FELT_AT[hand.ordinal()];
         if (now - felt[feel.ordinal()] >= (long)(feel.seconds() * 1000.0F)) {
            felt[feel.ordinal()] = now;
            source.feel(hand, feel, Math.min(1.0F, share));
         }
      }
   }

   public static void setClosed(InteractionHand hand, boolean closed) {
      CLOSED[hand.ordinal()] = closed;
   }

   public static boolean isClosed(InteractionHand hand) {
      return CLOSED[hand.ordinal()];
   }

   public static Hands.Touch touch(InteractionHand hand) {
      HandPose pose = pose(hand);
      return pose == null ? null : touch(pose);
   }

   public static Hands.Touch touch(HandPose pose) {
      Hands.Touch best = null;
      Matrix4f toStation = new Matrix4f();

      for (ClientStation station : ClientStations.get().all()) {
         SceneInstance scene = station.scene();
         if (scene != null && !station.isHeld() && station.isShown() && isNear(station, pose)) {
            Vector3f palm = palmAt(station, pose, toStation);
            Vector3f direction = toStation.transformDirection(pose.direction()).normalize();
            Vector3f origin = new Vector3f(direction).mul(-2.0F).add(palm);
            Set<NodeInstance> seen = new HashSet<>();

            for (int i = 0; i < 8; i++) {
               SceneInstance.Hit hit = scene.pick(origin, direction, node -> reachable(node) && !seen.contains(node) && !HandsSession.hidesPanel(station, node));
               if (hit == null || hit.distance() > 5.0F) {
                  break;
               }

               seen.add(hit.node());
               Hands.Touch touch = new Hands.Touch(station, hit.node(), hit.point(), palm, Math.max(0.0F, hit.distance() - 2.0F));
               if (best == null || before(touch, best)) {
                  best = touch;
               }
            }
         }
      }

      return best;
   }

   private static boolean before(Hands.Touch one, Hands.Touch other) {
      boolean worked = isWorked(one.node());
      if (worked != isWorked(other.node())) {
         return worked;
      }

      float size = size(one.node());
      float otherSize = size(other.node());
      return size != otherSize ? size < otherSize : one.distance() < other.distance();
   }

   private static boolean isWorked(NodeInstance node) {
      NodeDefinition definition = node.definition();
      return definition.grabbable().isPresent() || definition.control().isPresent() || definition.strokes();
   }

   private static float size(NodeInstance node) {
      Box box = node.collider();
      if (box == null) {
         return Float.MAX_VALUE;
      }

      float local = (box.to().x() - box.from().x()) * (box.to().y() - box.from().y()) * (box.to().z() - box.from().z());
      return Math.abs(local * node.pickMatrix().determinant3x3());
   }

   public static Vector3f palmAt(ClientStation station, HandPose pose, Matrix4f toStation) {
      station.stationToWorld(toStation).invert();
      return toStation.transformPosition(blockRelative(station.pos(), pose.position()));
   }

   public static Quaternionf turnAt(ClientStation station, HandPose pose) {
      Vector3f ahead = station.stationToWorld(new Matrix4f()).transformDirection(new Vector3f(0.0F, 0.0F, 1.0F));
      Quaternionf world = new Quaternionf().rotationY((float)Math.atan2(ahead.x, ahead.z));
      return new Quaternionf(world).invert().mul(pose.rotation()).mul(world);
   }

   public static boolean isNear(ClientStation station, HandPose pose) {
      return HandsSession.centre(station).distanceToSqr(pose.position()) <= 6.25;
   }

   public static float reach() {
      return 3.0F;
   }

   public static Hands.Touch pointedAt(ClientStation station, HandPose pose) {
      SceneInstance scene = station.scene();
      if (scene != null && !station.isHeld()) {
         Matrix4f toStation = new Matrix4f();
         Vector3f palm = palmAt(station, pose, toStation);

         for (NodeInstance node : scene.nodes()) {
            Vector3f on = node.isEnabled() && node.isPointedAt() ? pressOn(node, palm) : null;
            if (on != null) {
               Vector3f point = node.pickMatrix().transformPosition(new Vector3f(on.x, node.collider().to().y(), on.z));
               return new Hands.Touch(station, node, point, palm, Math.max(0.0F, on.y));
            }
         }

         Vector3f direction = toStation.transformDirection(pose.direction()).normalize();
         SceneInstance.Hit hit = scene.pick(palm, direction, node -> node.isEnabled() && node.isPointedAt());
         return hit != null && !(hit.distance() > 32.0F) ? new Hands.Touch(station, hit.node(), hit.point(), palm, hit.distance()) : null;
      } else {
         return null;
      }
   }

   static Vector3f pressOn(NodeInstance node, Vector3f palm) {
      Box box = node.collider();
      if (box == null) {
         return null;
      } else {
         Matrix4f inverse = new Matrix4f(node.pickMatrix()).invert();
         Vector3f local = inverse.transformPosition(palm, new Vector3f());
         if (!(local.x < box.from().x()) && !(local.x > box.to().x()) && !(local.z < box.from().z()) && !(local.z > box.to().z())) {
            float pixel = node.pickMatrix().transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).length();
            float before = (local.y - box.to().y()) * pixel;
            return !(before > 3.5F) && !(before < -3.5F) ? new Vector3f(local.x, before, local.z) : null;
         } else {
            return null;
         }
      }
   }

   static boolean isOn(NodeInstance node, Vector3f palm) {
      Box box = node.collider();
      if (box != null && node.isEnabled()) {
         Vector3f local = new Matrix4f(node.pickMatrix()).invert().transformPosition(palm, new Vector3f());
         float x = Math.max(Math.max(box.from().x() - local.x, 0.0F), local.x - box.to().x());
         float y = Math.max(Math.max(box.from().y() - local.y, 0.0F), local.y - box.to().y());
         float z = Math.max(Math.max(box.from().z() - local.z, 0.0F), local.z - box.to().z());
         float pixel = node.pickMatrix().transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).length();
         return (float)Math.sqrt(x * x + y * y + z * z) * pixel <= 3.5F;
      } else {
         return false;
      }
   }

   private static boolean reachable(NodeInstance node) {
      NodeDefinition definition = node.definition();
      return node.isEnabled() && (definition.grabbable().isPresent() || definition.control().isPresent() || definition.pickable());
   }

   private static Vector3f blockRelative(BlockPos pos, Vec3 world) {
      return new Vector3f((float)(world.x - pos.getX()), (float)(world.y - pos.getY()), (float)(world.z - pos.getZ()));
   }

   public record Touch(ClientStation station, NodeInstance node, Vector3f point, Vector3f palm, float distance) {
   }
}
