package com.aura.lamplight.folio.client.fx;

import com.aura.lamplight.folio.Folio;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class EntityFxRenderTypes {
    private EntityFxRenderTypes() {}

    private static RenderPipeline whitePipeline;
    private static final Map<Identifier, RenderType> WHITE = new HashMap<>();

    public static RenderType white(final Identifier texture) {
        return WHITE.computeIfAbsent(texture, t -> {
            if (whitePipeline == null) {
                whitePipeline = build("stun_flash");
            }
            RenderSetup setup = RenderSetup.builder(whitePipeline)
                .withTexture("Sampler0", t)
                .useLightmap()
                .useOverlay()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                .createRenderSetup();
            return RenderType.create(Folio.id("stun_flash") + "_" + t, setup);
        });
    }

    private static RenderPipeline quarryPipeline;
    private static final Map<Identifier, RenderType> QUARRY = new HashMap<>();

    public static RenderType quarry(final Identifier texture) {
        return QUARRY.computeIfAbsent(texture, t -> {
            if (quarryPipeline == null) {
                quarryPipeline = build("bloodhound_mark");
            }
            RenderSetup setup = RenderSetup.builder(quarryPipeline)
                .withTexture("Sampler0", t)
                .useLightmap()
                .useOverlay()
                .createRenderSetup();
            return RenderType.create(Folio.id("bloodhound_mark") + "_" + t, setup);
        });
    }

    private static RenderPipeline veilPipeline;
    private static final Map<Identifier, RenderType> VEIL = new HashMap<>();

    /** The veiled player's own view of their skin: translucent and rippling. */
    public static RenderType veil(final Identifier texture) {
        return VEIL.computeIfAbsent(texture, t -> {
            if (veilPipeline == null) {
                veilPipeline = RenderPipelines.register(RenderPipeline.builder(entitySnippet())
                    .withLocation(Folio.id("pipeline/bloodveil"))
                    .withFragmentShader(Folio.id("core/bloodveil"))
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .build());
            }
            RenderSetup setup = RenderSetup.builder(veilPipeline)
                .withTexture("Sampler0", t)
                .useLightmap()
                .useOverlay()
                .sortOnUpload()
                .createRenderSetup();
            return RenderType.create(Folio.id("bloodveil") + "_" + t, setup);
        });
    }

    private static RenderPipeline.Snippet entitySnippet() {
        try {
            Field f = RenderPipelines.class.getDeclaredField("ENTITY_SNIPPET");
            f.setAccessible(true);
            return (RenderPipeline.Snippet) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No entity pipeline snippet", e);
        }
    }

    private static RenderPipeline build(final String name) {
        try {
            Field f = RenderPipelines.class.getDeclaredField("ENTITY_SNIPPET");
            f.setAccessible(true);
            RenderPipeline.Snippet snippet = (RenderPipeline.Snippet) f.get(null);
            return RenderPipelines.register(RenderPipeline.builder(snippet)
                .withLocation(Folio.id("pipeline/" + name))
                .withFragmentShader(Folio.id("core/" + name))
                .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                .withShaderDefine("PER_FACE_LIGHTING")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                .withCull(false)
                .build());
        } catch (Throwable t) {
            throw new RuntimeException("Failed to create pipeline " + name, t);
        }
    }
}
