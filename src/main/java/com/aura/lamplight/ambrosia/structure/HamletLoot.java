package com.aura.lamplight.ambrosia.structure;

import com.aura.lamplight.ambrosia.Ambrosia;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class HamletLoot implements StructureProcessor {
	public static final String FRAME_TAG_PREFIX = "lamplight_loot:";
	public static final MapCodec<HamletLoot> CODEC = MapCodec.unit(HamletLoot::new);

	private static final int CAMPFIRE_COOK_TICKS = 600;

	private static final Map<Block, String[]> FURNACES = Map.of(
		Blocks.FURNACE, new String[] {"cook/slots/furnace_input", "cook/slots/fuel", "cook/slots/furnace_output"},
		Blocks.SMOKER, new String[] {"cook/slots/smoker_input", "cook/slots/fuel", "cook/slots/smoker_output"},
		Blocks.BLAST_FURNACE, new String[] {"cook/slots/blast_input", "cook/slots/fuel", "cook/slots/blast_output"});

	public static void register() {
		Registry.register(BuiltInRegistries.STRUCTURE_PROCESSOR, Ambrosia.id("hamlet_loot"), CODEC);

		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!(entity instanceof ItemFrame frame)) {
				return;
			}
			for (String tag : new ArrayList<>(frame.entityTags())) {
				if (!tag.startsWith(FRAME_TAG_PREFIX)) {
					continue;
				}
				frame.removeTag(tag);
				ItemStack stack = roll(level, tag.substring(FRAME_TAG_PREFIX.length()), frame.getRandom());
				if (!stack.isEmpty()) {
					stack.setCount(1);
					frame.setItem(stack, false);
				}
			}
		});
	}

	@Override
	public MapCodec<? extends StructureProcessor> codec() {
		return CODEC;
	}

	@Override
	public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(
		ServerLevelAccessor accessor, BlockPos position, BlockPos referencePos,
		List<StructureTemplate.StructureBlockInfo> originalBlockInfoList,
		List<StructureTemplate.StructureBlockInfo> processedBlockInfoList,
		StructurePlaceSettings settings) {
		ServerLevel level = accessor.getLevel();
		List<StructureTemplate.StructureBlockInfo> out = new ArrayList<>(processedBlockInfoList.size());
		for (StructureTemplate.StructureBlockInfo info : processedBlockInfoList) {
			out.add(fill(level, info));
		}
		return out;
	}

	private static StructureTemplate.StructureBlockInfo fill(ServerLevel level, StructureTemplate.StructureBlockInfo info) {
		if (info.nbt() == null) {
			return info;
		}
		Block block = info.state().getBlock();
		RandomSource random = RandomSource.create(level.getSeed() ^ info.pos().asLong());

		String[] furnace = FURNACES.get(block);
		if (furnace != null) {
			CompoundTag tag = info.nbt().copy();
			ListTag items = new ListTag();
			for (int slot = 0; slot < furnace.length; slot++) {
				addItem(level, items, slot, roll(level, furnace[slot], random), 64);
			}
			tag.put("Items", items);
			tag.put("RecipesUsed", new CompoundTag());
			return new StructureTemplate.StructureBlockInfo(info.pos(), info.state(), tag);
		}

		if (block == Blocks.CAMPFIRE || block == Blocks.SOUL_CAMPFIRE) {
			CompoundTag tag = info.nbt().copy();
			ListTag items = new ListTag();
			int[] total = new int[4];
			int slot = 0;
			ObjectArrayList<ItemStack> rolled = rollAll(level, "cook/slots/campfire", random);
			for (ItemStack stack : rolled) {
				if (slot >= 4) {
					break;
				}
				if (!stack.isEmpty()) {
					addItem(level, items, slot, stack, 1);
					total[slot] = CAMPFIRE_COOK_TICKS;
					slot++;
				}
			}
			tag.put("Items", items);
			tag.putIntArray("CookingTimes", new int[4]);
			tag.putIntArray("CookingTotalTimes", total);
			return new StructureTemplate.StructureBlockInfo(info.pos(), info.state(), tag);
		}
		return info;
	}

	private static void addItem(ServerLevel level, ListTag items, int slot, ItemStack stack, int maxCount) {
		if (stack.isEmpty()) {
			return;
		}
		stack.setCount(Math.min(stack.getCount(), maxCount));
		Tag encoded = ItemStack.CODEC
			.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack)
			.result().orElse(null);
		if (encoded instanceof CompoundTag compound) {
			compound.putByte("Slot", (byte) slot);
			items.add(compound);
		}
	}

	private static ItemStack roll(ServerLevel level, String path, RandomSource random) {
		ObjectArrayList<ItemStack> items = rollAll(level, path, random);
		return items.isEmpty() ? ItemStack.EMPTY : items.get(0);
	}

	private static ObjectArrayList<ItemStack> rollAll(ServerLevel level, String path, RandomSource random) {
		ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, Ambrosia.id(path));
		LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
		LootParams params = new LootParams.Builder(level).create(LootContextParamSets.EMPTY);
		return table.getRandomItems(params, random);
	}
}
