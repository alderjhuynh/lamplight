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

public final class LightningArcRenderTypes {
    private LightningArcRenderTypes() {}

    public static final RenderType BODY = type("lightning_arc_body", BlendFunction.TRANSLUCENT, false);
    public static final RenderType GLOW = type("lightning_arc_glow", BlendFunction.ADDITIVE, true);

    private static RenderType type(final String name, final BlendFunction blend, final boolean glow) {
        RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Folio.id("pipeline/" + name))
            .withVertexShader(Folio.id("core/lightning_arc"))
            .withFragmentShader(Folio.id("core/lightning_arc"))
            .withColorTargetState(new ColorTargetState(blend))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));
        if (glow) {
            builder.withShaderDefine("GLOW");
        }
        RenderPipeline pipeline = RenderPipelines.register(builder.build());
        return RenderType.create(Folio.id(name).toString(), RenderSetup.builder(pipeline).createRenderSetup());
    }

    public static void init() {
    }
}
