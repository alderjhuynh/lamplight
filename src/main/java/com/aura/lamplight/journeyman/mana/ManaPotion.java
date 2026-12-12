package com.aura.lamplight.journeyman.mana;

import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.journeyman.Journeyman;
import net.fabricmc.fabric.api.registry.FabricPotionBrewingBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.InstantaneousMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import org.jspecify.annotations.Nullable;

public final class ManaPotion {
	public static final double BASE_RESTORE = 30.0;
	public static final double PER_LEVEL = 30.0;

	public static final Holder<MobEffect> MANA_SURGE = Registry.registerForHolder(
		BuiltInRegistries.MOB_EFFECT, Journeyman.id("mana_surge"), new ManaSurgeEffect());

	public static final Holder<Potion> MANA = Registry.registerForHolder(
		BuiltInRegistries.POTION, Journeyman.id("mana_potion"), new Potion("mana", new MobEffectInstance(MANA_SURGE, 1, 0)));

	public static final Holder<Potion> STRONG_MANA = Registry.registerForHolder(
		BuiltInRegistries.POTION, Journeyman.id("strong_mana_potion"), new Potion("mana", new MobEffectInstance(MANA_SURGE, 1, 1)));

	private ManaPotion() {
	}

	public static void initialize() {
		FabricPotionBrewingBuilder.BUILD.register(builder -> {
			builder.addMix(Potions.AWKWARD, Items.LAPIS_LAZULI, MANA);
			builder.addMix(MANA, Items.GLOWSTONE_DUST, STRONG_MANA);
		});
	}

	private static final class ManaSurgeEffect extends InstantaneousMobEffect {
		ManaSurgeEffect() {
			super(MobEffectCategory.BENEFICIAL, 0x3F76E4);
		}

		@Override
		public void applyInstantaneousEffect(final ServerLevel level, final @Nullable Entity source, final @Nullable Entity owner,
			final LivingEntity target, final int amplifier, final double scale) {
			if (target instanceof Player player) {
				FolioManaHandler.restore(player, (BASE_RESTORE + PER_LEVEL * amplifier) * scale);
			}
		}
	}
}
