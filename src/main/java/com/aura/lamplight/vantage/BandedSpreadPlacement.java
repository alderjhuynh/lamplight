package com.aura.lamplight.vantage;

import com.aura.lamplight.cairn.BandMath;
import com.aura.lamplight.cairn.CairnConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

public final class BandedSpreadPlacement extends RandomSpreadStructurePlacement {
	public static final MapCodec<BandedSpreadPlacement> CODEC = RecordCodecBuilder.<BandedSpreadPlacement>mapCodec(
		i -> i.group(
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("salt").forGetter(p -> p.salt()),
			ExclusionZone.CODEC.optionalFieldOf("exclusion_zone").forGetter(p -> p.exclusionZone()),
			Codec.intRange(0, 4096).fieldOf("spacing").forGetter(p -> p.spacing()),
			Codec.intRange(0, 4096).fieldOf("separation").forGetter(p -> p.separation()),
			Codec.intRange(BandMath.MIN_BAND, BandMath.MAX_BAND).fieldOf("min_band").forGetter(p -> p.minBand)
		).apply(i, BandedSpreadPlacement::new)
	).validate(p -> p.spacing() <= p.separation()
		? DataResult.error(() -> "Spacing has to be larger than separation")
		: DataResult.success(p));

	private static final StructurePlacementType<BandedSpreadPlacement> TYPE = () -> CODEC;

	private static volatile MinecraftServer server;

	private final int minBand;

	private BandedSpreadPlacement(int salt, Optional<ExclusionZone> exclusionZone, int spacing, int separation, int minBand) {
		super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, salt, exclusionZone, spacing, separation, RandomSpreadType.LINEAR);
		this.minBand = minBand;
	}

	static void register() {
		Registry.register(BuiltInRegistries.STRUCTURE_PLACEMENT, Vantage.id("banded_spread"), TYPE);
		ServerLifecycleEvents.SERVER_STARTING.register(starting -> server = starting);
		ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> server = null);
	}

	@Override
	public boolean applyAdditionalChunkRestrictions(int sourceX, int sourceZ, long levelSeed) {
		return super.applyAdditionalChunkRestrictions(sourceX, sourceZ, levelSeed) && inBand(sourceX, sourceZ);
	}

	private boolean inBand(int chunkX, int chunkZ) {
		MinecraftServer current = server;
		if (current == null) {
			return false;
		}
		BlockPos spawn = current.getRespawnData().pos();
		double dx = SectionPos.sectionToBlockCoord(chunkX, 8) - spawn.getX();
		double dz = SectionPos.sectionToBlockCoord(chunkZ, 8) - spawn.getZ();
		return BandMath.ringBand(Math.sqrt(dx * dx + dz * dz), CairnConfig.get().ringEdges) >= minBand;
	}

	@Override
	public StructurePlacementType<?> type() {
		return TYPE;
	}
}
