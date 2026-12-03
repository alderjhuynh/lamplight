package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.particle.GalefistParticleOptions;
import com.aura.lamplight.folio.spell.GalefistGeometry;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class GalefistParticle extends SingleQuadParticle {

    private final SpriteSet sprites;
    private final List<GalefistGeometry.Quad> quads;

    protected GalefistParticle(
        final ClientLevel level,
        final double x,
        final double y,
        final double z,
        final float yaw,
        final float pitch,
        final SpriteSet sprites
    ) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.lifetime = GalefistGeometry.LIFETIME_TICKS;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.quads = GalefistGeometry.quads(
            GalefistGeometry.frame(yaw, pitch),
            GalefistGeometry.RENDER_SIZE * 0.5D,
            GalefistGeometry.FACE_OFFSET,
            GalefistGeometry.FLARE_DEGREES,
            GalefistGeometry.WALL_SCALE_X,
            GalefistGeometry.WALL_SCALE_Y);
    }

    @Override
    public void tick() {
        super.tick();
        int frame = Mth.clamp(this.age / GalefistGeometry.TICKS_PER_FRAME, 0, GalefistGeometry.FRAME_COUNT - 1);
        this.setSprite(this.sprites.get(frame, GalefistGeometry.FRAME_COUNT - 1));
    }

    @Override
    public void extract(final QuadParticleRenderState state, final Camera camera, final float partialTick) {
        Vec3 cam = camera.position();
        float cx = (float) (this.x - cam.x);
        float cy = (float) (this.y - cam.y);
        float cz = (float) (this.z - cam.z);

        int color = ARGB.colorFromFloat(1.0F, 1.0F, 1.0F, 1.0F);
        int light = this.getLightCoords(partialTick);

        StretchedQuadParticleSink sink = (StretchedQuadParticleSink) state;
        for (GalefistGeometry.Quad quad : this.quads) {
            sink.lamplight$addStretched(
                this.getLayer(),
                cx + quad.x(), cy + quad.y(), cz + quad.z(),
                quad.qx(), quad.qy(), quad.qz(), quad.qw(),
                quad.halfX(), quad.halfY(),
                this.getU0(), this.getU1(), this.getV0(), this.getV1(),
                color,
                light
            );
        }
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    @Override
    protected int getLightCoords(final float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    public static class Provider implements ParticleProvider<GalefistParticleOptions> {
        private final SpriteSet sprites;

        public Provider(final SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public @Nullable Particle createParticle(
            final GalefistParticleOptions options,
            final ClientLevel level,
            final double x,
            final double y,
            final double z,
            final double xAux,
            final double yAux,
            final double zAux,
            final RandomSource random
        ) {
            return new GalefistParticle(level, x, y, z, options.yaw(), options.pitch(), this.sprites);
        }
    }
}
