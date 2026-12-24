package com.aura.lamplight.journeyman.gear;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public record GearQuality(Quality tier, String maker, @Nullable UUID makerId, boolean refined, boolean hardened) {
	public static final Codec<GearQuality> CODEC = CompoundTag.CODEC.xmap(GearQuality::fromTag, GearQuality::toTag);
	public static final StreamCodec<io.netty.buffer.ByteBuf, GearQuality> STREAM_CODEC =
		ByteBufCodecs.COMPOUND_TAG.map(GearQuality::fromTag, GearQuality::toTag);

	public static GearQuality plain() {
		return new GearQuality(Quality.PLAIN, "", null, false, false);
	}

	public boolean hasMaker() {
		return !maker.isEmpty();
	}

	public GearQuality withTier(final Quality newTier) {
		return new GearQuality(newTier, maker, makerId, refined, hardened);
	}

	public GearQuality refinedTo(final Quality newTier, final String refinerName, final UUID refinerId) {
		boolean claim = !hasMaker();
		return new GearQuality(newTier, claim ? refinerName : maker, claim ? refinerId : makerId, true, hardened);
	}

	private static GearQuality fromTag(final CompoundTag tag) {
		UUID id = null;
		String raw = tag.getStringOr("maker_id", "");
		if (!raw.isEmpty()) {
			try {
				id = UUID.fromString(raw);
			} catch (IllegalArgumentException ignored) {
				id = null;
			}
		}
		return new GearQuality(
			Quality.byId(tag.getStringOr("tier", "plain")),
			tag.getStringOr("maker", ""),
			id,
			tag.getBooleanOr("refined", false),
			tag.getBooleanOr("hardened", false) || tag.getDoubleOr("bonus_durability", 0.0) > 0.0);
	}

	private static CompoundTag toTag(final GearQuality q) {
		CompoundTag tag = new CompoundTag();
		tag.putString("tier", q.tier.id());
		if (!q.maker.isEmpty()) {
			tag.putString("maker", q.maker);
		}
		if (q.makerId != null) {
			tag.putString("maker_id", q.makerId.toString());
		}
		tag.putBoolean("refined", q.refined);
		if (q.hardened) {
			tag.putBoolean("hardened", true);
		}
		return tag;
	}
}
