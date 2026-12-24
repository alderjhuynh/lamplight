package com.aura.lamplight.journeyman.gear;

import com.aura.lamplight.journeyman.JourneymanConfig;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The second thing quality does, next to raw stats: how a piece of gear feels to use. */
public final class Handling {
	private Handling() {
	}

	public enum Type {
		ARMOR_WEIGHT(true, true),
		ATTACK_SPEED(false, true),
		DRAW_TIME(true, true),
		DISABLE_COOLDOWN(true, true),
		BITE_WAIT(true, true),
		BLOCK_REACH(false, false);

		private final boolean lowerIsBetter;
		private final boolean percent;

		Type(final boolean lowerIsBetter, final boolean percent) {
			this.lowerIsBetter = lowerIsBetter;
			this.percent = percent;
		}

		public boolean lowerIsBetter() {
			return lowerIsBetter;
		}

		public boolean percent() {
			return percent;
		}

		public String translationKey() {
			return "journeyman.tooltip.handling." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Pickaxes, shovels and hoes carry the weapon component, so {@link GearKind} alone cannot tell them apart. */
	public static boolean isUtilityTool(final ItemStack stack) {
		return stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES)
			|| GearInfo.kind(stack) == GearKind.TOOL && !(stack.getItem() instanceof FishingRodItem);
	}

	public static @Nullable Type type(final ItemStack stack) {
		GearKind kind = GearInfo.kind(stack);
		return switch (kind) {
			case NONE -> null;
			case ARMOR -> Type.ARMOR_WEIGHT;
			case RANGED -> Type.DRAW_TIME;
			case SHIELD -> Type.DISABLE_COOLDOWN;
			case WEAPON, TOOL -> stack.getItem() instanceof FishingRodItem ? Type.BITE_WAIT
				: isUtilityTool(stack) ? Type.BLOCK_REACH : Type.ATTACK_SPEED;
		};
	}

	/** Signed change for this stack's handling type: a fraction, or blocks for reach. */
	public static double amount(final ItemStack stack) {
		GearQuality quality = stack.get(JourneymanComponents.QUALITY);
		Type type = quality == null ? null : type(stack);
		if (type == null || !JourneymanConfig.get().enabled) {
			return 0.0;
		}
		return JourneymanConfig.get().handling(type, quality.tier().ordinal());
	}

	/** Multiplier for a duration or weight of the given type; 1 when the stack is not of that type. */
	public static double factor(final ItemStack stack, final Type type) {
		return type(stack) == type ? Math.max(0.1, 1.0 + amount(stack)) : 1.0;
	}

	public static boolean hardened(final ItemStack stack) {
		GearQuality quality = stack.get(JourneymanComponents.QUALITY);
		return quality != null && quality.hardened();
	}

	public static double armorWeight(final ItemStack stack) {
		return GearInfo.armorPieceWeight(stack) * factor(stack, Type.ARMOR_WEIGHT);
	}
}
