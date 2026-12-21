package com.aura.lamplight.ambrosia.stations.api.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.aura.lamplight.ambrosia.stations.impl.client.render.BufferSubmits;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

@FunctionalInterface
public interface SceneBuffers {
   VertexConsumer getBuffer(RenderType var1);

   default SubmitNodeCollector submits() {
      return new BufferSubmits(this);
   }
}
