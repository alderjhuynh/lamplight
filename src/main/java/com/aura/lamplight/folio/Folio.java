package com.aura.lamplight.folio;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.aura.lamplight.folio.component.ModDataComponents;
import com.aura.lamplight.folio.effect.FolioEffectSystem;
import com.aura.lamplight.folio.entity.ModEntityTypes;
import com.aura.lamplight.folio.item.FolioCreativeTab;
import com.aura.lamplight.folio.item.ModItems;
import com.aura.lamplight.folio.menu.FolioMenus;
import com.aura.lamplight.folio.server.DragonbladeHandler;
import com.aura.lamplight.folio.server.FolioBossBars;
import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.GalefistHandler;
import com.aura.lamplight.folio.server.ShieldHandler;
import com.aura.lamplight.folio.server.FlameStrikeHandler;
import com.aura.lamplight.folio.sound.FolioSounds;
import com.aura.lamplight.folio.module.FolioModules;
import com.aura.lamplight.folio.server.TimedBuffs;
import com.aura.lamplight.folio.spell.Spells;
import com.aura.lamplight.folio.attribute.FolioAttributes;
import com.aura.lamplight.folio.particle.ModParticles;
import com.aura.lamplight.folio.temporal.TemporalFields;
import com.aura.lamplight.folio.trade.FolioTrades;

public class Folio implements ModInitializer {
	public static final String MOD_ID = "lamplight";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("folio registered");
		ModDataComponents.initialize();
		FolioMenus.initialize();
		DragonbladeStatePayload.initialize();
		PhantomSlashPayload.initialize();
		BloodhoundPayload.initialize();
		CrimsonStepPayload.initialize();
		BloodArtPayload.initialize();
		DragonbladeTeleportRequestPayload.initialize();
		CastSpellPayload.initialize();
		ReleaseSpellPayload.initialize();
		AimUpdatePayload.initialize();
		TargetLockPayload.initialize();
		SelectSpellPayload.initialize();
		OpenSpellbookPayload.initialize();
		CastingStatePayload.initialize();
		CastGesturePayload.initialize();
		com.aura.lamplight.folio.fx.HullBeamPayload.initialize();
		com.aura.lamplight.folio.fx.LightningArcPayload.initialize();
		SpellCooldownPayload.initialize();
		MulticastBarPayload.initialize();
		FlameStrikeSwingPayload.initialize();
		com.aura.lamplight.folio.spellwriting.SpellwritingModePayload.initialize();
		com.aura.lamplight.folio.fx.EntityFx.initialize();
		ModParticles.register();
		FolioAttributes.initialize();
		ModEntityTypes.initialize();
		FolioEffectSystem.initialize();
		FolioSounds.initialize();
		TimedBuffs.initialize();
		FolioModules.init();
		Spells.initialize();
		DragonbladeHandler.initialize();
		ShieldHandler.initialize();
		GalefistHandler.initialize();
		FlameStrikeHandler.initialize();
		com.aura.lamplight.folio.server.SpellbookBonuses.initialize();
		FolioManaHandler.initialize();
		com.aura.lamplight.folio.server.TrustList.initialize();
		FolioCastHandler.initialize();
		// After the cast handler, so a cast finishing this tick is settled before backlash is applied.
		com.aura.lamplight.folio.server.Corruption.initialize();
		FolioBossBars.initialize();
		TemporalFields.initialize();
		ModItems.initialize();
		com.aura.lamplight.folio.warlock.WarlockItems.initialize();
		com.aura.lamplight.folio.warlock.Warlocks.initialize();
		com.aura.lamplight.folio.warlock.Communion.initialize();
		com.aura.lamplight.folio.warlock.Pacts.initialize();
		com.aura.lamplight.folio.warlock.Devotion.initialize();
		com.aura.lamplight.folio.warlock.Passives.initialize();
		com.aura.lamplight.folio.warlock.WarlockCommand.initialize();
		com.aura.lamplight.folio.warlock.WarlockLoot.initialize();
		FolioCreativeTab.register();
		com.aura.lamplight.folio.loot.RuinedBookLoot.initialize();
		FolioTrades.initialize();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
