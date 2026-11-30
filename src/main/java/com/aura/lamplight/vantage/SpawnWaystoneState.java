package com.aura.lamplight.vantage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class SpawnWaystoneState extends SavedData {

	private static final Codec<SpawnWaystoneState> CODEC = RecordCodecBuilder.create(instance ->
		instance.group(
			Codec.BOOL.optionalFieldOf("placed", false).forGetter(state -> state.placed)
		).apply(instance, SpawnWaystoneState::new)
	);

	public static final SavedDataType<SpawnWaystoneState> TYPE = new SavedDataType<>(
		Vantage.id("spawn_waystone"), SpawnWaystoneState::new, CODEC, null);

	private boolean placed;

	public SpawnWaystoneState() {
	}

	private SpawnWaystoneState(boolean placed) {
		this.placed = placed;
	}

	public static SpawnWaystoneState get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	public boolean isPlaced() {
		return placed;
	}

	public void markPlaced() {
		if (!placed) {
			placed = true;
			setDirty();
		}
	}
}