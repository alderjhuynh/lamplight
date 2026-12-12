package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class Refinement {
	private Refinement() {
	}

	public enum Status {
		OK,
		NO_ITEM,
		NOT_GEAR,
		ALREADY_REFINED,
		MAXED,
		NEEDS_MASTERY,
		NEEDS_MATERIAL,
		WRONG_MATERIAL
	}

	public record Preview(Status status, ItemStack result, int materialCost) {
		public boolean ready() {
			return status == Status.OK;
		}

		static Preview fail(final Status status, final int cost) {
			return new Preview(status, ItemStack.EMPTY, cost);
		}
	}

	public static Quality currentTier(final ItemStack stack) {
		GearQuality q = stack.get(JourneymanComponents.QUALITY);
		return q == null ? Quality.PLAIN : q.tier();
	}

	public static int materialCost(final Player player, final ItemStack input, final Quality target) {
		JourneymanConfig c = JourneymanConfig.get();
		double size = 1.0;
		if (GearInfo.kind(input) == GearKind.ARMOR) {
			EquipmentSlot slot = GearInfo.armorSlot(input);
			size = slot == null ? 1.0 : switch (slot) {
				case CHEST -> 1.6;
				case LEGS -> 1.4;
				case HEAD -> 1.0;
				default -> 0.8;
			};
		}
		double raw = (c.refineBaseMaterials + c.refineMaterialsPerTier * Math.max(0, target.ordinal() - 1)) * size;
		raw *= 1.0 - Math.min(0.75, Skills.stat(player, Stat.REFINE_COST_REDUCTION));
		return (int) Math.max(1, Math.min(c.refineMaxCost, Math.ceil(raw)));
	}

	public static Preview preview(final Player player, final ItemStack input, final ItemStack material) {
		if (input.isEmpty()) {
			return Preview.fail(Status.NO_ITEM, 0);
		}
		if (!GearInfo.kind(input).hasQuality()) {
			return Preview.fail(Status.NOT_GEAR, 0);
		}
		GearQuality existing = input.get(JourneymanComponents.QUALITY);
		if (existing != null && existing.refined()) {
			return Preview.fail(Status.ALREADY_REFINED, 0);
		}
		Quality target = currentTier(input).nextRefinement();
		if (target == null || !target.craftable()) {
			return Preview.fail(Status.MAXED, 0);
		}
		if (target.ordinal() > QualityMastery.cap(player).ordinal()) {
			return Preview.fail(Status.NEEDS_MASTERY, 0);
		}
		int cost = materialCost(player, input, target);
		if (material.isEmpty() || !input.isValidRepairItem(material)) {
			return Preview.fail(Status.WRONG_MATERIAL, cost);
		}
		ItemStack result = input.copy();
		GearQuality base = existing == null ? GearQuality.plain() : existing;
		result.set(JourneymanComponents.QUALITY, base.refinedTo(target, player.getPlainTextName(), player.getUUID()));
		if (material.getCount() < cost) {
			return new Preview(Status.NEEDS_MATERIAL, result, cost);
		}
		return new Preview(Status.OK, result, cost);
	}

	public static boolean isServer(final Player player) {
		return player instanceof ServerPlayer;
	}
}
