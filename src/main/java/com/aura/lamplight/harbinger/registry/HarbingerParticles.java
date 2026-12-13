package com.aura.lamplight.harbinger.registry;

import com.aura.lamplight.harbinger.Harbinger;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class HarbingerParticles {
	/** Spray of sand thrown up when a boss erupts from the ground. Placeholder sprite for now. */
	public static final SimpleParticleType SAND_BURST = Registry.register(
			BuiltInRegistries.PARTICLE_TYPE, Harbinger.id("sand_burst"), FabricParticleTypes.simple());

	private HarbingerParticles() {
	}

	public static void init() {
	}
}
