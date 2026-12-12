package com.aura.lamplight.journeyman.gather;

import com.aura.lamplight.journeyman.Journeyman;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.ability.AbilityId;
import com.aura.lamplight.journeyman.ability.ChainBreak;
import com.aura.lamplight.journeyman.gear.GearInfo;
import com.aura.lamplight.journeyman.gear.GearKind;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import com.aura.lamplight.journeyman.xp.XpSource;
import com.aura.lamplight.journeyman.xp.XpTable;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class GatherBonuses {
	private static final ResourceKey<LootTable> DIGGING_TREASURE = key("journeyman/digging_treasure");
	private static final ResourceKey<LootTable> FISHING_TREASURE = key("journeyman/fishing_treasure");
	private static final ResourceKey<LootTable> FISHING_HAUL = key("journeyman/fishing_haul");

	private GatherBonuses() {
	}

	private static ResourceKey<LootTable> key(final String path) {
		return ResourceKey.create(Registries.LOOT_TABLE, Journeyman.id(path));
	}

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!JourneymanConfig.get().enabled) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.tickCount % 20 == 0 && !player.isSpectator()) {
					growthAura(player);
				}
			}
		});
	}

	public static void onBreak(final ServerPlayer player, final ServerLevel level, final BlockPos pos, final BlockState state,
		final XpTable.@Nullable BlockXp xp, final boolean placed) {
		ItemStack tool = player.getMainHandItem();
		RandomSource random = player.getRandom();

		if (xp == null) {
			if (state.is(BlockTags.LEAVES) && tool.is(ItemTags.AXES)) {
				clearLeaves(player, level, pos);
			}
			return;
		}
		if (placed) {
			return;
		}
		boolean chained = ChainBreak.active();
		XpSource source = xp.source();

		double extra = switch (source) {
			case MINING -> Skills.stat(player, Stat.MINING_EXTRA_DROP);
			case CHOPPING -> Skills.stat(player, Stat.WOOD_EXTRA_DROP);
			case DIGGING -> Skills.stat(player, Stat.DIGGING_EXTRA_DROP);
			case FARMING -> Skills.stat(player, Stat.CROP_EXTRA_DROP);
			default -> 0.0;
		};
		boolean veinYield = source == XpSource.MINING && Skills.hasMod(player, AbilityId.VEINMINING, "yield");
		if (chained && source != XpSource.FARMING && !veinYield) {
			extra = 0.0;
		}
		if (extra > 0.0 && random.nextDouble() < extra) {
			duplicateDrops(player, level, pos, state, tool, source);
		}
		if (source == XpSource.MINING && (!chained || veinYield)) {
			double rare = Skills.stat(player, Stat.MINING_RARE_FIND);
			if (rare > 0.0 && random.nextDouble() < rare) {
				duplicateDrops(player, level, pos, state, tool, source);
			}
		}

		if (source == XpSource.MINING && !chained && BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().endsWith("_ore")) {
			double orb = Skills.stat(player, Stat.ORE_XP_ORB);
			if (orb > 0.0 && random.nextDouble() < orb) {
				ExperienceOrb.award(level, Vec3.atCenterOf(pos), 1 + random.nextInt(3));
			}
		}

		double save = Skills.stat(player, Stat.TOOL_DURABILITY_SAVE);
		GearKind kind = GearInfo.kind(tool);
		if (save > 0.0 && (kind == GearKind.TOOL || kind == GearKind.WEAPON) && tool.getDamageValue() > 0 && random.nextDouble() < save) {
			tool.setDamageValue(tool.getDamageValue() - 1);
		}

		switch (source) {
			case CHOPPING -> bonusSapling(player, level, pos, state);
			case DIGGING -> {
				double treasure = Skills.stat(player, Stat.DIGGING_TREASURE_CHANCE);
				if (!chained && treasure > 0.0 && random.nextDouble() < treasure) {
					for (ItemStack stack : roll(level, DIGGING_TREASURE, Vec3.atCenterOf(pos), player)) {
						Block.popResource(level, pos, stack);
					}
				}
			}
			case FARMING -> harvestFollowUp(player, level, pos, state);
			default -> {
			}
		}
	}

	private static void duplicateDrops(final ServerPlayer player, final ServerLevel level, final BlockPos pos, final BlockState state,
		final ItemStack tool, final XpSource source) {
		List<ItemStack> drops = Block.getDrops(state, level, pos, null, player, tool);
		if (source == XpSource.MINING && drops.stream().anyMatch(s -> s.is(state.getBlock().asItem()))) {
			return;
		}
		for (ItemStack drop : drops) {
			Block.popResource(level, pos, drop);
		}
	}

	private static void bonusSapling(final ServerPlayer player, final ServerLevel level, final BlockPos pos, final BlockState state) {
		double chance = Skills.stat(player, Stat.SAPLING_BONUS);
		if (chance <= 0.0 || player.getRandom().nextDouble() >= chance) {
			return;
		}
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		String path = id.getPath().replace("stripped_", "");
		String sapling = path.endsWith("_log") ? path.substring(0, path.length() - 4) + "_sapling"
			: path.endsWith("_wood") ? path.substring(0, path.length() - 5) + "_sapling"
			: path.endsWith("_stem") ? null : null;
		if (sapling == null) {
			return;
		}
		Item item = BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath(id.getNamespace(), sapling)).orElse(null);
		if (item != null) {
			Block.popResource(level, pos, new ItemStack(item));
		}
	}

	private static void clearLeaves(final ServerPlayer player, final ServerLevel level, final BlockPos origin) {
		int radius = (int) Skills.stat(player, Stat.LEAF_CLEAR_RADIUS);
		if (radius <= 0) {
			return;
		}
		ChainBreak.run(() -> {
			int cleared = 0;
			for (BlockPos p : BlockPos.betweenClosed(origin.offset(-radius, -radius, -radius), origin.offset(radius, radius, radius))) {
				if (cleared >= 24) {
					break;
				}
				if (!p.equals(origin) && level.getBlockState(p).is(BlockTags.LEAVES)) {
					level.destroyBlock(p.immutable(), true, player);
					cleared++;
				}
			}
		});
	}

	private static void harvestFollowUp(final ServerPlayer player, final ServerLevel level, final BlockPos pos, final BlockState state) {
		int radius = (int) Skills.stat(player, Stat.HARVEST_RADIUS);
		boolean replant = Skills.stat(player, Stat.AUTO_REPLANT) > 0.0;
		if (replant) {
			replant(level, pos, state);
		}
		if (radius > 0 && !ChainBreak.active()) {
			ChainBreak.run(() -> {
				for (int dx = -radius; dx <= radius; dx++) {
					for (int dz = -radius; dz <= radius; dz++) {
						if (dx == 0 && dz == 0) {
							continue;
						}
						BlockPos neighbor = pos.offset(dx, 0, dz);
						BlockState ns = level.getBlockState(neighbor);
						XpTable.BlockXp nx = XpTable.block(ns, level, neighbor);
						if (nx != null && nx.source() == XpSource.FARMING && !nx.trackPlaced() && player.gameMode.destroyBlock(neighbor) && replant) {
							replant(level, neighbor, ns);
						}
					}
				}
			});
		}
	}

	private static void replant(final ServerLevel level, final BlockPos pos, final BlockState harvested) {
		Block block = harvested.getBlock();
		if (!(block instanceof CropBlock) && !(block instanceof NetherWartBlock)) {
			return;
		}
		if (!level.getBlockState(pos).isAir()) {
			return;
		}
		BlockState fresh = block.defaultBlockState();
		if (!fresh.canSurvive(level, pos)) {
			return;
		}
		for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.0))) {
			ItemStack stack = entity.getItem();
			if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == block) {
				stack.shrink(1);
				if (stack.isEmpty()) {
					entity.discard();
				}
				level.setBlock(pos, fresh, 3);
				return;
			}
		}
	}

	private static void growthAura(final ServerPlayer player) {
		double aura = Skills.stat(player, Stat.CROP_GROWTH_AURA);
		if (aura <= 0.0) {
			return;
		}
		ServerLevel level = player.level();
		RandomSource random = player.getRandom();
		int attempts = (int) Math.ceil(aura * 3);
		for (int i = 0; i < attempts; i++) {
			BlockPos pos = player.blockPosition().offset(random.nextInt(13) - 6, random.nextInt(5) - 2, random.nextInt(13) - 6);
			BlockState state = level.getBlockState(pos);
			boolean growing = (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state))
				|| state.getBlock() instanceof StemBlock
				|| (state.getBlock() instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) < 3);
			if (growing) {
				state.randomTick(level, pos, random);
			}
		}
	}

	public static void onFishCaught(final ServerPlayer player) {
		RandomSource random = player.getRandom();
		ServerLevel level = player.level();
		double treasure = Skills.stat(player, Stat.FISHING_TREASURE_CHANCE);
		if (treasure > 0.0 && random.nextDouble() < treasure) {
			give(player, roll(level, FISHING_TREASURE, player.position(), player));
		}
		if (Skills.stat(player, Stat.FISHING_HAUL) > 0.0 && random.nextDouble() < 0.30) {
			give(player, roll(level, FISHING_HAUL, player.position(), player));
		}
	}

	private static void give(final ServerPlayer player, final List<ItemStack> stacks) {
		for (ItemStack stack : stacks) {
			Component name = stack.getHoverName();
			if (!player.getInventory().add(stack.copy())) {
				player.drop(stack, false);
			}
			player.sendOverlayMessage(Component.translatable("journeyman.message.fishing_bonus", name));
		}
	}

	private static List<ItemStack> roll(final ServerLevel level, final ResourceKey<LootTable> table, final Vec3 origin, final ServerPlayer player) {
		LootParams params = new LootParams.Builder(level)
			.withParameter(LootContextParams.ORIGIN, origin)
			.withParameter(LootContextParams.THIS_ENTITY, player)
			.create(LootContextParamSets.GIFT);
		return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(params);
	}
}
