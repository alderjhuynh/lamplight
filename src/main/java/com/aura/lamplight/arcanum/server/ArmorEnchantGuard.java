package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.enchantment.DuplicateEnchantRules;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ArmorEnchantGuard {
	public static final List<EquipmentSlot> ARMOR_SLOTS = List.of(
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

	private ArmorEnchantGuard() {}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(ArmorEnchantGuard::tick);
	}

	public static Set<Holder<Enchantment>> enchantsOf(final ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return Set.of();
		}
		return new LinkedHashSet<>(ArcanumEnchantmentHelper.getEnchantments(stack).keySet());
	}

	public static Set<Holder<Enchantment>> conflictsForCandidate(
			final LivingEntity wearer, final EquipmentSlot candidateSlot, final ItemStack candidate) {
		if (candidate == null || candidate.isEmpty()) {
			return Set.of();
		}
		Set<Holder<Enchantment>> wornElsewhere = new LinkedHashSet<>();
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			if (slot != candidateSlot) {
				wornElsewhere.addAll(enchantsOf(wearer.getItemBySlot(slot)));
			}
		}
		return DuplicateEnchantRules.conflicts(enchantsOf(candidate), wornElsewhere);
	}

	public static boolean isBlocked(final LivingEntity wearer, final EquipmentSlot slot, final ItemStack stack) {
		return ARMOR_SLOTS.contains(slot) && !conflictsForCandidate(wearer, slot, stack).isEmpty();
	}

	private static void tick(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isAlive() && !player.isSpectator()) {
				popDuplicates(player);
			}
		}
	}

	static void popDuplicates(final ServerPlayer player) {
		List<Set<Holder<Enchantment>>> bySlot = new ArrayList<>(ARMOR_SLOTS.size());
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			bySlot.add(enchantsOf(player.getItemBySlot(slot)));
		}

		for (int loser : DuplicateEnchantRules.slotsToPop(bySlot)) {
			EquipmentSlot slot = ARMOR_SLOTS.get(loser);
			ItemStack piece = player.getItemBySlot(slot);
			if (piece.isEmpty()) {
				continue;
			}
			player.setItemSlot(slot, ItemStack.EMPTY);
			player.getInventory().placeItemBackInInventory(piece);
		}
	}
}
