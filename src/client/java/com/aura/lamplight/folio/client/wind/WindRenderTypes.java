package com.aura.lamplight.folio.client.wind;

import com.aura.lamplight.folio.Folio;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

final class WindRenderTypes {
    private WindRenderTypes() {}
    static final RenderType RIBBON = create();

    private static RenderType create() {
        RenderPipeline pipeline = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Folio.id("pipeline/wind_ribbon"))
            .withVertexShader(Folio.id("core/wind_ribbon"))
            .withFragmentShader(Folio.id("core/wind_ribbon"))
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
            .build());
        return RenderType.create(Folio.id("wind_ribbon").toString(), RenderSetup.builder(pipeline).createRenderSetup());
    }

    static void init() {
    }
}
