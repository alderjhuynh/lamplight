package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.particle.ArcaneSlashParticleOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

public class ArcaneSlashParticle extends SingleQuadParticle {

    private static final int FRAME_COUNT = 5;
    private static final int[] FRAME_BY_TICK = {0, 1, 1, 1, 2, 2, 3, 3, 4, 4};
    private static final float BILLBOARD_ROLL = -25.0F * Mth.DEG_TO_RAD;
    private static final float FLAT_TILT = 20.0F * Mth.DEG_TO_RAD;
    private static final float FLAT_SPIN = -90.0F * Mth.DEG_TO_RAD;

    private final SpriteSet sprites;
    private final Vec3 direction;
    private final boolean flat;
    private final boolean vertical;
    private boolean mirrored;

    protected ArcaneSlashParticle(final ClientLevel level, final double x, final double y, final double z,
                                  final ArcaneSlashParticleOptions options, final SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.direction = options.direction();
        this.flat = options.flat();
        this.vertical = options.vertical();
        this.quadSize = options.size();
        this.lifetime = FRAME_BY_TICK.length;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.roll = this.flat ? 0.0F : BILLBOARD_ROLL;
        this.oRoll = this.roll;
    }

    @Override
    public void tick() {
        super.tick();
        int frame = FRAME_BY_TICK[Math.min(this.age, FRAME_BY_TICK.length - 1)];
        this.setSprite(this.sprites.get(frame, FRAME_COUNT - 1));
    }

    @Override
    public void extract(final QuadParticleRenderState state, final Camera camera, final float partialTick) {
        if (!this.flat) {
            super.extract(state, camera, partialTick);
            return;
        }
        Vec3 look = this.direction.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : this.direction.normalize();
        Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
        right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 normal = right.cross(look).normalize();
        Quaternionf rotation = this.vertical
            ? new Quaternionf().setFromNormalized(new Matrix3f(
                (float) normal.x, (float) normal.y, (float) normal.z,
                (float) look.x, (float) look.y, (float) look.z,
                (float) -right.x, (float) -right.y, (float) -right.z))
            : new Quaternionf().setFromNormalized(new Matrix3f(
                (float) right.x, (float) right.y, (float) right.z,
                (float) look.x, (float) look.y, (float) look.z,
                (float) normal.x, (float) normal.y, (float) normal.z));
        rotation.rotateY(FLAT_TILT);
        rotation.rotateZ(FLAT_SPIN);
        this.extractRotatedQuad(state, camera, rotation, partialTick);

        this.mirrored = true;
        this.extractRotatedQuad(state, camera, new Quaternionf(rotation).rotateY(Mth.PI), partialTick);
        this.mirrored = false;
    }

    @Override
    protected float getU0() {
        return this.mirrored ? super.getU1() : super.getU0();
    }

    @Override
    protected float getU1() {
        return this.mirrored ? super.getU0() : super.getU1();
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    @Override
    protected int getLightCoords(final float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    public static class Provider implements ParticleProvider<ArcaneSlashParticleOptions> {
        private final SpriteSet sprites;

        public Provider(final SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(final ArcaneSlashParticleOptions options, final ClientLevel level,
                                       final double x, final double y, final double z,
                                       final double xAux, final double yAux, final double zAux,
                                       final RandomSource random) {
            return new ArcaneSlashParticle(level, x, y, z, options, this.sprites);
        }
    }
}
