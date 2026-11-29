package com.aura.lamplight.armory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BackSlotSwapPayload(int containerId, int slotIndex) implements CustomPacketPayload {
	public static final Type<BackSlotSwapPayload> TYPE = new Type<>(Armory.id("back_slot_swap"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BackSlotSwapPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, BackSlotSwapPayload::containerId,
			ByteBufCodecs.VAR_INT, BackSlotSwapPayload::slotIndex,
			BackSlotSwapPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
