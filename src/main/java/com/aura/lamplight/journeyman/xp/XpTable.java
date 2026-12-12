package com.aura.lamplight.journeyman.xp;

import com.aura.lamplight.cairn.Bands;
import com.aura.lamplight.cairn.CairnConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

public final class XpTable {
	private XpTable() {
	}

	public record BlockXp(XpSource source, double base, boolean trackPlaced) {
	}

	// need mushrooms
	public static @Nullable BlockXp block(final BlockState state, final BlockGetter level, final BlockPos pos) {
		Block block = state.getBlock();

		if (block instanceof CropBlock crop) {
			return crop.isMaxAge(state) ? new BlockXp(XpSource.FARMING, 0.9, false) : null;
		}
		if (block instanceof NetherWartBlock) {
			return state.getValue(NetherWartBlock.AGE) >= 3 ? new BlockXp(XpSource.FARMING, 1.1, false) : null;
		}
		if (block instanceof SweetBerryBushBlock) {
			return state.getValue(SweetBerryBushBlock.AGE) >= 3 ? new BlockXp(XpSource.FARMING, 0.8, false) : null;
		}
		if (state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)) {
			return new BlockXp(XpSource.FARMING, 1.2, true);
		}

		if (state.is(BlockTags.LOGS)) {
			return new BlockXp(XpSource.CHOPPING, 1.6, true);
		}

		String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
		if (state.is(Blocks.ANCIENT_DEBRIS)) {
			return new BlockXp(XpSource.MINING, 60.0, true);
		}
		if (path.endsWith("_ore")) {
			return new BlockXp(XpSource.MINING, oreValue(path), true);
		}
		if (state.is(Blocks.AMETHYST_CLUSTER)) {
			return new BlockXp(XpSource.MINING, 3.0, true);
		}
		if (state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN)) {
			return new BlockXp(XpSource.MINING, 2.0, true);
		}

		float hardness = state.getDestroySpeed(level, pos);
		if (hardness <= 0.0F) {
			return null;
		}
		if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
			return new BlockXp(XpSource.MINING, Mth.clamp(0.12 + 0.12 * hardness, 0.10, 0.90), true);
		}
		if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
			return new BlockXp(XpSource.DIGGING, Mth.clamp(0.20 + 0.40 * hardness, 0.15, 0.80), true);
		}
		return null;
	}

	private static double oreValue(final String path) {
		if (path.contains("coal")) return 4.0;
		if (path.contains("copper")) return 3.5;
		if (path.contains("iron")) return 6.0;
		if (path.contains("nether_gold")) return 6.0;
		if (path.contains("gold")) return 8.0;
		if (path.contains("redstone")) return 5.0;
		if (path.contains("lapis")) return 7.0;
		if (path.contains("quartz")) return 4.0;
		if (path.contains("diamond")) return 22.0;
		if (path.contains("emerald")) return 24.0;
		return 6.0; // fallback for other thingies
	}

	public static double mobDanger(final LivingEntity mob) {
		EntityType<?> type = mob.getType();
		double hp = mob.getMaxHealth();
		double dmg = mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? mob.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0.0;
		double danger = 0.65 * (hp / 20.0) + 0.35 * (dmg / 3.0);
		danger = Mth.clamp(danger, 0.25, 6.0);

		MobCategory category = type.getCategory();
		if (category != MobCategory.MONSTER && !(mob instanceof net.minecraft.world.entity.monster.Enemy)) {
			danger *= 0.25;
		}
		if (mob instanceof Mob m && Bands.hasBand(m)) {
			CairnConfig cfg = CairnConfig.get();
			danger *= cfg.at(cfg.xpMultiplier, Bands.getBand(m));
		}
		return danger;
	}

	public static double bossKillBonus(final EntityType<?> type) {
		if (type == EntityTypes.ENDER_DRAGON) return 400.0;
		if (type == EntityTypes.WITHER) return 250.0;
		if (type == EntityTypes.WARDEN) return 300.0;
		if (type == EntityTypes.ELDER_GUARDIAN) return 120.0;
		return 0.0;
	}

	public static final double KILL_BASE = 5.0;
	public static final double DAMAGE_DEALT_PER_HP = 0.12;
	public static final double DAMAGE_TAKEN_PER_HP = 0.25;
	public static final double DAMAGE_TAKEN_CAP = 6.0;
	public static final double FALL_PER_HP = 0.30;
	public static final double FALL_CAP = 4.0;
	public static final double BLOCK_PER_HP = 0.20;
	public static final double BLOCK_CAP = 5.0;
	public static final double PARRY_FLAT = 8.0;
	public static final double PARRY_PER_HP = 0.4;

	public static final double BREED = 14.0;
	public static final double TAME = 40.0;
	public static final double FISH_CATCH = 12.0;
	public static final double TRADE = 4.0;
	public static final double SMITHING_UPGRADE = 14.0;
	public static final double BREW_PER_POTION = 3.0;

	public static final double BIOME_DISCOVERY = 25.0;
	public static final double STRUCTURE_DISCOVERY = 45.0;

	public static double enchant(final int levelCost) {
		return 4.0 + 3.0 * levelCost;
	}

	public static double anvil(final int levelCost) {
		return 3.0 + 0.5 * levelCost;
	}

	public static final double GRINDSTONE = 2.5;
}
