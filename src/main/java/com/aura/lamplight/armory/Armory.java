package com.aura.lamplight.armory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Armory implements ModInitializer {
	public static final String MOD_ID = "lamplight";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	@SuppressWarnings("all")
	public void onInitialize() {
		// force attachment registration
		Object ignored = BackSlotAttachments.BACK_STACK;
		Object ignored2 = ArmorVisibility.VISIBILITY;
		Object ignored3 = ArmorVisibility.LAST_HURT;
		Object ignored4 = ArmorLoadouts.DATA;

		ModDataComponents.initialize();
		ArmorySounds.initialize();
		ArmoryEntityTypes.initialize();
		ServerLivingEntityEvents.AFTER_DAMAGE.register(ArmorVisibility::onDamage);
		TwoHanded.register();
		DualWielded.register();
		ModItems.register();
		RapierCombat.register();
		ArmorLoadoutsCommand.initialize();
		PayloadTypeRegistry.serverboundPlay().register(DrawSheathPayload.TYPE, DrawSheathPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DrawSheathPayload.TYPE, (payload, context) -> {
			context.server().execute(() -> {
				ServerPlayer player = context.player();
				if (player.isSpectator()) {
					return;
				}
				if (payload.hold()) {
					if (BackSlotAttachments.getBackStack(player).isEmpty()) {
						return;
					}
					BackSlotAttachments.setHolding(player, true);
				} else {
					BackSlotAttachments.setHolding(player, false);
				}
			});
		});

		PayloadTypeRegistry.serverboundPlay().register(BackSlotSwapPayload.TYPE, BackSlotSwapPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(BackSlotSwapPayload.TYPE, (payload, context) -> {
			context.server().execute(() -> BackSlotSwap.handle(context.player(), payload.containerId(), payload.slotIndex()));
		});

		PayloadTypeRegistry.serverboundPlay().register(LoadoutSwitchPayload.TYPE, LoadoutSwitchPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(LoadoutSwitchPayload.TYPE, (payload, context) -> {
			context.server().execute(() -> {
				ServerPlayer player = context.player();
				if (player.isSpectator()) {
					return;
				}
				ArmorLoadouts.activate(player, payload.index());
			});
		});

		PayloadTypeRegistry.serverboundPlay().register(ArmorVisibilityTogglePayload.TYPE, ArmorVisibilityTogglePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ArmorVisibilityTogglePayload.TYPE, (payload, context) -> {
			context.server().execute(() -> {
				ServerPlayer player = context.player();
				if (player.isSpectator()) {
					return;
				}
				int bit = payload.bit();
				if (Integer.bitCount(bit) != 1 || (bit & ArmorVisibility.ALL) == 0 || (bit & ~ArmorVisibility.ALL) != 0) {
					return;
				}
				ArmorVisibility.toggle(player, bit);
			});
		});

		LOGGER.info("Armory loaded.");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
