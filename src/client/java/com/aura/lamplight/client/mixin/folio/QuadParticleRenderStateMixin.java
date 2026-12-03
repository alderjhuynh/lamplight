package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.StretchedQuadParticleSink;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(QuadParticleRenderState.class)
public abstract class QuadParticleRenderStateMixin implements StretchedQuadParticleSink {

    @Shadow
    private int particleCount;

    @Unique
    private final Map<SingleQuadParticle.Layer, List<StretchedQuadParticleSink.StretchedQuad>> lamplight$stretched = new HashMap<>();

    @Unique
    private int lamplight$stretchedCount;

    @Override
    public void lamplight$addStretched(
        final SingleQuadParticle.Layer layer,
        final float x, final float y, final float z,
        final float qx, final float qy, final float qz, final float qw,
        final float halfX, final float halfY,
        final float u0, final float u1, final float v0, final float v1,
        final int color, final int lightCoords
    ) {
        this.lamplight$stretched
            .computeIfAbsent(layer, ignored -> new ArrayList<>())
            .add(new StretchedQuadParticleSink.StretchedQuad(
                x, y, z, qx, qy, qz, qw, halfX, halfY, u0, u1, v0, v1, color, lightCoords));
        this.lamplight$stretchedCount++;
    }

    @Inject(method = "buildLayer", at = @At("TAIL"))
    private void lamplight$buildStretchedLayer(
        final SingleQuadParticle.Layer layer,
        final VertexConsumer bufferBuilder,
        final CallbackInfo ci
    ) {
        List<StretchedQuadParticleSink.StretchedQuad> quads = this.lamplight$stretched.get(layer);
        if (quads == null) {
            return;
        }
        for (StretchedQuadParticleSink.StretchedQuad quad : quads) {
            lamplight$render(bufferBuilder, quad);
        }
    }

    @Inject(method = "clear", at = @At("TAIL"))
    private void lamplight$clearStretched(final CallbackInfo ci) {
        this.lamplight$stretched.clear();
        this.lamplight$stretchedCount = 0;
    }

    @Inject(method = "isEmpty", at = @At("RETURN"), cancellable = true)
    private void lamplight$includeStretched(final CallbackInfoReturnable<Boolean> cir) {
        if (this.lamplight$stretchedCount > 0) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "layers", at = @At("RETURN"), cancellable = true)
    private void lamplight$includeStretchedLayers(
        final CallbackInfoReturnable<Set<SingleQuadParticle.Layer>> cir
    ) {
        if (this.lamplight$stretched.isEmpty()) {
            return;
        }
        Set<SingleQuadParticle.Layer> layers = new HashSet<>(cir.getReturnValue());
        layers.addAll(this.lamplight$stretched.keySet());
        cir.setReturnValue(layers);
    }

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private void lamplight$submitStretched(
        final SubmitNodeCollector submitNodeCollector,
        final CameraRenderState camera,
        final CallbackInfo ci
    ) {
        if (this.particleCount == 0 && this.lamplight$stretchedCount > 0) {
            submitNodeCollector.submitQuadParticleGroup((QuadParticleRenderState) (Object) this);
            ci.cancel();
        }
    }

    @Unique
    private static void lamplight$render(
        final VertexConsumer builder,
        final StretchedQuadParticleSink.StretchedQuad quad
    ) {
        Quaternionf rotation = new Quaternionf(quad.qx(), quad.qy(), quad.qz(), quad.qw());
        lamplight$renderVertex(builder, rotation, quad, 1.0F, -1.0F, quad.u1(), quad.v1());
        lamplight$renderVertex(builder, rotation, quad, 1.0F, 1.0F, quad.u1(), quad.v0());
        lamplight$renderVertex(builder, rotation, quad, -1.0F, 1.0F, quad.u0(), quad.v0());
        lamplight$renderVertex(builder, rotation, quad, -1.0F, -1.0F, quad.u0(), quad.v1());
    }

    @Unique
    private static void lamplight$renderVertex(
        final VertexConsumer builder,
        final Quaternionf rotation,
        final StretchedQuadParticleSink.StretchedQuad quad,
        final float nx,
        final float ny,
        final float u,
        final float v
    ) {
        Vector3f vertex = new Vector3f(nx * quad.halfX(), ny * quad.halfY(), 0.0F)
            .rotate(rotation)
            .add(quad.x(), quad.y(), quad.z());
        builder.addVertex(vertex.x(), vertex.y(), vertex.z())
            .setUv(u, v)
            .setColor(quad.color())
            .setLight(quad.lightCoords());
    }
}
