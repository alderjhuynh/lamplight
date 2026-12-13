package com.aura.lamplight.harbinger.client;

import com.aura.lamplight.harbinger.registry.HarbingerEntities;
import com.aura.lamplight.harbinger.registry.HarbingerParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

public class HarbingerClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(SandwormModelLayers.HEAD, SandwormModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(SandwormModelLayers.SEGMENT, SandwormSegmentModel::createBodyLayer);
		EntityRendererRegistry.register(HarbingerEntities.SANDWORM, SandwormRenderer::new);
		ParticleProviderRegistry.getInstance().register(HarbingerParticles.SAND_BURST, SandBurstParticle.Provider::new);
	}
}
