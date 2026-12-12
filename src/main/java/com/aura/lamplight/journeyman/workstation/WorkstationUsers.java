package com.aura.lamplight.journeyman.workstation;

import com.aura.lamplight.journeyman.Journeyman;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public final class WorkstationUsers {
	private static final AttachmentType<String> LAST_USER = AttachmentRegistry.<String>builder()
		.persistent(Codec.STRING)
		.buildAndRegister(Journeyman.id("last_user"));

	private WorkstationUsers() {
	}

	public static void initialize() {
		Journeyman.LOGGER.info("Workstation user tracking ready");
	}

	public static void record(final BlockEntity entity, final ServerPlayer player) {
		entity.setAttached(LAST_USER, player.getUUID().toString());
	}

	public static @Nullable ServerPlayer user(final BlockEntity entity, final @Nullable MinecraftServer server) {
		if (server == null) {
			return null;
		}
		String raw = entity.getAttached(LAST_USER);
		if (raw == null) {
			return null;
		}
		try {
			return server.getPlayerList().getPlayer(UUID.fromString(raw));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
