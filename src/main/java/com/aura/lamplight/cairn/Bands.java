package com.aura.lamplight.cairn;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

@SuppressWarnings("all")
public final class Bands {
	public static final int MIN = BandMath.MIN_BAND;
	public static final int MAX = BandMath.MAX_BAND;

	public static final AttachmentType<Integer> BAND = AttachmentRegistry.<Integer>builder()
		.persistent(Codec.INT)
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
		.buildAndRegister(Cairn.id("band"));

	private Bands() {
	}

	static void register() {
		Object ignored = BAND;
	}

	public static boolean hasBand(Entity entity) {
		return entity.getAttached(BAND) != null;
	}

	public static int getBand(Mob mob) {
		return getBand((Entity) mob);
	}

	public static int getBand(Entity entity) {
		Integer stored = entity.getAttached(BAND);
		return stored == null ? MIN : BandMath.clampBand(stored);
	}

	static void setBand(Mob mob, int band) {
		mob.setAttached(BAND, BandMath.clampBand(band));
	}
}
