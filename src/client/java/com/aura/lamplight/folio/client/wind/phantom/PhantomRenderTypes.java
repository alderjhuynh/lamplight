package com.aura.lamplight.folio.client.wind.phantom;

import com.aura.lamplight.folio.Folio;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

final class PhantomRenderTypes {
    private PhantomRenderTypes() {}

    private static final RenderPipeline FIGURE = pipeline("phantom_figure", null, true, true);
    private static final Map<Identifier, RenderType> FIGURES = new HashMap<>();

    static final RenderType SHELL = plain("phantom_shell", "SHELL", false);
    static final RenderType BLADE = plain("phantom_blade", "BLADE", true);
    static final RenderType SLASH = plain("phantom_slash", "SLASH", false);

    static RenderType figure(final Identifier skin) {
        return FIGURES.computeIfAbsent(skin, texture -> RenderType.create(
            Folio.id("phantom_figure") + "_" + texture,
            RenderSetup.builder(FIGURE).withTexture("Sampler0", texture).sortOnUpload().createRenderSetup()));
    }

    private static RenderType plain(final String name, final String define, final boolean depthWrite) {
        return RenderType.create(Folio.id(name).toString(),
            RenderSetup.builder(pipeline(name, define, depthWrite, false)).sortOnUpload().createRenderSetup());
    }

    private static RenderPipeline pipeline(
        final String name, final @Nullable String define, final boolean depthWrite, final boolean textured
    ) {
        RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Folio.id("pipeline/" + name))
            .withVertexShader(Folio.id("core/phantom_mist"))
            .withFragmentShader(Folio.id("core/phantom_mist"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, depthWrite));
        if (define != null) {
            builder.withShaderDefine(define);
        }
        if (textured) {
            builder.withBindGroupLayout(BindGroupLayouts.SAMPLER0);
        }
        return RenderPipelines.register(builder.build());
    }

    static void init() {
    }
}
