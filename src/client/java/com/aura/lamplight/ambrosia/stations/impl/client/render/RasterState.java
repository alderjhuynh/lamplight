package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.DeviceInfo;
import com.mojang.blaze3d.opengl.GlStateManager;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL45C;

final class RasterState {
   private static final String OPENGL = "OpenGL";
   private static final double[] DEPTH_RANGE = new double[2];
   private static boolean kept;
   private static int frontFace;
   private static int cullFace;
   private static double depthNear;
   private static double depthFar;
   private static boolean clipControl;
   private static int clipOrigin;
   private static int clipDepth;

   private RasterState() {
   }

   static void clean() {
      DeviceInfo device = RenderSystem.getDevice().getDeviceInfo();
      if ("OpenGL".equals(device.backendName())) {
         frontFace = GL11.glGetInteger(2886);
         cullFace = GL11.glGetInteger(2885);
         try (MemoryStack stack = MemoryStack.stackPush()) {
            java.nio.DoubleBuffer range = stack.mallocDouble(2);
            GL11.glGetDoublev(2928, range);
            DEPTH_RANGE[0] = range.get(0);
            DEPTH_RANGE[1] = range.get(1);
         }
         depthNear = DEPTH_RANGE[0];
         depthFar = DEPTH_RANGE[1];
         clipControl = GL.getCapabilities().OpenGL45 || GL.getCapabilities().GL_ARB_clip_control;
         if (clipControl) {
            clipOrigin = GL11.glGetInteger(37724);
            clipDepth = GL11.glGetInteger(37725);
         }

         kept = true;
         GL11.glFrontFace(2305);
         GL11.glCullFace(1029);
         GL11.glDepthRange(0.0, 1.0);
         if (clipControl) {
            GL45C.glClipControl(36001, device.isZZeroToOne() ? 37727 : 37726);
         }

         {
            GlStateManager._disableCull();
            GlStateManager._enableCull();
            GlStateManager._enableDepthTest();
            GlStateManager._disableDepthTest();
            GlStateManager._depthFunc(519);
            GlStateManager._depthFunc(518);
            GlStateManager._depthMask(false);
            GlStateManager._depthMask(true);
            GlStateManager._enableBlend(0);
            GlStateManager._disableBlend(0);
            GlStateManager._blendFuncSeparate(0, 0, 0, 0);
            GlStateManager._blendFuncSeparate(770, 771, 1, 0);
            GlStateManager._blendEquationSeparate(32778, 32778);
            GlStateManager._blendEquationSeparate(32774, 32774);
            GlStateManager._colorMask(0);
            GlStateManager._colorMask(15);
            GlStateManager._enablePolygonOffset();
            GlStateManager._disablePolygonOffset();
            GL11.glDisable(3058);
            GlStateManager._enableScissorTest();
            GlStateManager._disableScissorTest();
         }
      }
   }

   static void restore() {
      if (kept) {
         kept = false;
         GL11.glFrontFace(frontFace);
         GL11.glCullFace(cullFace);
         GL11.glDepthRange(depthNear, depthFar);
         if (clipControl) {
            GL45C.glClipControl(clipOrigin, clipDepth);
         }
      }
   }
}
