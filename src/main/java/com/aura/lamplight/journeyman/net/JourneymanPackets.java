package com.aura.lamplight.journeyman.net;

import com.aura.lamplight.journeyman.Journeyman;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.ReforgeMenu;
import com.aura.lamplight.journeyman.skill.Attr;
import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.tree.AbilityTree;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AnvilMenu;

public final class JourneymanPackets {
	private JourneymanPackets() {
	}

	public record Allocate(int attribute, int amount) implements CustomPacketPayload {
		public static final Type<Allocate> TYPE = new Type<>(Journeyman.id("allocate"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Allocate> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, Allocate::attribute, ByteBufCodecs.VAR_INT, Allocate::amount, Allocate::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record Unlock(String nodeId) implements CustomPacketPayload {
		public static final Type<Unlock> TYPE = new Type<>(Journeyman.id("unlock"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Unlock> CODEC =
			StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Unlock::nodeId, Unlock::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record Respec() implements CustomPacketPayload {
		public static final Type<Respec> TYPE = new Type<>(Journeyman.id("respec"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Respec> CODEC = StreamCodec.unit(new Respec());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
	
	public record AnvilMode(boolean reforge) implements CustomPacketPayload {
		public static final Type<AnvilMode> TYPE = new Type<>(Journeyman.id("anvil_mode"));
		public static final StreamCodec<RegistryFriendlyByteBuf, AnvilMode> CODEC =
			StreamCodec.composite(ByteBufCodecs.BOOL, AnvilMode::reforge, AnvilMode::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.serverboundPlay().register(Allocate.TYPE, Allocate.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Unlock.TYPE, Unlock.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Respec.TYPE, Respec.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(AnvilMode.TYPE, AnvilMode.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(Allocate.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> {
				Attr[] attrs = Attr.values();
				if (JourneymanConfig.get().enabled && payload.attribute() >= 0 && payload.attribute() < attrs.length
					&& payload.amount() != 0 && payload.amount() >= -100 && payload.amount() <= 100) {
					if (payload.amount() > 0) {
						SkillManager.allocate(player, attrs[payload.attribute()], payload.amount());
					} else {
						SkillManager.deallocate(player, attrs[payload.attribute()], -payload.amount());
					}
				}
			});
		});
		ServerPlayNetworking.registerGlobalReceiver(Unlock.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> {
				if (!JourneymanConfig.get().enabled) {
					return;
				}
				AbilityTree.Check result = SkillManager.unlock(player, payload.nodeId());
				if (result != AbilityTree.Check.OK && result != AbilityTree.Check.UNKNOWN) {
					player.sendOverlayMessage(Component.translatable("journeyman.unlock.fail." + result.name().toLowerCase())
						.withStyle(ChatFormatting.RED));
				}
			});
		});
		ServerPlayNetworking.registerGlobalReceiver(Respec.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> SkillManager.selfRespec(player));
		});
		ServerPlayNetworking.registerGlobalReceiver(AnvilMode.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> {
				if (JourneymanConfig.get().enabled && player.containerMenu instanceof AnvilMenu menu && menu instanceof ReforgeMenu reforge) {
					reforge.lamplight$setReforge(payload.reforge());
				}
			});
		});
	}
}
