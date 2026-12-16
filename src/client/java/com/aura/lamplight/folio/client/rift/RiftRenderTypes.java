package com.aura.lamplight.folio.client.rift;

import com.aura.lamplight.folio.Folio;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

final class RiftRenderTypes {
    private RiftRenderTypes() {}

    static final RenderType SOLID = type("rift_world_solid", RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withVertexShader("core/position_color")
        .withFragmentShader("core/position_color")
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withCull(true)
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true)));

    static final RenderType DISK = type("rift_world_disk", additive("core/rift_world_disk"));
    static final RenderType GLOW = type("rift_world_glow", additive("core/rift_world_disk").withShaderDefine("RIFT_GLOW"));

    private static RenderPipeline.Builder additive(final String fragment) {
        return RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withVertexShader(Folio.id("core/rift_disk"))
            .withFragmentShader(Folio.id(fragment))
            .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));
    }

    private static RenderType type(final String name, final RenderPipeline.Builder builder) {
        RenderPipeline pipeline = RenderPipelines.register(builder
            .withLocation(Folio.id("pipeline/" + name))
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build());
        return RenderType.create(Folio.id(name).toString(), RenderSetup.builder(pipeline).createRenderSetup());
    }

    static void init() {
    }
}
