package com.aura.lamplight.cairn.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Outlines every nearby structure void for creative players, using the same shape the crosshair targets. */
public final class StructureVoidOverlay {
	private static final int RADIUS = 64;
	private static final int MAX_BOXES = 8192;
	private static final int SCAN_INTERVAL_TICKS = 4;
	private static final GizmoStyle STYLE = GizmoStyle.stroke(ARGB.colorFromFloat(1.0F, 1.0F, 0.75F, 0.75F));

	private static List<BlockPos> voids = List.of();
	private static ClientLevel scannedLevel;
	private static int ticksUntilScan;

	private StructureVoidOverlay() {
	}

	public static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		ClientLevel level = client.level;
		if (player == null || level == null || !player.isCreative()) {
			voids = List.of();
			scannedLevel = null;
			ticksUntilScan = 0;
			return;
		}
		if (level != scannedLevel || --ticksUntilScan <= 0) {
			voids = scan(level, player.blockPosition());
			scannedLevel = level;
			ticksUntilScan = SCAN_INTERVAL_TICKS;
		}
	}

	public static void emitGizmos() {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		ClientLevel level = client.level;
		if (player == null || level == null || level != scannedLevel || !player.isCreative()) {
			return;
		}
		CollisionContext context = CollisionContext.of(player);
		// Every void shares one shape, so it is resolved once per frame.
		VoxelShape shape = null;
		for (BlockPos pos : voids) {
			BlockState state = level.getBlockState(pos);
			if (!state.is(Blocks.STRUCTURE_VOID)) {
				continue; // broken or replaced since the last scan
			}
			if (shape == null) {
				shape = state.getShape(level, pos, context);
			}
			AABB box = shape.bounds().move(pos);
			// Nudge full boxes outward so their edges do not z-fight with neighbouring blocks.
			Gizmos.cuboid(player.isHolding(Items.STRUCTURE_VOID) ? box.inflate(0.002) : box, STYLE);
		}
	}

	private static List<BlockPos> scan(ClientLevel level, BlockPos center) {
		List<BlockPos> found = new ArrayList<>();
		int radiusSq = RADIUS * RADIUS;
		int minSectionY = Math.max(level.getMinSectionY(), SectionPos.blockToSectionCoord(center.getY() - RADIUS));
		int maxSectionY = Math.min(level.getMaxSectionY(), SectionPos.blockToSectionCoord(center.getY() + RADIUS));

		for (int cx = SectionPos.blockToSectionCoord(center.getX() - RADIUS); cx <= SectionPos.blockToSectionCoord(center.getX() + RADIUS); cx++) {
			for (int cz = SectionPos.blockToSectionCoord(center.getZ() - RADIUS); cz <= SectionPos.blockToSectionCoord(center.getZ() + RADIUS); cz++) {
				LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
				if (chunk == null) {
					continue;
				}
				for (int sy = minSectionY; sy <= maxSectionY; sy++) {
					LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(sy));
					if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(Blocks.STRUCTURE_VOID))) {
						continue;
					}
					for (int x = 0; x < 16; x++) {
						for (int y = 0; y < 16; y++) {
							for (int z = 0; z < 16; z++) {
								if (!section.getBlockState(x, y, z).is(Blocks.STRUCTURE_VOID)) {
									continue;
								}
								BlockPos pos = new BlockPos(
									SectionPos.sectionToBlockCoord(cx, x),
									SectionPos.sectionToBlockCoord(sy, y),
									SectionPos.sectionToBlockCoord(cz, z));
								if (pos.distSqr(center) <= radiusSq) {
									found.add(pos);
								}
							}
						}
					}
				}
			}
		}

		if (found.size() > MAX_BOXES) {
			found.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
			return List.copyOf(found.subList(0, MAX_BOXES));
		}
		return found;
	}
}
