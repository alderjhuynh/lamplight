package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.particle.FlameStrikeParticleOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

public class FlameStrikeParticle extends SingleQuadParticle {

    private static final int LIFETIME = 12;
    private static final int TICKS_PER_FRAME = 2;
    private static final float SIZE = 3.6F;
    private static final float START_ALPHA = 1.0F;
    private static final float VISIBILITY_TILT = 15.0F * Mth.DEG_TO_RAD;

    private final SpriteSet sprites;
    private final Vec3 direction;

    protected FlameStrikeParticle(
        final ClientLevel level,
        final double x,
        final double y,
        final double z,
        final Vec3 direction,
        final SpriteSet sprites
    ) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.direction = direction;
        this.quadSize = SIZE;
        this.lifetime = LIFETIME;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.rCol = 1.0F;
        this.gCol = 1.0F;
        this.bCol = 1.0F;
        this.alpha = START_ALPHA;
        this.roll = 0.0F;
        this.oRoll = 0.0F;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public FacingCameraMode getFacingCameraMode() {
        return (rotation, camera, partialTick) -> orientToDirection(rotation, camera, this.direction);
    }

    private static void orientToDirection(
        final Quaternionf rotation,
        final Camera camera,
        final Vec3 direction
    ) {
        if (direction.lengthSqr() < 1.0E-6) {
            rotation.set(camera.rotation());
            return;
        }

        Vec3 look = direction.normalize();
        Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
        if (right.lengthSqr() < 1.0E-6) {
            float yaw = camera.yRot() * Mth.DEG_TO_RAD;
            right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        }
        right = right.normalize();
        Vec3 normal = right.cross(look).normalize();

        rotation.setFromNormalized(new Matrix3f(
            (float) right.x, (float) right.y, (float) right.z,
            (float) look.x, (float) look.y, (float) look.z,
            (float) normal.x, (float) normal.y, (float) normal.z
        ));

        rotation.rotateX(VISIBILITY_TILT);
    }

    @Override
    public void tick() {
        super.tick();

        int frame = Math.min(this.getFrameCount() - 1, this.age / TICKS_PER_FRAME);
        this.sprite = this.sprites.get(frame, this.getFrameCount() - 1);

        float progress = this.age / (float) this.lifetime;
        this.alpha = START_ALPHA * Mth.clamp((1.0F - progress) / 0.25F, 0.0F, 1.0F);
    }

    private int getFrameCount() {
        return 4;
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    @Override
    protected int getLightCoords(final float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    public static class Provider implements ParticleProvider<FlameStrikeParticleOptions> {
        private final SpriteSet sprites;

        public Provider(final SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(
            final FlameStrikeParticleOptions options,
            final ClientLevel level,
            final double x,
            final double y,
            final double z,
            final double xAux,
            final double yAux,
            final double zAux,
            final RandomSource random
        ) {
            return new FlameStrikeParticle(level, x, y, z, options.direction(), this.sprites);
        }
    }
}
