package com.aura.lamplight.puppeteer.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class EmoteParticle extends SingleQuadParticle {

    private final float gravityPerTick;
    private final float drag;
    private final int maxLifetime;
    private int age;

    EmoteParticle(
        final ClientLevel level,
        final double x, final double y, final double z,
        final double xd, final double yd, final double zd,
        final TextureAtlasSprite sprite,
        final float quadSize,
        final int lifetimeTicks,
        final float gravityPerTick,
        final float drag,
        final RandomSource random
    ) {
        super(level, x, y, z, xd, yd, zd, sprite);
        this.quadSize = quadSize * (0.85F + random.nextFloat() * 0.3F);
        this.maxLifetime = Math.max(1, (int) (lifetimeTicks * (0.8F + random.nextFloat() * 0.4F)));
        this.lifetime = this.maxLifetime;
        this.gravityPerTick = gravityPerTick;
        this.drag = drag;
        this.roll = random.nextFloat() * 6.2831855F;
        this.setAlpha(0.0F);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (--this.lifetime <= 0) {
            this.remove();
            return;
        }
        this.age++;
        this.yd += this.gravityPerTick;
        this.move(this.xd, this.yd, this.zd);
        this.xd *= this.drag;
        this.yd *= this.drag;
        this.zd *= this.drag;
        float fadeIn = Math.min(1.0F, this.age / 6.0F);
        float fadeOut = Math.min(1.0F, this.lifetime / 8.0F);
        this.setAlpha(Math.min(fadeIn, fadeOut));
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.bySprite(this.sprite);
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final float quadSize;
        private final int lifetimeTicks;
        private final float gravityPerTick;
        private final float drag;

        public Provider(
            final SpriteSet sprites,
            final float quadSize,
            final int lifetimeTicks,
            final float gravityPerTick,
            final float drag
        ) {
            this.sprites = sprites;
            this.quadSize = quadSize;
            this.lifetimeTicks = lifetimeTicks;
            this.gravityPerTick = gravityPerTick;
            this.drag = drag;
        }

        @Override
        public Particle createParticle(
            final SimpleParticleType options,
            final ClientLevel level,
            final double x, final double y, final double z,
            final double xAux, final double yAux, final double zAux,
            final RandomSource random
        ) {
            return new EmoteParticle(level, x, y, z, xAux, yAux, zAux,
                this.sprites.get(random), this.quadSize, this.lifetimeTicks,
                this.gravityPerTick, this.drag, random);
        }
    }
}
