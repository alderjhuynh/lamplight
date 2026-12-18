package com.aura.lamplight.folio.client.fx;

import com.aura.lamplight.folio.client.StretchedQuadParticleSink;
import com.aura.lamplight.folio.fx.FxKind;
import com.aura.lamplight.folio.particle.FxParticleOptions;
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
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class FxParticle extends SingleQuadParticle {

    private static final int SPRITE_COUNT = 28;

    private final FxKind kind;
    private final boolean additive;
    private final float baseSize;
    private final float peakAlpha;
    private final float red;
    private final float green;
    private final float blue;
    private final Vec3 vec;
    private final float param;
    private final float spin;

    private final double ox;
    private final double oy;
    private final double oz;
    private final Vec3 axisDir;
    private final Vec3 side;
    private final Vec3 up;
    private final double axisSpeed;
    private final double radiusRate;
    private final double phase;

    protected FxParticle(
        final ClientLevel level, final double x, final double y, final double z,
        final FxParticleOptions options, final SpriteSet sprites
    ) {
        super(level, x, y, z, sprites.get(Math.floorMod(options.sprite(), SPRITE_COUNT), SPRITE_COUNT - 1));
        this.kind = FxKind.byOrdinal(options.kind());
        this.additive = options.additive();
        this.baseSize = options.size();
        this.lifetime = Math.max(1, options.life());
        this.vec = options.vec();
        this.param = options.param();
        int argb = options.argb();
        this.peakAlpha = ((argb >>> 24) & 0xFF) / 255.0F;
        this.red = ((argb >> 16) & 0xFF) / 255.0F;
        this.green = ((argb >> 8) & 0xFF) / 255.0F;
        this.blue = (argb & 0xFF) / 255.0F;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 0.92F;
        this.spin = (this.random.nextFloat() - 0.5F) * 0.5F;
        this.roll = this.kind == FxKind.SLASH ? options.param() : this.random.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;

        this.ox = x;
        this.oy = y;
        this.oz = z;
        this.axisSpeed = this.vec.length();
        this.axisDir = this.axisSpeed < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : this.vec.scale(1.0D / this.axisSpeed);
        Vec3 ref = Math.abs(this.axisDir.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        this.side = this.axisDir.cross(ref).normalize();
        this.up = this.axisDir.cross(this.side).normalize();
        this.radiusRate = (0.25D + this.random.nextDouble() * 0.75D) * Math.tan(Math.toRadians(24.0D));
        this.phase = this.random.nextDouble() * Mth.TWO_PI;

        switch (this.kind) {
            case BILLBOARD, TUMBLE, PUFF -> {
                this.xd = this.vec.x;
                this.yd = this.vec.y;
                this.zd = this.vec.z;
                this.gravity = this.param;
                this.friction = this.kind == FxKind.PUFF ? 0.90F : 0.94F;
            }
            case STREAK -> {
                this.xd = this.vec.x;
                this.yd = this.vec.y;
                this.zd = this.vec.z;
                this.friction = 0.97F;
            }
            default -> {
                this.xd = 0.0D;
                this.yd = 0.0D;
                this.zd = 0.0D;
            }
        }
    }

    @Override
    public void tick() {
        if (this.kind == FxKind.SPIRAL) {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            this.oRoll = this.roll;
            this.roll += this.spin;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            double d = this.axisSpeed * this.age;
            double r = this.radiusRate * d;
            double theta = this.phase + this.param * this.age;
            double c = Math.cos(theta) * r;
            double sn = Math.sin(theta) * r;
            this.x = this.ox + this.axisDir.x * d + this.side.x * c + this.up.x * sn;
            this.y = this.oy + this.axisDir.y * d + this.side.y * c + this.up.y * sn;
            this.z = this.oz + this.axisDir.z * d + this.side.z * c + this.up.z * sn;
            return;
        }
        super.tick();
        if (this.kind == FxKind.TUMBLE || this.kind == FxKind.BILLBOARD || this.kind == FxKind.PUFF) {
            this.oRoll = this.roll;
            this.roll += this.spin * (this.kind == FxKind.TUMBLE ? 2.0F : 0.5F);
        } else if (this.kind == FxKind.GLYPH) {
            this.oRoll = this.roll;
            this.roll += 0.035F;
        }
    }

    private float life(final float partialTick) {
        return Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
    }

    private static float smooth(final float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }

    private float alphaAt(final float t) {
        return switch (this.kind) {
            case GLYPH -> smooth(t / 0.18F) * (1.0F - smooth((t - 0.65F) / 0.35F));
            case RING -> smooth(t / 0.05F) * (1.0F - smooth((t - 0.30F) / 0.70F));
            case FLASH -> 1.0F - smooth((t - 0.15F) / 0.85F);
            case BEAM, STREAK -> smooth(t / 0.08F) * (1.0F - smooth((t - 0.2F) / 0.8F));
            case SLASH -> smooth(t / 0.10F) * (1.0F - smooth((t - 0.45F) / 0.55F));
            case WIND -> smooth(t / 0.30F) * (1.0F - smooth((t - 0.65F) / 0.35F));
            default -> smooth(t / 0.10F) * (1.0F - smooth((t - 0.45F) / 0.55F));
        };
    }

    private float scaleAt(final float t) {
        return switch (this.kind) {
            case BILLBOARD -> 1.0F - 0.65F * t;
            case TUMBLE -> 1.0F - 0.25F * t;
            case PUFF -> 0.45F + 0.95F * (1.0F - (1.0F - t) * (1.0F - t));
            case FLASH -> smooth(t / 0.22F) * (1.0F - 0.35F * t);
            case RING -> {
                float e = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
                yield 0.12F + 0.88F * e;
            }
            case GLYPH -> 0.9F + 0.1F * smooth(t / 0.3F);
            case BEAM -> 1.0F - 0.7F * t;
            case STREAK -> 1.0F - 0.5F * t;
            case SLASH -> 0.85F + 0.25F * smooth(t / 0.5F);
            case WIND -> 1.0F;
            case SPIRAL -> 0.7F + 0.3F * smooth(t / 0.3F);
        };
    }

    @Override
    public void extract(final QuadParticleRenderState state, final Camera camera, final float partialTick) {
        float t = this.life(partialTick);
        float alpha = this.alphaAt(t) * this.peakAlpha;
        if (alpha <= 0.002F) {
            return;
        }
        float scale = this.scaleAt(t);
        float half = this.baseSize * scale * 0.5F;
        float halfX = half;
        float halfY = half;

        Vec3 cam = camera.position();
        double px = Mth.lerp(partialTick, this.xo, this.x);
        double py = Mth.lerp(partialTick, this.yo, this.y);
        double pz = Mth.lerp(partialTick, this.zo, this.z);
        Quaternionf rotation = new Quaternionf();

        switch (this.kind) {
            case RING, GLYPH, SLASH -> {
                this.facePlane(rotation, this.vec);
                rotation.rotateZ(Mth.lerp(partialTick, this.oRoll, this.roll));
            }
            case STREAK -> {
                Vec3 velocity = new Vec3(this.xd, this.yd, this.zd);
                double speed = velocity.length();
                if (speed < 1.0E-4D) {
                    velocity = this.vec;
                    speed = velocity.length();
                }
                double length = Mth.clamp(speed * 3.0D, 0.18D, 2.6D) * scale;
                halfY = (float) length * 0.5F;
                halfX = this.baseSize * scale * 0.5F;
                this.faceAlongAxis(rotation, velocity, new Vec3(px - cam.x, py - cam.y, pz - cam.z));
            }
            case WIND -> {
                halfY = Math.max(this.param, 0.1F) * 0.5F;
                halfX = this.baseSize * 0.5F;
                this.faceAlongAxis(rotation, this.vec, new Vec3(px - cam.x, py - cam.y, pz - cam.z));
            }
            case BEAM -> {
                halfY = (float) this.vec.length() * 0.5F;
                halfX = this.baseSize * scale * 0.5F;
                Vec3 mid = new Vec3(px - cam.x, py - cam.y, pz - cam.z).add(this.vec.scale(0.5D));
                px += this.vec.x * 0.5D;
                py += this.vec.y * 0.5D;
                pz += this.vec.z * 0.5D;
                this.faceAlongAxis(rotation, this.vec, mid);
            }
            default -> {
                rotation.set(camera.rotation());
                float r = Mth.lerp(partialTick, this.oRoll, this.roll);
                if (r != 0.0F) {
                    rotation.rotateZ(r);
                }
            }
        }

        int color = ARGB.colorFromFloat(Mth.clamp(alpha, 0.0F, 1.0F), this.red, this.green, this.blue);
        int light = this.additive ? LightCoordsUtil.FULL_BRIGHT : this.getLightCoords(partialTick);
        ((StretchedQuadParticleSink) state).lamplight$addStretched(
            this.getLayer(),
            (float) (px - cam.x), (float) (py - cam.y), (float) (pz - cam.z),
            rotation.x, rotation.y, rotation.z, rotation.w,
            halfX, halfY,
            this.getU0(), this.getU1(), this.getV0(), this.getV1(),
            color, light);
    }

    private void facePlane(final Quaternionf out, final Vec3 normal) {
        Vector3f n = normal.lengthSqr() < 1.0E-8D
            ? new Vector3f(0.0F, 1.0F, 0.0F)
            : new Vector3f((float) normal.x, (float) normal.y, (float) normal.z).normalize();
        Vector3f right = new Vector3f(0.0F, 1.0F, 0.0F).cross(n);
        if (right.lengthSquared() < 1.0E-6F) {
            right.set(1.0F, 0.0F, 0.0F);
        }
        right.normalize();
        Vector3f up = new Vector3f(n).cross(right).normalize();
        out.setFromNormalized(new Matrix3f(
            right.x, right.y, right.z,
            up.x, up.y, up.z,
            n.x, n.y, n.z));
    }

    private void faceAlongAxis(final Quaternionf out, final Vec3 axis, final Vec3 toQuadFromCamera) {
        Vector3f a = axis.lengthSqr() < 1.0E-8D
            ? new Vector3f(0.0F, 1.0F, 0.0F)
            : new Vector3f((float) axis.x, (float) axis.y, (float) axis.z).normalize();
        Vector3f toCam = new Vector3f((float) -toQuadFromCamera.x, (float) -toQuadFromCamera.y, (float) -toQuadFromCamera.z);
        if (toCam.lengthSquared() < 1.0E-8F) {
            toCam.set(0.0F, 0.0F, 1.0F);
        }
        toCam.normalize();
        Vector3f right = new Vector3f(a).cross(toCam);
        if (right.lengthSquared() < 1.0E-6F) {
            right.set(1.0F, 0.0F, 0.0F).cross(a);
            if (right.lengthSquared() < 1.0E-6F) {
                right.set(0.0F, 0.0F, 1.0F).cross(a);
            }
        }
        right.normalize();
        Vector3f normal = new Vector3f(right).cross(a).normalize();
        out.setFromNormalized(new Matrix3f(
            right.x, right.y, right.z,
            a.x, a.y, a.z,
            normal.x, normal.y, normal.z));
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return this.additive ? FxLayers.ADDITIVE : FxLayers.ALPHA;
    }

    public static class Provider implements ParticleProvider<FxParticleOptions> {
        private final SpriteSet sprites;

        public Provider(final SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(
            final FxParticleOptions options, final ClientLevel level,
            final double x, final double y, final double z,
            final double xAux, final double yAux, final double zAux, final RandomSource random
        ) {
            return new FxParticle(level, x, y, z, options, this.sprites);
        }
    }
}
