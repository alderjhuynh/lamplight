package com.aura.lamplight.journeyman.xp;

import com.aura.lamplight.journeyman.Journeyman;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.List;

public final class PlacedBlocks {
	private static final AttachmentType<LongOpenHashSet> PLACED = AttachmentRegistry.<LongOpenHashSet>builder()
		.persistent(Codec.LONG.listOf().xmap(
			list -> new LongOpenHashSet(list),
			set -> {
				List<Long> out = new ArrayList<>(set.size());
				set.forEach(v -> out.add(v));
				return out;
			}))
		.initializer(LongOpenHashSet::new)
		.buildAndRegister(Journeyman.id("placed_blocks"));

	private PlacedBlocks() {
	}

	public static void initialize() {
		Journeyman.LOGGER.info("Placed-block tracking ready");
	}

	/** Records the block at {@code pos} as player-placed, if it would give XP. */
	public static void markPlaced(final ServerLevel level, final BlockPos pos) {
		XpTable.BlockXp xp = XpTable.block(level.getBlockState(pos), level, pos);
		if (xp == null || !xp.trackPlaced()) {
			return;
		}
		LevelChunk chunk = level.getChunkAt(pos);
		chunk.getAttachedOrCreate(PLACED).add(pos.asLong());
		chunk.markUnsaved();
	}

	/** True (and forgets the block) if the block at {@code pos} was player-placed. */
	public static boolean consume(final ServerLevel level, final BlockPos pos) {
		LevelChunk chunk = level.getChunkAt(pos);
		LongOpenHashSet set = chunk.getAttached(PLACED);
		if (set == null || set.isEmpty()) {
			return false;
		}
		boolean removed = set.remove(pos.asLong());
		if (removed) {
			chunk.markUnsaved();
		}
		return removed;
	}

	/** Non-destructive check (used by Veinmining etc. before a block is broken). */
	public static boolean isPlaced(final ServerLevel level, final BlockPos pos) {
		LongOpenHashSet set = level.getChunkAt(pos).getAttached(PLACED);
		return set != null && set.contains(pos.asLong());
	}
}
