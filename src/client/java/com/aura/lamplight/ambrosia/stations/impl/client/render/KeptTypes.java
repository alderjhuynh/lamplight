package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class KeptTypes {
   private KeptTypes() {
   }

   public static void keep(SceneBuffers buffers, RenderType type) {
      VertexConsumer consumer = buffers.getBuffer(type);

      for (int i = 0; i < 4; i++) {
         consumer.addVertex(0.0F, 0.0F, 0.0F, 0, 0.0F, 0.0F, OverlayTexture.NO_OVERLAY, 0, 0.0F, 1.0F, 0.0F);
      }
   }
}
