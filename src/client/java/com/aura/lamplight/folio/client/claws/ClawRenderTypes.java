package com.aura.lamplight.folio.client.claws;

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

public final class ClawRenderTypes {
    private ClawRenderTypes() {}

    public static final RenderType THORN = thorn();
    public static final RenderType SLASH = slash("claw_slash", BlendFunction.TRANSLUCENT, false);
    public static final RenderType SLASH_GLOW = slash("claw_slash_glow", BlendFunction.ADDITIVE, true);

    private static RenderType thorn() {
        RenderPipeline pipeline = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Folio.id("pipeline/claw_thorn"))
            .withVertexShader(Folio.id("core/claw_thorn"))
            .withFragmentShader(Folio.id("core/claw_thorn"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
            .build());
        return RenderType.create(Folio.id("claw_thorn").toString(), RenderSetup.builder(pipeline).createRenderSetup());
    }

    private static RenderType slash(final String name, final BlendFunction blend, final boolean glow) {
        RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Folio.id("pipeline/" + name))
            .withVertexShader(Folio.id("core/claw_slash"))
            .withFragmentShader(Folio.id("core/claw_slash"))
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
