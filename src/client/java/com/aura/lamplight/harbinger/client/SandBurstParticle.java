package com.aura.lamplight.harbinger.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class SandBurstParticle extends SingleQuadParticle {
	protected SandBurstParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites) {
		super(level, x, y, z, 0.0, 0.0, 0.0, sprites.first());
		this.xd = xa;
		this.yd = Math.abs(ya) + 0.25 + this.random.nextFloat() * 0.4;
		this.zd = za;
		this.quadSize = 0.12F + this.random.nextFloat() * 0.18F;
		this.lifetime = 30 + this.random.nextInt(25);
		this.gravity = 0.7F;
		this.friction = 0.96F;
		this.hasPhysics = true;
	}

	@Override
	public SingleQuadParticle.Layer getLayer() {
		return SingleQuadParticle.Layer.OPAQUE;
	}

	@Override
	public void tick() {
		super.tick();
		this.quadSize *= 0.99F;
	}

	public static class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(
				SimpleParticleType options, ClientLevel level, double x, double y, double z,
				double xAux, double yAux, double zAux, RandomSource random) {
			return new SandBurstParticle(level, x, y, z, xAux, yAux, zAux, this.sprites);
		}
	}
}
