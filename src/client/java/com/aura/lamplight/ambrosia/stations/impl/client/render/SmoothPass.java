package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.NodePainter;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

public final class SmoothPass {
   private static final RecordedBuffers KEPT = new RecordedBuffers();
   private static final SubmitNodeStorage SUBMITS = new SubmitNodeStorage();
   private static final Matrix4f PROJECTION = new Matrix4f();
   private static final Matrix4f VIEW = new Matrix4f();
   private static ProjectionMatrixBuffer projectionBuffer;
   private static boolean kept;
   private static boolean broken;
   private static final RecordedBuffers ON_TOP = new RecordedBuffers();
   private static final RecordedBuffers ON_TOP_HANDS = new RecordedBuffers();
   private static boolean onTopKept;
   private static int onTopMissed;
   private static boolean onTopUnreached;
   private static final int ON_TOP_MISSES = 10;

   private SmoothPass() {
   }

   static void begin(Matrix4f projection, Matrix4f view) {
      if (kept) {
         KEPT.clear();
         kept = false;
      }

      if (onTopKept) {
         ON_TOP.clear();
         ON_TOP_HANDS.clear();
         onTopKept = false;
         if (++onTopMissed >= 10 && !onTopUnreached) {
            onTopUnreached = true;
            StationsMod.LOGGER.info("The frame never reaches the first-person hand's pass: what tracked hands work with is drawn with the scene");
         }
      }

      PROJECTION.set(projection);
      VIEW.set(view);
   }

   static boolean defer(NodePainter painter, PoseStack poseStack, int light) {
      if (!broken && Minecraft.getInstance().gui.screen() instanceof FocusScreen) {
         painter.paint(poseStack, KEPT, light);
         kept = true;
         return true;
      } else {
         return false;
      }
   }

   static boolean drawsOnTop() {
      return !broken && !onTopUnreached;
   }

   static SceneBuffers onTop() {
      onTopKept = true;
      return ON_TOP;
   }

   static SceneBuffers onTopHands() {
      onTopKept = true;
      return ON_TOP_HANDS;
   }

   public static void drawOverLevel() {
      if (kept || onTopKept) {
         kept = false;
         if (onTopKept) {
            onTopKept = false;
            onTopMissed = 0;
         }

         if (broken) {
            KEPT.clear();
            ON_TOP.clear();
            ON_TOP_HANDS.clear();
         } else {
            Minecraft minecraft = Minecraft.getInstance();
            Matrix4fStack modelView = RenderSystem.getModelViewStack();
            RenderSystem.backupProjectionMatrix();
            modelView.pushMatrix().mul(VIEW);
            RasterState.clean();

            try {
               if (projectionBuffer == null) {
                  projectionBuffer = new ProjectionMatrixBuffer("stations over the level");
               }

               RenderSystem.setProjectionMatrix(projectionBuffer.getBuffer(PROJECTION), ProjectionType.PERSPECTIVE);
               KEPT.submitInOrder(SUBMITS, 0);
               ON_TOP.submitInOrder(SUBMITS, 1000);
               ON_TOP_HANDS.submitInOrder(SUBMITS, 2000);
               minecraft.gameRenderer.featureRenderDispatcher().renderAllFeatures(SUBMITS);
            } catch (RuntimeException e) {
               broken = true;
               KEPT.clear();
               ON_TOP.clear();
               ON_TOP_HANDS.clear();
               StationsMod.LOGGER.error("Drawing over the level failed; smooth painters are drawn with the scene from now on", e);
            } finally {
               modelView.popMatrix();
               RenderSystem.restoreProjectionMatrix();
               RasterState.restore();
            }
         }
      }
   }

   public static void draw() {
   }

   public static void release() {
      KEPT.clear();
      kept = false;
   }
}
