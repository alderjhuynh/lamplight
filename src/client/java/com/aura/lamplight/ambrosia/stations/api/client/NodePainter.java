package com.aura.lamplight.ambrosia.stations.api.client;

import com.mojang.blaze3d.vertex.PoseStack;

@FunctionalInterface
public interface NodePainter {
   void paint(PoseStack var1, SceneBuffers var2, int var3);

   default boolean smooth() {
      return false;
   }
}
