package com.aura.lamplight.armory;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class BackSlotSwap {
	private BackSlotSwap() {
	}

	public static void handle(ServerPlayer player, int containerId, int slotIndex) {
		if (player.isSpectator() || !player.isAlive()) {
			return;
		}
		AbstractContainerMenu menu = player.containerMenu;
		if (menu.containerId != containerId || !menu.getCarried().isEmpty()) {
			return;
		}
		if (slotIndex < 0 || slotIndex >= menu.slots.size()) {
			return;
		}
		Slot hovered = menu.slots.get(slotIndex);
		if (hovered instanceof BackSlot || hovered.container instanceof BackSlotContainer) {
			return;
		}
		if (swap(player, hovered)) {
			if (BackSlotAttachments.getBackStack(player).isEmpty()) {
				BackSlotAttachments.setHolding(player, false);
			}
			menu.broadcastChanges();
		}
	}

	private static boolean swap(ServerPlayer player, Slot hovered) {
		ItemStack back = BackSlotAttachments.getBackStack(player);
		ItemStack inSlot = hovered.getItem();

		if (back.isEmpty() && inSlot.isEmpty()) {
			return false;
		}

		if (inSlot.isEmpty()) {
			if (!hovered.mayPlace(back) || back.getCount() > hovered.getMaxStackSize(back)) {
				return false;
			}
			ItemStack moving = back.copy();
			hovered.setByPlayer(moving);
			BackSlotAttachments.setBackStack(player, ItemStack.EMPTY);
			return true;
		}

		if (!hovered.mayPickup(player) || !hovered.mayPlace(inSlot)) {
			return false;
		}

		if (back.isEmpty()) {
			ItemStack taken = hovered.safeTake(1, 1, player);
			if (taken.isEmpty()) {
				return false;
			}
			BackSlotAttachments.setBackStack(player, taken);
			return true;
		}

		if (inSlot.getCount() == 1) {
			if (!hovered.mayPlace(back) || back.getCount() > hovered.getMaxStackSize(back)) {
				return false;
			}
			ItemStack outgoing = inSlot.copy();
			hovered.setByPlayer(back.copy(), outgoing);
			BackSlotAttachments.setBackStack(player, outgoing);
			return true;
		}

		if (ItemStack.isSameItemSameComponents(back, inSlot)) {
			return false;
		}
		Inventory inventory = player.getInventory();
		int home = findRoom(inventory, hovered, back);
		if (home < 0) {
			return false;
		}
		ItemStack taken = hovered.safeTake(1, 1, player);
		if (taken.isEmpty()) {
			return false;
		}
		ItemStack existing = inventory.getItem(home);
		if (existing.isEmpty()) {
			inventory.setItem(home, back.copy());
		} else {
			existing.grow(back.getCount());
		}
		BackSlotAttachments.setBackStack(player, taken);
		return true;
	}

	private static int findRoom(Inventory inventory, Slot hovered, ItemStack stack) {
		int size = inventory.getNonEquipmentItems().size();
		int firstEmpty = -1;
		for (int i = 0; i < size; i++) {
			if (hovered.container == inventory && hovered.getContainerSlot() == i) {
				continue;
			}
			ItemStack candidate = inventory.getItem(i);
			if (candidate.isEmpty()) {
				if (firstEmpty < 0 && stack.getCount() <= stack.getMaxStackSize()) {
					firstEmpty = i;
				}
				continue;
			}
			if (candidate.isStackable()
					&& ItemStack.isSameItemSameComponents(candidate, stack)
					&& candidate.getCount() + stack.getCount() <= candidate.getMaxStackSize()) {
				return i;
			}
		}
		return firstEmpty;
	}
}
