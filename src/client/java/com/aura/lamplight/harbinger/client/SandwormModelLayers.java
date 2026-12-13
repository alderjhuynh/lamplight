package com.aura.lamplight.harbinger.client;

import com.aura.lamplight.harbinger.Harbinger;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class SandwormModelLayers {
	public static final ModelLayerLocation HEAD = new ModelLayerLocation(Harbinger.id("sandworm"), "main");
	public static final ModelLayerLocation SEGMENT = new ModelLayerLocation(Harbinger.id("sandworm"), "segment");

	private SandwormModelLayers() {
	}
}
