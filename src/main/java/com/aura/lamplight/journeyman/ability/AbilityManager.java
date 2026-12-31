package com.aura.lamplight.journeyman.ability;

import com.aura.lamplight.folio.server.Corruption;
import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.ArmorClass;
import com.aura.lamplight.journeyman.gear.GearInfo;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.stats.DerivedStats;
import com.aura.lamplight.journeyman.stats.StatSheet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AbilityManager {
	private static final Map<UUID, PlayerState> STATES = new HashMap<>();

	private static final class PlayerState {
		final EnumMap<AbilityId, Long> cooldownUntil = new EnumMap<>(AbilityId.class);
		final EnumMap<ToolClass, AbilityId> selected = new EnumMap<>(ToolClass.class);
		final EnumMap<AbilityId, Long> activeUntil = new EnumMap<>(AbilityId.class);
		final EnumMap<AbilityId, Integer> activeTotal = new EnumMap<>(AbilityId.class);
		@Nullable AbilityId ready;
		long readyUntil;
		long lastUseTick = Long.MIN_VALUE / 2;
	}

	public record HudView(Component label, float progress, BossEvent.BossBarColor color) {
	}

	private AbilityManager() {
	}

	private static PlayerState state(final Player player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new PlayerState());
	}

	public static void initialize() {
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (player instanceof ServerPlayer sp && hand == net.minecraft.world.InteractionHand.MAIN_HAND && !level.isClientSide()) {
				onUse(sp);
			}
			return InteractionResult.PASS;
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer sp && hand == net.minecraft.world.InteractionHand.MAIN_HAND && !level.isClientSide()) {
				onUse(sp);
			}
			return InteractionResult.PASS;
		});
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
			if (player instanceof ServerPlayer sp && !level.isClientSide()) {
				onAttackBlock(sp);
			}
			return InteractionResult.PASS;
		});
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (player instanceof ServerPlayer sp && entity instanceof LivingEntity living && !level.isClientSide()) {
				onAttackEntity(sp, living);
			}
			return InteractionResult.PASS;
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
			if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl && !ChainBreak.active()) {
				onBlockBroken(sp, sl, pos, state);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				tick(player);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUUID()));
	}

	public static boolean isActive(final Player player, final AbilityId id) {
		PlayerState s = STATES.get(player.getUUID());
		if (s == null) {
			return false;
		}
		Long until = s.activeUntil.get(id);
		return until != null && until > player.level().getGameTime();
	}

	public static boolean isReady(final Player player, final AbilityId id) {
		PlayerState s = STATES.get(player.getUUID());
		return s != null && s.ready == id && s.readyUntil > player.level().getGameTime();
	}

	public static double flurryBonus(final ServerPlayer player) {
		return isActive(player, AbilityId.FLURRY) ? Abilities.flurryAttackSpeed(player) : 0.0;
	}

	public static @Nullable HudView hud(final ServerPlayer player) {
		PlayerState s = STATES.get(player.getUUID());
		if (s == null) {
			return null;
		}
		long now = player.level().getGameTime();
		AbilityId best = null;
		long bestUntil = 0;
		for (Map.Entry<AbilityId, Long> e : s.activeUntil.entrySet()) {
			if (e.getValue() > now && e.getValue() > bestUntil) {
				best = e.getKey();
				bestUntil = e.getValue();
			}
		}
		if (best != null) {
			int total = Math.max(1, s.activeTotal.getOrDefault(best, 1));
			return new HudView(Component.translatable("journeyman.hud.active", Component.translatable(best.translationKey()),
				(bestUntil - now + 19) / 20), Math.max(0f, Math.min(1f, (bestUntil - now) / (float) total)), BossEvent.BossBarColor.GREEN);
		}
		if (s.ready != null && s.readyUntil > now) {
			return new HudView(Component.translatable("journeyman.hud.ready", Component.translatable(s.ready.translationKey())),
				Math.max(0f, Math.min(1f, (s.readyUntil - now) / (float) JourneymanConfig.get().abilityReadyTicks)), BossEvent.BossBarColor.YELLOW);
		}
		return null;
	}

	private static List<AbilityId> candidates(final ServerPlayer player, final ItemStack held, final boolean ranged) {
		List<AbilityId> list = new ArrayList<>();
		ArmorClass armor = StatSheet.armorClass(player);
		for (AbilityId id : AbilityId.values()) {
			if ((id.toolClass() == ToolClass.RANGED) != ranged || !Skills.hasAbility(player, id) || !GearInfo.matches(held, id.toolClass())) {
				continue;
			}
			if (id == AbilityId.EVASION && armor != ArmorClass.LIGHT) {
				continue;
			}
			if (id == AbilityId.AEGIS && armor != ArmorClass.HEAVY) {
				continue;
			}
			list.add(id);
		}
		return list;
	}

	public static void onUse(final ServerPlayer player) {
		if (!JourneymanConfig.get().enabled || player.isSpectator()) {
			return;
		}
		ItemStack held = player.getMainHandItem();
		List<AbilityId> options = candidates(player, held, false);
		if (options.isEmpty()) {
			return;
		}
		readyOrCycle(player, options, held, player.isShiftKeyDown());
	}

	public static void onSwing(final ServerPlayer player) {
		if (!JourneymanConfig.get().enabled || player.isSpectator() || player.isUsingItem()) {
			return;
		}
		ItemStack held = player.getMainHandItem();
		List<AbilityId> options = candidates(player, held, true);
		if (options.isEmpty()) {
			return;
		}
		readyOrCycle(player, options, held, player.isShiftKeyDown());
	}

	private static void readyOrCycle(final ServerPlayer player, final List<AbilityId> options, final ItemStack held, final boolean cycle) {
		PlayerState s = state(player);
		long now = player.level().getGameTime();
		if (now - s.lastUseTick < 8) {
			return;
		}
		s.lastUseTick = now;
		ToolClass toolClass = options.get(0).toolClass();
		AbilityId selected = s.selected.get(toolClass);
		if (selected == null || !options.contains(selected)) {
			selected = options.get(0);
		}
		if (cycle) {
			selected = options.get((options.indexOf(selected) + 1) % options.size());
			s.selected.put(toolClass, selected);
			player.sendOverlayMessage(Component.translatable("journeyman.ability.selected", Component.translatable(selected.translationKey()))
				.withStyle(ChatFormatting.AQUA));
			return;
		}
		s.selected.put(toolClass, selected);
		if (s.ready != null && s.readyUntil > now) {
			return;
		}
		long cooldown = s.cooldownUntil.getOrDefault(selected, 0L) - now;
		if (cooldown > 0) {
			player.sendOverlayMessage(Component.translatable("journeyman.ability.cooldown", Component.translatable(selected.translationKey()),
				(cooldown + 19) / 20).withStyle(ChatFormatting.GRAY));
			return;
		}
		if (Corruption.active(player)
			|| !FolioManaHandler.hasMana(player, selected.baseMana() * JourneymanConfig.get().abilityManaMultiplier)) {
			player.sendOverlayMessage(Component.translatable("journeyman.ability.no_mana").withStyle(ChatFormatting.RED));
			return;
		}
		s.ready = selected;
		s.readyUntil = now + JourneymanConfig.get().abilityReadyTicks;
		player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.5F, 1.6F);
		player.sendOverlayMessage(Component.translatable("journeyman.ability.ready", Component.translatable(selected.translationKey()))
			.withStyle(ChatFormatting.YELLOW));
	}

	private static @Nullable AbilityId readied(final ServerPlayer player, final AbilityId... accepted) {
		PlayerState s = STATES.get(player.getUUID());
		if (s == null || s.ready == null || s.readyUntil <= player.level().getGameTime()) {
			return null;
		}
		for (AbilityId id : accepted) {
			if (s.ready == id) {
				if (!GearInfo.matches(player.getMainHandItem(), id.toolClass())) {
					return null;
				}
				return id;
			}
		}
		return null;
	}

	private static void consume(final ServerPlayer player, final AbilityId id, final int activeTicks) {
		PlayerState s = state(player);
		long now = player.level().getGameTime();
		s.ready = null;
		long cooldown = Math.round(id.baseCooldownTicks() * JourneymanConfig.get().abilityCooldownMultiplier);
		s.cooldownUntil.put(id, now + cooldown + activeTicks);
		if (activeTicks > 0) {
			s.activeUntil.put(id, now + activeTicks);
			s.activeTotal.put(id, activeTicks);
		}
		player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.4F, 1.8F);
		player.sendOverlayMessage(Component.translatable("journeyman.ability.used", Component.translatable(id.translationKey()))
			.withStyle(ChatFormatting.GREEN));
	}

	private static void fizzle(final ServerPlayer player) {
		PlayerState s = state(player);
		s.ready = null;
		player.sendOverlayMessage(Component.translatable("journeyman.ability.no_mana").withStyle(ChatFormatting.RED));
	}

	private static void onAttackBlock(final ServerPlayer player) {
		if (readied(player, AbilityId.SPEED_MINING) == null) {
			return;
		}
		if (Abilities.speedMining(player)) {
			consume(player, AbilityId.SPEED_MINING, Abilities.speedMiningDuration(player));
		} else {
			fizzle(player);
		}
	}

	private static void onBlockBroken(final ServerPlayer player, final ServerLevel level, final BlockPos pos, final BlockState state) {
		AbilityId id = readied(player, AbilityId.VEINMINING, AbilityId.TREECAPITATOR, AbilityId.EXCAVATE);
		if (id == null) {
			return;
		}
		boolean matches = switch (id) {
			case VEINMINING -> Abilities.isVeinBlock(state);
			case TREECAPITATOR -> state.is(BlockTags.LOGS);
			case EXCAVATE -> state.is(BlockTags.MINEABLE_WITH_SHOVEL);
			default -> false;
		};
		if (!matches) {
			return;
		}
		boolean done = switch (id) {
			case VEINMINING -> Abilities.veinmine(player, level, pos, state);
			case TREECAPITATOR -> Abilities.treecapitate(player, level, pos, state);
			default -> Abilities.excavate(player, level, pos, state);
		};
		if (done) {
			com.aura.lamplight.puppeteer.PlayerAnimationTracker.claim(player, com.aura.lamplight.puppeteer.Puppeteer.id(id == AbilityId.VEINMINING ? "veinmine"
					: id == AbilityId.TREECAPITATOR ? "treecapitator" : "excavate"), "attack");
			consume(player, id, 0);
		} else {
			fizzle(player);
		}
	}

	private static void onAttackEntity(final ServerPlayer player, final LivingEntity target) {
		AbilityId id = readied(player, AbilityId.FLURRY, AbilityId.EARTHSHAKER);
		if (id == null || !(player.level() instanceof ServerLevel level)) {
			return;
		}
		if (id == AbilityId.FLURRY) {
			if (Abilities.flurry(player)) {
				com.aura.lamplight.puppeteer.PlayerAnimationTracker.claim(player, com.aura.lamplight.puppeteer.Puppeteer.id("flurry"), "attack");
				consume(player, id, Abilities.flurryDuration(player));
				DerivedStats.refresh(player);
			} else {
				fizzle(player);
			}
		} else if (Abilities.earthshaker(player, level, target)) {
			com.aura.lamplight.puppeteer.PlayerAnimationTracker.claim(player, com.aura.lamplight.puppeteer.Puppeteer.id("earthshaker"), "attack");
			consume(player, id, 0);
		} else {
			fizzle(player);
		}
	}

	public static void onArrowLoad(final ServerPlayer player, final AbstractArrow arrow) {
		if (!JourneymanConfig.get().enabled || readied(player, AbilityId.CHARGED_SHOT) == null) {
			return;
		}
		if (Abilities.chargedShot(player, arrow)) {
			com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(player, com.aura.lamplight.puppeteer.Puppeteer.id("charged_shot"));
			consume(player, AbilityId.CHARGED_SHOT, 0);
		} else {
			fizzle(player);
		}
	}

	public static float onIncomingHit(final ServerPlayer player, final DamageSource source, final float amount) {
		if (amount <= 0.0F) {
			return amount;
		}
		AbilityId id = readied(player, AbilityId.EVASION, AbilityId.AEGIS);
		if (id == AbilityId.EVASION && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			if (Abilities.evasion(player)) {
				com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(player, com.aura.lamplight.puppeteer.Puppeteer.id("evasion"));
				consume(player, id, 0);
				player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.8F);
				return 0.0F;
			}
			fizzle(player);
		} else if (id == AbilityId.AEGIS) {
			if (Abilities.aegis(player)) {
				consume(player, id, Abilities.aegisDuration(player));
			} else {
				fizzle(player);
			}
		}
		if (isActive(player, AbilityId.AEGIS) && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			double perDamage = Abilities.aegisManaPerDamage(player);
			double mana = FolioManaHandler.mana(player);
			double absorbable = Math.min(amount, mana / perDamage);
			if (absorbable > 0.0) {
				FolioManaHandler.drain(player, absorbable * perDamage);
				return (float) (amount - absorbable);
			}
		}
		return amount;
	}

	private static void tick(final ServerPlayer player) {
		PlayerState s = STATES.get(player.getUUID());
		if (s == null) {
			return;
		}
		long now = player.level().getGameTime();
		if (s.ready != null && s.readyUntil <= now) {
			s.ready = null;
			player.sendOverlayMessage(Component.translatable("journeyman.ability.expired").withStyle(ChatFormatting.GRAY));
		}
		boolean flurryEnded = false;
		var it = s.activeUntil.entrySet().iterator();
		while (it.hasNext()) {
			var e = it.next();
			if (e.getValue() <= now) {
				flurryEnded |= e.getKey() == AbilityId.FLURRY;
				it.remove();
			}
		}
		if (flurryEnded) {
			DerivedStats.refresh(player);
		}
	}

	public static void onFlurryHit(final ServerPlayer player) {
		if (isActive(player, AbilityId.FLURRY) && Skills.hasMod(player, AbilityId.FLURRY, "siphon")) {
			FolioManaHandler.restore(player, 1.0);
		}
	}

	public static void reset(final ServerPlayer player) {
		STATES.remove(player.getUUID());
	}
}
