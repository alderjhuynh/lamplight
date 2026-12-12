package com.aura.lamplight.journeyman.xp;

import com.aura.lamplight.journeyman.Journeyman;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.Entity;

public final class MobOrigin {
	public static final AttachmentType<Boolean> FROM_SPAWNER = AttachmentRegistry.<Boolean>builder()
		.persistent(Codec.BOOL)
		.buildAndRegister(Journeyman.id("from_spawner"));

	private MobOrigin() {
	}

	public static void initialize() {
		Journeyman.LOGGER.info("Mob origin tracking ready");
	}

	public static boolean fromSpawner(final Entity entity) {
		return Boolean.TRUE.equals(entity.getAttached(FROM_SPAWNER));
	}

	public static void markSpawner(final Entity entity) {
		entity.setAttached(FROM_SPAWNER, Boolean.TRUE);
	}
}
