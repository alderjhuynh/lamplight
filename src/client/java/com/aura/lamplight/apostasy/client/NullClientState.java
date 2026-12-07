package com.aura.lamplight.apostasy.client;

import com.aura.lamplight.apostasy.NullDimension;
import net.minecraft.client.Minecraft;

public final class NullClientState {
	private NullClientState() {
	}

	public static boolean inside() {
		Minecraft client = Minecraft.getInstance();
		return client != null && NullDimension.is(client.level);
	}
}
