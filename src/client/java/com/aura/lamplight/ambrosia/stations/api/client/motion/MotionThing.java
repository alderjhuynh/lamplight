package com.aura.lamplight.ambrosia.stations.api.client.motion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;

@FunctionalInterface
public interface MotionThing {
   void draw(PoseStack var1, SceneBuffers var2, MotionThing.View var3);

   interface View {
      int light();

      float time();

      void vertex(VertexConsumer var1, Pose var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, int var11);
   }
}
