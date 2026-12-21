package com.aura.lamplight.ambrosia.stations.impl.client.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraRig;
import com.aura.lamplight.ambrosia.stations.api.scene.InventoryLayout;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusInput;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandPose;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.Hands;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class DebugView {
   private static final float[] SLOT = new float[]{0.3F, 1.0F, 0.3F};
   private static final float[] OUTPUT = new float[]{1.0F, 0.9F, 0.2F};
   private static final float[] CONTROL = new float[]{1.0F, 0.55F, 0.1F};
   private static final float[] GRABBABLE = new float[]{0.2F, 0.9F, 1.0F};
   private static final float[] CLICKABLE = new float[]{1.0F, 1.0F, 1.0F};
   private static final float[] DECOR = new float[]{0.55F, 0.55F, 0.55F};
   private static final float[] INVENTORY = new float[]{0.35F, 0.5F, 1.0F};
   private static final float[] PLANE = new float[]{1.0F, 0.3F, 1.0F};
   private static final float[] HOVERED = new float[]{1.0F, 0.2F, 0.2F};
   private static final float LABEL_SCALE = 0.0045F;
   private static boolean forced;

   private DebugView() {
   }

   public static boolean isOn() {
      return forced || Minecraft.getInstance().debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES);
   }

   public static void set(boolean on) {
      forced = on;
   }

   public static void toggle() {
      forced = !forced;
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null) {
         minecraft.player.sendOverlayMessage(Component.translatable(forced ? "ambrosia.stations.debug.on" : "ambrosia.stations.debug.off"));
      }
   }

   public static void render(ClientStation station, PoseStack poseStack, SceneBuffers buffers, Camera camera, PoseStack levelPose, Vec3 cameraPos) {
      SceneInstance scene = station.scene();
      List<Runnable> labels = new ArrayList<>();
      NodeInstance hovered = FocusInput.get().hovered();

      for (NodeInstance node : scene.nodes()) {
         Box box = node.collider();
         if (box != null && node.isVisible()) {
            float[] color = node == hovered ? HOVERED : colorOf(node.definition());
            poseStack.pushPose();
            multiply(poseStack, node.matrix());
            box(poseStack, buffers, box.from(), box.to(), color);
            poseStack.popPose();
            Vector3f top = node.matrix()
               .transformPosition(new Vector3f((box.from().x() + box.to().x()) / 2.0F, box.to().y() + 0.6F, (box.from().z() + box.to().z()) / 2.0F));
            Vec3 at = station.toWorld(top.x, top.y, top.z);
            labels.add(() -> label(node.id(), at, levelPose, buffers, camera, cameraPos, color));
         }
      }

      InventoryLayout layout = scene.inventoryLayout();
      if (layout != null && FocusInput.get().isInventoryShown()) {
         float half = layout.spacing() / 2.0F;
         int hoveredSlot = FocusInput.get().hoveredInventorySlot();

         for (int slot = 0; slot < 36; slot++) {
            poseStack.pushPose();
            multiply(poseStack, scene.inventorySlot(slot));
            box(poseStack, buffers, new Vector3f(-half, 0.0F, -half), new Vector3f(half, 0.6F, half), slot == hoveredSlot ? HOVERED : INVENTORY);
            poseStack.popPose();
         }
      }

      float plane = scene.definition().workPlane();
      box(poseStack, buffers, new Vector3f(0.0F, plane, 0.0F), new Vector3f(16.0F, plane, 16.0F), PLANE);
      CameraRig rig = scene.definition().camera();
      Vector3fc target = rig.target();
      float r = 0.6F;
      box(poseStack, buffers, new Vector3f(target).sub(r, r, r), new Vector3f(target).add(r, r, r), HOVERED);
      hands(station, poseStack, buffers);
      labels.forEach(Runnable::run);
   }

   private static void hands(ClientStation station, PoseStack poseStack, SceneBuffers buffers) {
      Matrix4f toStation = new Matrix4f();

      for (InteractionHand hand : InteractionHand.values()) {
         HandPose pose = Hands.pose(hand);
         if (pose != null && !station.isHeld() && Hands.isNear(station, pose)) {
            Vector3f palm = Hands.palmAt(station, pose, toStation);
            Vector3f tip = toStation.transformDirection(pose.direction()).normalize().mul(Hands.reach()).add(palm);
            float[] color = Hands.isClosed(hand) ? CLICKABLE : (Hands.at(hand) != null ? HOVERED : GRABBABLE);
            float r = 0.5F;
            box(poseStack, buffers, new Vector3f(palm).sub(r, r, r), new Vector3f(palm).add(r, r, r), color);
            r = 0.15F;
            box(poseStack, buffers, new Vector3f(tip).sub(r, r, r), new Vector3f(tip).add(r, r, r), color);
         }
      }
   }

   private static float[] colorOf(NodeDefinition node) {
      if (node.slot().isPresent()) {
         return SLOT;
      } else if (node.output().isPresent()) {
         return OUTPUT;
      } else if (node.control().isPresent()) {
         return CONTROL;
      } else if (node.grabbable().isPresent()) {
         return GRABBABLE;
      } else {
         return node.collider().isPresent() ? CLICKABLE : DECOR;
      }
   }

   private static void box(PoseStack poseStack, SceneBuffers buffers, Vector3fc from, Vector3fc to, float[] color) {
      VertexConsumer lines = buffers.getBuffer(RenderTypes.lines());
      Pose pose = poseStack.last();
      float[] xs = new float[]{from.x(), to.x()};
      float[] ys = new float[]{from.y(), to.y()};
      float[] zs = new float[]{from.z(), to.z()};

      for (int a = 0; a < 2; a++) {
         for (int b = 0; b < 2; b++) {
            edge(lines, pose, xs[0], ys[a], zs[b], xs[1], ys[a], zs[b], color);
            edge(lines, pose, xs[a], ys[0], zs[b], xs[a], ys[1], zs[b], color);
            edge(lines, pose, xs[a], ys[b], zs[0], xs[a], ys[b], zs[1], color);
         }
      }
   }

   private static void edge(VertexConsumer lines, Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, float[] color) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float dz = z1 - z0;
      lines.addVertex(pose, x0, y0, z0).setColor(color[0], color[1], color[2], 1.0F).setNormal(pose, dx, dy, dz).setLineWidth(1.0F);
      lines.addVertex(pose, x1, y1, z1).setColor(color[0], color[1], color[2], 1.0F).setNormal(pose, dx, dy, dz).setLineWidth(1.0F);
   }

   private static void label(String text, Vec3 at, PoseStack levelPose, SceneBuffers buffers, Camera camera, Vec3 cameraPos, float[] color) {
      Font font = Minecraft.getInstance().font;
      levelPose.pushPose();
      levelPose.translate(at.x - cameraPos.x, at.y - cameraPos.y, at.z - cameraPos.z);
      levelPose.mulPose(camera.rotation());
      float scale = 0.0045F * (float)Math.max(1.0, cameraPos.distanceTo(at) * 0.5);
      levelPose.scale(-scale, -scale, scale);
      Matrix4f matrix = levelPose.last().pose();
      int rgb = (int)(color[0] * 255.0F) << 16 | (int)(color[1] * 255.0F) << 8 | (int)(color[2] * 255.0F);
      SceneDraw.text(buffers, text, -font.width(text) / 2.0F, 0.0F, 0xFF000000 | rgb, matrix, DisplayMode.SEE_THROUGH, Integer.MIN_VALUE, 15728880);
      levelPose.popPose();
   }

   private static void multiply(PoseStack poseStack, Matrix4f matrix) {
      Pose last = poseStack.last();
      last.pose().mul(matrix);
      last.normal().mul(matrix.normalize3x3(new Matrix3f()));
   }
}
