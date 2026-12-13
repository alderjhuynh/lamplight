package com.aura.lamplight.armory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record LoadoutSwitchPayload(int index) implements CustomPacketPayload {
	public static final Type<LoadoutSwitchPayload> TYPE = new Type<>(Armory.id("loadout_switch"));
	public static final StreamCodec<RegistryFriendlyByteBuf, LoadoutSwitchPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, LoadoutSwitchPayload::index,
			LoadoutSwitchPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
