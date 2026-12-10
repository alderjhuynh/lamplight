package com.aura.lamplight.folio.client.fx;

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

public final class HullRenderTypes {
    private HullRenderTypes() {}

    public static final RenderType CORE = type("hull_core", BlendFunction.TRANSLUCENT, true, true);
    public static final RenderType HULL = type("hull_shell", BlendFunction.TRANSLUCENT, true, false);
    public static final RenderType GLOW = type("hull_glow", BlendFunction.ADDITIVE, true, false);

    private static RenderType type(final String name, final BlendFunction blend, final boolean cull, final boolean depthWrite) {
        RenderPipeline pipeline = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Folio.id("pipeline/" + name))
            .withVertexShader("core/position_color")
            .withFragmentShader("core/position_color")
            .withColorTargetState(new ColorTargetState(blend))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(cull)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, depthWrite))
            .build());
        return RenderType.create(Folio.id(name).toString(), RenderSetup.builder(pipeline).createRenderSetup());
    }

    public static void init() {
    }
}
