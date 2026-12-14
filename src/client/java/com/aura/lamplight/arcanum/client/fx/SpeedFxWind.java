package com.aura.lamplight.arcanum.client.fx;

import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxKind;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.particle.FxParticleOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

final class SpeedFxWind {
    private static final float MAX_PER_TICK = 7.0F;
    private static final int LIFE_TICKS = 10;
    private static final int RGB = 0xEAF6FF;

    private SpeedFxWind() {
    }

    static void spawn(
        final Minecraft client,
        final LocalPlayer player,
        final Vec3 velocity,
        final float strength,
        final SpeedFxConfig config
    ) {
        if (!config.worldWind || client.level == null || client.particleEngine == null) {
            return;
        }

        float s = Mth.clamp(strength * config.clampedIntensity(), 0.0F, 1.5F);
        if (s < 0.12F) {
            return;
        }

        double speed = velocity.length();
        if (speed < 1.0E-3D) {
            return;
        }

        ParticleStatus status = client.options.particles().get();
        float density = status == ParticleStatus.ALL ? 1.0F : (status == ParticleStatus.DECREASED ? 0.55F : 0.25F);

        double expected = MAX_PER_TICK * s * s * density;
        RandomSource random = player.getRandom();
        int count = (int) expected;
        if (random.nextDouble() < expected - count) {
            count++;
        }
        if (count <= 0) {
            return;
        }

        Vec3 axis = velocity.scale(1.0D / speed);
        Vec3 reference = Math.abs(axis.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = axis.cross(reference).normalize();
        Vec3 up = right.cross(axis);

        Vec3 eye = player.getEyePosition();
        float length = 1.1F + 2.6F * Math.min(s, 1.2F);

        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double radius = 1.7D + Math.pow(random.nextDouble(), 0.8D) * 7.0D;

            double ahead = Mth.clamp(speed * LIFE_TICKS * 0.7D * (0.85D + 0.3D * random.nextDouble()), 4.0D, 28.0D);

            Vec3 position = eye
                .add(axis.scale(ahead))
                .add(right.scale(Math.cos(angle) * radius))
                .add(up.scale(Math.sin(angle) * radius));

            float width = 0.025F + 0.025F * random.nextFloat();
            float alpha = 0.35F + 0.40F * random.nextFloat();
            int life = LIFE_TICKS - 2 + random.nextInt(5);

            FxParticleOptions options = new FxParticleOptions(
                FxKind.WIND, FxSprite.BEAM_SOFT, true, Fx.argb(RGB, alpha), width, life, axis, length
            );
            client.particleEngine.createParticle(options, position.x, position.y, position.z, 0.0D, 0.0D, 0.0D);
        }
    }
}
