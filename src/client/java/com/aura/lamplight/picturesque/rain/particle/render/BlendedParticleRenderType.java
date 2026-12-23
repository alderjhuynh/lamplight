package com.aura.lamplight.picturesque.rain.particle.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.CompareOp;
import net.minecraft.client.particle.SingleQuadParticle.Layer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import com.aura.lamplight.picturesque.rain.VersionUtil;

public class BlendedParticleRenderType {
   public static final RenderPipeline BLENDED_PARTICLE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[]{RenderPipelines.PARTICLE_SNIPPET})
         .withLocation(VersionUtil.getId("pipeline/particle_blended"))
         .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
         .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN, false))
         .build()
   );
   public static final Layer INSTANCE = new Layer(true, TextureAtlas.LOCATION_PARTICLES, BLENDED_PARTICLE);
}
