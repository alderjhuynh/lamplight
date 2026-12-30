package com.aura.lamplight.armory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class ArmorLoadouts {
	public static final int COUNT = 3;
	public static final String SWITCH_MESSAGE = "message.lamplight.loadout.switched";

	public static final AttachmentType<Data> DATA = AttachmentRegistry.<Data>builder()
			.persistent(Data.CODEC)
			.copyOnDeath()
			.initializer(Data::defaults)
			.buildAndRegister(Armory.id("armor_loadouts"));

	private ArmorLoadouts() {
	}

	public static Data get(Player player) {
		Data data = player.getAttached(DATA);
		return data == null ? Data.defaults() : data;
	}

	public static void set(Player player, Data data) {
		player.setAttached(DATA, data);
	}

	public static void activate(ServerPlayer player, int index) {
		if (index < 0 || index >= COUNT || player.isSpectator() || !player.isAlive()) {
			return;
		}

		Data data = get(player);
		if (data.active() == index) {
			announce(player, data.loadout(index));
			return;
		}

		Data next = data.withLoadout(data.active(), data.loadout(data.active()).withArmor(wornArmor(player)));

		ArmorLoadout target = next.loadout(index);
		equip(player, target.armor());
		com.aura.lamplight.puppeteer.PlayerAnimationTracker.skipNextEquipAnimation(player);
		com.aura.lamplight.puppeteer.PlayerActionAnimations.play(player, "loadout_swap", net.minecraft.world.InteractionHand.MAIN_HAND);
		next = next.withLoadout(index, target.withArmor(ArmorLoadout.emptyArmor())).withActive(index);
		set(player, next);

		player.inventoryMenu.broadcastChanges();
		if (player.containerMenu != player.inventoryMenu) {
			player.containerMenu.broadcastChanges();
		}
		announce(player, target);
	}

	public static boolean rename(Player player, int index, String name) {
		if (index < 0 || index >= COUNT) {
			return false;
		}
		Data data = get(player);
		set(player, data.withLoadout(index, data.loadout(index).withName(name)));
		return true;
	}

	private static List<ItemStack> wornArmor(Player player) {
		List<ItemStack> armor = new ArrayList<>(ArmorLoadout.SLOT_COUNT);
		for (EquipmentSlot slot : ArmorLoadout.SLOTS) {
			armor.add(player.getItemBySlot(slot).copy());
		}
		return List.copyOf(armor);
	}

	private static void equip(ServerPlayer player, List<ItemStack> armor) {
		for (int i = 0; i < ArmorLoadout.SLOT_COUNT; i++) {
			player.setItemSlot(ArmorLoadout.SLOTS.get(i), armor.get(i).copy());
		}
	}

	private static void announce(ServerPlayer player, ArmorLoadout loadout) {
		player.sendOverlayMessage(Component.translatable(SWITCH_MESSAGE, loadout.name()));
	}

	public record Data(int active, List<ArmorLoadout> loadouts) {
		public static final Codec<Data> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.optionalFieldOf("active", 0).forGetter(Data::active),
				ArmorLoadout.CODEC.listOf().optionalFieldOf("loadouts", List.of()).forGetter(Data::loadouts)
		).apply(instance, Data::new));

		public Data {
			List<ArmorLoadout> normalized = new ArrayList<>(COUNT);
			for (int i = 0; i < COUNT; i++) {
				ArmorLoadout loadout = i < loadouts.size() ? loadouts.get(i) : null;
				normalized.add(loadout == null ? ArmorLoadout.empty(i) : loadout);
			}
			loadouts = List.copyOf(normalized);
			if (active < 0 || active >= COUNT) {
				active = 0;
			}
		}

		public static Data defaults() {
			List<ArmorLoadout> loadouts = new ArrayList<>(COUNT);
			for (int i = 0; i < COUNT; i++) {
				loadouts.add(ArmorLoadout.empty(i));
			}
			return new Data(0, List.copyOf(loadouts));
		}

		public ArmorLoadout loadout(int index) {
			return loadouts.get(index);
		}

		public Data withActive(int active) {
			return new Data(active, loadouts);
		}

		public Data withLoadout(int index, ArmorLoadout loadout) {
			List<ArmorLoadout> copy = new ArrayList<>(loadouts);
			copy.set(index, loadout);
			return new Data(active, copy);
		}
	}
}
