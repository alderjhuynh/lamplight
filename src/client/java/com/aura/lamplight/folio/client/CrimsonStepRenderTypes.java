package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.client.fx.EntityFxRenderTypes;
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

public final class CrimsonStepRenderTypes {
    private CrimsonStepRenderTypes() {}

    static final RenderType TRAIL = create("crimson_trail");
    static final RenderType HOT = create("blood_beam");

    private static RenderPipeline ghostPipeline;
    private static RenderPipeline ghostHullPipeline;
    private static final Map<Identifier, RenderType> GHOST = new HashMap<>();
    private static final Map<Identifier, RenderType> GHOST_HULL = new HashMap<>();

    public static RenderType ghost(final Identifier texture) {
        return GHOST.computeIfAbsent(texture, t -> {
            if (ghostPipeline == null) {
                ghostPipeline = RenderPipelines.register(RenderPipeline.builder(EntityFxRenderTypes.entitySnippet())
                    .withLocation(Folio.id("pipeline/crimson_ghost"))
                    .withFragmentShader(Folio.id("core/crimson_ghost"))
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
                    .build());
            }
            RenderSetup setup = RenderSetup.builder(ghostPipeline)
                .withTexture("Sampler0", t)
                .useLightmap()
                .useOverlay()
                .sortOnUpload()
                .createRenderSetup();
            return RenderType.create(Folio.id("crimson_ghost") + "_" + t, setup);
        });
    }

    public static RenderType ghostHull(final Identifier texture) {
        return GHOST_HULL.computeIfAbsent(texture, t -> {
            if (ghostHullPipeline == null) {
                ghostHullPipeline = RenderPipelines.register(RenderPipeline.builder(EntityFxRenderTypes.entitySnippet())
                    .withLocation(Folio.id("pipeline/crimson_ghost_hull"))
                    .withVertexShader(Folio.id("core/crimson_ghost_hull"))
                    .withFragmentShader(Folio.id("core/crimson_ghost_hull"))
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withCull(false)
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                    .build());
            }
            RenderSetup setup = RenderSetup.builder(ghostHullPipeline)
                .withTexture("Sampler0", t)
                .useLightmap()
                .useOverlay()
                .sortOnUpload()
                .createRenderSetup();
            return RenderType.create(Folio.id("crimson_ghost_hull") + "_" + t, setup);
        });
    }

    private static RenderType create(final String name) {
        RenderPipeline pipeline = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Folio.id("pipeline/" + name))
            .withVertexShader(Folio.id("core/" + name))
            .withFragmentShader(Folio.id("core/" + name))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build());
        return RenderType.create(Folio.id(name).toString(),
            RenderSetup.builder(pipeline).createRenderSetup());
    }
}
