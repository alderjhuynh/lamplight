package com.aura.lamplight.folio.spell;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class BloodBondFx {
    private BloodBondFx() {}

    static final int TAUT = 0;
    static final int STRAINED = 1;
    static final int FAINT = 2;
    static final int PULSE = 3;

    static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(0xB3142A, 1.0F);
    static final DustParticleOptions DARK_DUST = new DustParticleOptions(0x4A0612, 1.4F);
    private static final DustParticleOptions THREAD_DUST = new DustParticleOptions(0xB01A2E, 1.75F);
    private static final DustParticleOptions STRAINED_DUST = new DustParticleOptions(0xFF3B30, 1.35F);
    private static final DustParticleOptions FAINT_DUST = new DustParticleOptions(0x8E1424, 1.3F);
    private static final DustParticleOptions PULSE_DUST = new DustParticleOptions(0xFF5A4A, 2.4F);
    private static final DustParticleOptions SNAP_DUST = new DustParticleOptions(0x9E2432, 1.2F);

    private static final double SPACING = 0.32D;
    private static final double FAINT_SPACING = 0.5D;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    static void thread(final ServerLevel level, final Entity from, final Entity to, final int mode) {
        Vec3 a = anchor(from);
        Vec3 b = anchor(to);
        double length = a.distanceTo(b);
        double spacing = mode == FAINT ? FAINT_SPACING : SPACING;
        int points = Mth.clamp((int) (length / spacing), 2, 160);
        double sag = mode == STRAINED ? length * 0.015D : Math.min(0.7D, length * 0.06D);
        double time = level.getGameTime();
        Vec3 side = b.subtract(a).cross(UP);
        Vec3 sideDir = side.lengthSqr() < 1.0E-6D ? Vec3.ZERO : side.normalize();
        ParticleOptions dust = switch (mode) {
            case STRAINED -> STRAINED_DUST;
            case FAINT -> FAINT_DUST;
            case PULSE -> PULSE_DUST;
            default -> THREAD_DUST;
        };
        for (int i = 0; i <= points; i++) {
            double t = i / (double) points;
            double arch = Math.sin(t * Math.PI);
            double wobble = Math.sin(time * 0.3D + t * 10.0D) * 0.045D * arch;
            Vec3 at = a.lerp(b, t).add(sideDir.scale(wobble)).add(0.0D, wobble * 0.4D - sag * arch, 0.0D);
            level.sendParticles(dust, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    static void snapThread(final ServerLevel level, final Entity from, final Entity to) {
        Vec3 a = anchor(from);
        Vec3 b = anchor(to);
        Vec3 middle = a.lerp(b, 0.5D);
        double length = a.distanceTo(b);
        int points = Mth.clamp((int) (length / SPACING), 2, 160);
        RandomSource random = level.getRandom();
        for (int i = 0; i <= points; i++) {
            double t = i / (double) points;
            Vec3 at = a.lerp(b, t).add(0.0D, -Math.sin(t * Math.PI) * Math.min(0.7D, length * 0.06D), 0.0D);
            Vec3 away = at.subtract(middle);
            Vec3 recoil = away.lengthSqr() < 1.0E-6D ? Vec3.ZERO : away.normalize().scale(0.06D);
            level.sendParticles(SNAP_DUST, false, false, at.x, at.y, at.z, 0,
                recoil.x + (random.nextDouble() - 0.5D) * 0.08D,
                -0.12D + (random.nextDouble() - 0.5D) * 0.06D,
                recoil.z + (random.nextDouble() - 0.5D) * 0.08D, 1.0D);
        }
    }

    static void mark(final ServerLevel level, final Entity at) {
        Vec3 chest = anchor(at);
        level.sendParticles(ParticleTypes.CRIMSON_SPORE, at.getX(), chest.y, at.getZ(), 14,
            at.getBbWidth() * 0.45D, at.getBbHeight() * 0.28D, at.getBbWidth() * 0.45D, 0.02D);
        level.sendParticles(PULSE_DUST, at.getX(), chest.y, at.getZ(), 8,
            at.getBbWidth() * 0.35D, at.getBbHeight() * 0.25D, at.getBbWidth() * 0.35D, 0.03D);
    }

    static void pins(final ServerLevel level, final Entity target, final int count) {
        RandomSource random = level.getRandom();
        Vec3 heart = anchor(target);
        double reach = target.getBbWidth() * 0.5D + 1.0D;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            Vec3 out = new Vec3(Math.cos(angle), random.nextDouble() * 0.8D - 0.2D, Math.sin(angle)).normalize();
            for (int step = 0; step < 4; step++) {
                Vec3 at = heart.add(out.scale(reach - step * 0.3D));
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, at.x, at.y, at.z, 1, 0.015D, 0.015D, 0.015D, 0.0D);
            }
        }
    }

    static void splash(final ServerLevel level, final Entity at, final int count) {
        level.sendParticles(BLOOD_DUST, at.getX(), at.getY(0.6D), at.getZ(), count,
            at.getBbWidth() * 0.4D, at.getBbHeight() * 0.25D, at.getBbWidth() * 0.4D, 0.0D);
    }

    static void circle(final ServerLevel level, final Vec3 center, final double radius, final ParticleOptions dust) {
        int points = (int) Math.ceil(radius * 14.0D);
        for (int i = 0; i < points; i++) {
            double angle = i * Math.PI * 2.0D / points;
            Vec3 at = center.add(Math.cos(angle) * radius, 0.08D, Math.sin(angle) * radius);
            level.sendParticles(dust, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static Vec3 anchor(final Entity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.6D, 0.0D);
    }
}
