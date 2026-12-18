package com.aura.lamplight.folio.fx;

import com.aura.lamplight.folio.particle.FxParticleOptions;
import com.aura.lamplight.folio.spell.SpellSchool;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public abstract class Fx {

    public record Palette(int primary, int highlight, int deep) {
        public static final Palette ICE = new Palette(0x9FE8FF, 0xF2FDFF, 0x3F9FE0);
        public static final Palette LIGHTNING = new Palette(0x7FE8FF, 0xFFFFFF, 0x7B61FF);
        public static final Palette NATURE = new Palette(0x7ED957, 0xEAFFB8, 0x2F7D32);
        public static final Palette ARCANE = new Palette(0xB66DFF, 0xF3DEFF, 0x4B1A8C);
        public static final Palette FLAME = new Palette(0xFF9A2E, 0xFFF1A8, 0xD8321A);
        public static final Palette BLOOD = new Palette(0xD0121B, 0xFF7A7A, 0x5E0008);
        public static final Palette WIND = new Palette(0xDCF3F0, 0xFFFFFF, 0x7FD4C6);
        public static final Palette HOLY = new Palette(0xFFE27A, 0xFFFFFF, 0xFFB52E);

        public static Palette of(final SpellSchool school) {
            return switch (school) {
                case ICE -> ICE;
                case LIGHTNING -> LIGHTNING;
                case NATURE -> NATURE;
                case ARCANE -> ARCANE;
                case FLAME -> FLAME;
                case BLOOD -> BLOOD;
                case WIND -> WIND;
                case HOLY -> HOLY;
            };
        }
    }


    public abstract void emit(FxParticleOptions options, double x, double y, double z);

    public abstract RandomSource random();

    public static Fx on(final ServerLevel level) {
        return new Fx() {
            @Override
            public void emit(final FxParticleOptions options, final double x, final double y, final double z) {
                level.sendParticles(options, true, false, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }

            @Override
            public RandomSource random() {
                return level.getRandom();
            }
        };
    }

    public static int argb(final int rgb, final float alpha) {
        int a = Mth.clamp((int) (alpha * 255.0F + 0.5F), 0, 255);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public static int mix(final int a, final int b, final float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, aa = (a >>> 24) & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255, ba = (b >>> 24) & 255;
        int r = (int) Mth.lerp(t, ar, br), g = (int) Mth.lerp(t, ag, bg), bl = (int) Mth.lerp(t, ab, bb);
        int al = (int) Mth.lerp(t, aa == 0 ? 255 : aa, ba == 0 ? 255 : ba);
        return (al << 24) | (r << 16) | (g << 8) | bl;
    }

    private static int opaque(final int color) {
        return (color >>> 24) == 0 ? (color | 0xFF000000) : color;
    }


    public void glow(final Vec3 pos, final int color, final float size, final int life, final Vec3 velocity) {
        emit(new FxParticleOptions(FxKind.BILLBOARD, FxSprite.GLOW_SOFT, true, opaque(color), size, life, velocity, 0.0F),
            pos.x, pos.y, pos.z);
    }

    public void sprite(
        final FxSprite sprite, final Vec3 pos, final int color, final float size, final int life,
        final Vec3 velocity, final float gravity
    ) {
        emit(new FxParticleOptions(FxKind.BILLBOARD, sprite, true, opaque(color), size, life, velocity, gravity),
            pos.x, pos.y, pos.z);
    }

    public void tumble(
        final FxSprite sprite, final Vec3 pos, final int color, final float size, final int life,
        final Vec3 velocity, final float gravity, final boolean additive
    ) {
        emit(new FxParticleOptions(FxKind.TUMBLE, sprite, additive, opaque(color), size, life, velocity, gravity),
            pos.x, pos.y, pos.z);
    }

    public void puff(final Vec3 pos, final int color, final float size, final int life, final Vec3 velocity, final boolean additive) {
        emit(new FxParticleOptions(FxKind.PUFF, FxSprite.SMOKE, additive, opaque(color), size, life, velocity, 0.0F),
            pos.x, pos.y, pos.z);
    }

    public void spiral(
        final FxSprite sprite, final Vec3 pos, final Vec3 velocity, final float turnRate,
        final int color, final float size, final int life
    ) {
        emit(new FxParticleOptions(FxKind.SPIRAL, sprite, true, opaque(color), size, life, velocity, turnRate),
            pos.x, pos.y, pos.z);
    }

    public void streak(final Vec3 pos, final Vec3 velocity, final int color, final float width, final int life) {
        emit(new FxParticleOptions(FxKind.STREAK, FxSprite.BEAM_SOFT, true, opaque(color), width, life, velocity, 0.0F),
            pos.x, pos.y, pos.z);
    }

    public void ring(final Vec3 pos, final Vec3 normal, final int color, final float radius, final int life) {
        emit(new FxParticleOptions(FxKind.RING, FxSprite.RING_THIN, true, opaque(color), radius, life, normal, 0.0F),
            pos.x, pos.y, pos.z);
    }

    public void ring(
        final FxSprite sprite, final Vec3 pos, final Vec3 normal, final int color, final float radius, final int life
    ) {
        emit(new FxParticleOptions(FxKind.RING, sprite, true, opaque(color), radius, life, normal, 0.0F),
            pos.x, pos.y, pos.z);
    }

    public void glyph(final FxSprite sprite, final Vec3 pos, final Vec3 normal, final int color, final float radius, final int life) {
        emit(new FxParticleOptions(FxKind.GLYPH, sprite, true, opaque(color), radius, life, normal, 0.0F),
            pos.x, pos.y, pos.z);
    }

    public void flash(final Vec3 pos, final int color, final float size, final int life) {
        emit(new FxParticleOptions(FxKind.FLASH, FxSprite.GLOW_CORE, true, opaque(color), size, life, Vec3.ZERO, 0.0F),
            pos.x, pos.y, pos.z);
    }

    public void slash(final FxSprite sprite, final Vec3 pos, final Vec3 normal, final float roll, final int color, final float size, final int life) {
        emit(new FxParticleOptions(FxKind.SLASH, sprite, true, opaque(color), size, life, normal, roll),
            pos.x, pos.y, pos.z);
    }

    public void beam(final Vec3 from, final Vec3 to, final int color, final float width, final int life) {
        beam(FxSprite.BEAM_SOFT, from, to, color, width, life);
    }

    public void beam(final FxSprite sprite, final Vec3 from, final Vec3 to, final int color, final float width, final int life) {
        emit(new FxParticleOptions(FxKind.BEAM, sprite, true, opaque(color), width, life, to.subtract(from), 0.0F),
            from.x, from.y, from.z);
    }


    public void burst(final Vec3 pos, final int color, final float size) {
        flash(pos, 0xFFFFFFFF, size * 1.6F, 5);
        emit(new FxParticleOptions(FxKind.FLASH, FxSprite.STAR6, true, opaque(color), size * 2.4F, 8, Vec3.ZERO, 0.0F),
            pos.x, pos.y, pos.z);
        sparks(pos, 8 + (int) (size * 6.0F), 0.22D + size * 0.12D, color, 0.12F + size * 0.05F, 10 + (int) (size * 4.0F));
    }

    public void sparks(final Vec3 pos, final int count, final double speed, final int color, final float width, final int life) {
        RandomSource random = random();
        for (int i = 0; i < count; i++) {
            Vec3 dir = randomDirection(random).scale(speed * (0.5D + random.nextDouble() * 0.7D));
            streak(pos, dir, color, width, life - random.nextInt(Math.max(1, life / 3)));
        }
    }

    public void sparkCone(final Vec3 pos, final Vec3 axis, final double spread, final int count, final double speed, final int color, final float width, final int life) {
        RandomSource random = random();
        Vec3 forward = axis.normalize();
        for (int i = 0; i < count; i++) {
            Vec3 jitter = randomDirection(random).scale(spread);
            Vec3 dir = forward.add(jitter).normalize().scale(speed * (0.6D + random.nextDouble() * 0.6D));
            streak(pos, dir, color, width, life - random.nextInt(Math.max(1, life / 3)));
        }
    }

    public void bolt(final Vec3 from, final Vec3 to, final int color, final float width, final int life) {
        RandomSource random = random();
        Vec3 span = to.subtract(from);
        double length = span.length();
        if (length < 1.0E-3D) {
            return;
        }
        int segments = Mth.clamp((int) (length * 2.2D), 3, 40);
        Vec3 forward = span.normalize();
        Vec3 side = Math.abs(forward.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : forward.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
        Vec3 up = forward.cross(side).normalize();
        double wobble = Math.min(0.45D, length * 0.07D) + 0.08D;

        Vec3 previous = from;
        for (int i = 1; i <= segments; i++) {
            Vec3 next = from.add(span.scale(i / (double) segments));
            if (i < segments) {
                next = next.add(side.scale((random.nextDouble() - 0.5D) * 2.0D * wobble))
                    .add(up.scale((random.nextDouble() - 0.5D) * 2.0D * wobble));
            }
            beam(FxSprite.BEAM_BOLT, previous, next, color, width, life);
            beam(FxSprite.BEAM_SOFT, previous, next, mix(color, 0xFFFFFFFF, 0.3F), width * 3.2F, life);
            previous = next;
        }
        flash(from, color, width * 5.0F, life);
        flash(to, color, width * 6.0F, life);
    }

    public void aura(final Vec3 center, final double radius, final int count, final int color, final float size, final double rise) {
        RandomSource random = random();
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double r = radius * Math.sqrt(random.nextDouble());
            Vec3 at = center.add(Math.cos(angle) * r, random.nextDouble() * 0.2D, Math.sin(angle) * r);
            glow(at, color, size * (0.6F + random.nextFloat() * 0.8F), 14 + random.nextInt(14),
                new Vec3(0.0D, rise * (0.6D + random.nextDouble() * 0.8D), 0.0D));
        }
    }

    public void helix(final Vec3 base, final double height, final double radius, final int points, final int color, final float size) {
        for (int i = 0; i < points; i++) {
            double t = i / (double) Math.max(1, points - 1);
            double angle = t * Math.PI * 4.0D;
            glow(base.add(Math.cos(angle) * radius, t * height, Math.sin(angle) * radius), color, size, 10 + (i % 5),
                new Vec3(0.0D, 0.01D, 0.0D));
        }
    }

    public void column(final Vec3 base, final double height, final double radius, final int color, final int count) {
        RandomSource random = random();
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double r = radius * random.nextDouble();
            glow(base.add(Math.cos(angle) * r, random.nextDouble() * 0.3D, Math.sin(angle) * r), color,
                0.35F + random.nextFloat() * 0.35F, 12 + random.nextInt(14),
                new Vec3(0.0D, height / 18.0D * (0.7D + random.nextDouble() * 0.6D), 0.0D));
        }
        beam(base, base.add(0.0D, height, 0.0D), color, (float) radius * 1.2F, 8);
    }

    public void line(final Vec3 from, final Vec3 to, final double spacing, final int color, final float size, final int life) {
        Vec3 span = to.subtract(from);
        double length = span.length();
        int steps = Math.max(1, (int) (length / Math.max(0.05D, spacing)));
        for (int i = 0; i <= steps; i++) {
            glow(from.add(span.scale(i / (double) steps)), color, size, life, Vec3.ZERO);
        }
    }

    public void shockwave(final Vec3 pos, final int color, final float radius) {
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        ring(FxSprite.RING_SOFT, pos, up, color, radius, 10);
        ring(FxSprite.RING_THIN, pos, up, mix(color, 0xFFFFFFFF, 0.5F), radius * 0.8F, 8);
        flash(pos.add(0.0D, 0.2D, 0.0D), color, radius * 0.9F, 5);
    }

    public static Vec3 randomDirection(final RandomSource random) {
        double y = random.nextDouble() * 2.0D - 1.0D;
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double r = Math.sqrt(1.0D - y * y);
        return new Vec3(Math.cos(angle) * r, y, Math.sin(angle) * r);
    }
}
