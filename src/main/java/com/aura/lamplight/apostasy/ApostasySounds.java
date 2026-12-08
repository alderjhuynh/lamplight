package com.aura.lamplight.apostasy;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public final class ApostasySounds {
	private ApostasySounds() {
	}

	public static final SoundEvent NULL_LOOP = register("ambient.null.loop");
	public static final SoundEvent ABYSS_QUAKE = register("ambient.null.abyss_quake");
	public static final SoundEvent SUN_EXPLODED = register("cataclysm.sun_exploded");
	public static final SoundEvent RIFT_AMBIENT = register("cataclysm.rift_ambient");
	public static final SoundEvent RIFT_AMBIENT2 = register("cataclysm.rift_ambient2");
	public static final SoundEvent GOD_WHISPER = register("ambient.null.god_whisper");
	public static final SoundEvent GOD_BELLS = register("ambient.god.bells");
	public static final SoundEvent GOD_GLITCH = register("ambient.god.glitch");

	private static SoundEvent register(String path) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, Apostasy.id(path),
			SoundEvent.createVariableRangeEvent(Apostasy.id(path)));
	}

	public static void register() {
		Apostasy.LOGGER.info("Registering apostasy sounds");
	}
}
