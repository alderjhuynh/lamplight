package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.Journeyman;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class JourneymanComponents {
	public static final DataComponentType<GearQuality> QUALITY = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		Journeyman.id("quality"),
		DataComponentType.<GearQuality>builder()
			.persistent(GearQuality.CODEC)
			.networkSynchronized(GearQuality.STREAM_CODEC)
			.build());

	private JourneymanComponents() {
	}

	public static void initialize() {
		Journeyman.LOGGER.info("Registered Journeyman data components");
	}
}
