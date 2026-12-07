package com.aura.lamplight.apostasy.cataclysm;

import com.aura.lamplight.apostasy.Apostasy;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class CataclysmState extends SavedData {
	public static final SavedDataType<CataclysmState> TYPE = new SavedDataType<>(
		Apostasy.id("cataclysm"), CataclysmState::new, CataclysmSnapshot.CODEC.xmap(CataclysmState::new, CataclysmState::snapshot), null);

	private CataclysmSnapshot snapshot;

	public CataclysmState() {
		this(CataclysmSnapshot.NONE);
	}

	private CataclysmState(CataclysmSnapshot snapshot) {
		this.snapshot = snapshot;
	}

	public static CataclysmState get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	public CataclysmSnapshot snapshot() {
		return this.snapshot;
	}

	public void set(CataclysmSnapshot snapshot) {
		this.snapshot = snapshot;
		this.setDirty();
	}
}
