package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.CastingStatePayload;
import com.aura.lamplight.folio.DragonbladeStatePayload;
import com.aura.lamplight.folio.MulticastBarPayload;
import com.aura.lamplight.folio.SpellCooldownPayload;
import com.aura.lamplight.folio.entity.ModEntityTypes;
import com.aura.lamplight.folio.client.module.FolioClientModules;
import com.aura.lamplight.folio.menu.FolioMenus;
import com.aura.lamplight.folio.particle.ModParticles;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;

public class FolioClient implements ClientModInitializer {
	private static boolean castKeyWasDown;

	@Override
	public void onInitializeClient() {
		EntityRenderers.register(ModEntityTypes.FIREBALL, NoopRenderer::new);
		EntityRenderers.register(ModEntityTypes.BLOOD_THRALL, ZombieRenderer::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.FLAME_CHARGE, FlameOrbParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.BLASTWAVE, BlastwaveParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.GROUND_WAVE, GroundWaveParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.FIERY_SMOKE, FierySmokeParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.FLAME_STRIKE, FlameStrikeParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.SHIELD, ShieldParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.GALEFIST, GalefistParticle.Provider::new);
		ParticleProviderRegistry.getInstance().register(ModParticles.FX, com.aura.lamplight.folio.client.fx.FxParticle.Provider::new);
		com.aura.lamplight.folio.client.fx.FxLayers.init();
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
			com.aura.lamplight.folio.Folio.id("dragonblade_vignette"), new DragonbladeVignette());
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
			com.aura.lamplight.folio.Folio.id("spellbook_hud"), new SpellbookHud());

		MenuScreens.register(FolioMenus.SPELLBOOK, SpellbookScreen::new);
		FolioKeys.initialize();
		FolioClientModules.init();
		com.aura.lamplight.folio.client.fx.HullBeams.init();
		com.aura.lamplight.folio.client.fx.LightningArcs.init();
		com.aura.lamplight.folio.client.fx.EntityFxClient.init();
		com.aura.lamplight.folio.client.fx.TargetLockClient.init();
		SpellAimClient.init();
		com.aura.lamplight.folio.client.warlock.WarlockClient.initialize();

		ClientPlayNetworking.registerGlobalReceiver(DragonbladeStatePayload.TYPE, (payload, context) -> {
			context.client().execute(() -> DragonbladeVignette.setActive(payload.active(), payload.range()));
		});
		ClientPlayNetworking.registerGlobalReceiver(CastingStatePayload.TYPE, (payload, context) -> {
			context.client().execute(() -> SpellbookClientState.applyCasting(payload));
		});
		ClientPlayNetworking.registerGlobalReceiver(com.aura.lamplight.folio.CastGesturePayload.TYPE, (payload, context) -> {
			context.client().execute(() -> {
				net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.tryParse(payload.spell());
				com.aura.lamplight.folio.spell.Spell spell = id == null ? null : com.aura.lamplight.folio.spell.Spells.byId(id);
				if (spell != null) {
					com.aura.lamplight.puppeteer.fpanims.CastAnimator.trigger(spell.pose(), payload.stage(), payload.holdTicks());
				}
			});
		});
		ClientPlayNetworking.registerGlobalReceiver(SpellCooldownPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> SpellbookClientState.applyCooldown(payload));
		});
		ClientPlayNetworking.registerGlobalReceiver(MulticastBarPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> MulticastBarClientState.apply(payload));
		});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
			(handler, client) -> MulticastBarClientState.reset());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			SpellbookClientState.refresh(client);
			SpellbookClientState.tick();
			SpellAimClient.tick(client);
			if (client.player == null) {
				castKeyWasDown = false;
				return;
			}

			boolean castDown = FolioKeys.CAST.isDown();
			Screen screen = client.gui.screen();
			if (SpellbookClientState.isHoldingCast() && (screen != null || !castDown)) {
				SpellbookClientState.releaseCast();
			}
			if (screen != null) {
				while (FolioKeys.WHEEL.consumeClick()) {
				}
				while (FolioKeys.CAST.consumeClick()) {
				}
				castKeyWasDown = castDown;
				return;
			}
			if (!SpellbookClientState.hasSpellbook()) {
				while (FolioKeys.CAST.consumeClick()) {
				}
				castKeyWasDown = castDown;
				return;
			}

			boolean wheelClicked = FolioKeys.WHEEL.consumeClick();
			boolean castClicked = false;
			while (FolioKeys.CAST.consumeClick()) {
				castClicked = true;
			}

			if (wheelClicked) {
				if (FolioKeys.WHEEL.isDown()) {
					client.gui.setScreen(new SpellWheelScreen());
				}
			} else if (castClicked && !castKeyWasDown) {
				SpellbookClientState.castSelectedHeld();
				if (!castDown) {
					SpellbookClientState.releaseCast();
				}
			}
			castKeyWasDown = castDown;
		});
	}
}
