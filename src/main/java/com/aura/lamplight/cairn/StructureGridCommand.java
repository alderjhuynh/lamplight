package com.aura.lamplight.cairn;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StructureBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;

public final class StructureGridCommand {
	private static final int DEFAULT_ROW_WIDTH = 160;
	private static final int GAP = 6;
	private static final BlockPos STRUCTURE_OFFSET = new BlockPos(0, 1, 0);
	private static final String REPORT_FILE = "lamplight_structure_grid_report.txt";
	private static final int MAX_POSITIONS_LISTED = 12;
	private static final int QUIET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
	private static final Set<String> AIR_NAMES = Set.of(
		"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void");

	private StructureGridCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("cairn")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("structuregrid")
					.then(Commands.argument("prefix", IdentifierArgument.id())
						.suggests(StructureGridCommand::suggestPrefixes)
						.executes(ctx -> run(ctx, DEFAULT_ROW_WIDTH, true))
						.then(Commands.argument("rowWidth", IntegerArgumentType.integer(32, 1024))
							.executes(ctx -> run(ctx, IntegerArgumentType.getInteger(ctx, "rowWidth"), true))
							.then(Commands.argument("platform", BoolArgumentType.bool())
								.executes(ctx -> run(ctx,
									IntegerArgumentType.getInteger(ctx, "rowWidth"),
									BoolArgumentType.getBool(ctx, "platform")))))))));
	}

	private static CompletableFuture<Suggestions> suggestPrefixes(
		CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
		TreeSet<String> out = new TreeSet<>();
		ctx.getSource().getServer().getStructureManager().listTemplates().forEach(id -> {
			String path = id.getPath();
			int slash = path.indexOf('/');
			while (slash >= 0) {
				out.add(id.getNamespace() + ":" + path.substring(0, slash));
				slash = path.indexOf('/', slash + 1);
			}
		});
		return SharedSuggestionProvider.suggest(out, builder);
	}

	private record Entry(Identifier id, StructureTemplate template, String group) {
		Vec3i size() {
			return template.getSize();
		}
	}

	private static int run(CommandContext<CommandSourceStack> ctx, int rowWidth, boolean platform) {
		CommandSourceStack source = ctx.getSource();
		ServerLevel level = source.getLevel();
		MinecraftServer server = source.getServer();
		StructureTemplateManager manager = server.getStructureManager();
		Identifier prefix = IdentifierArgument.getId(ctx, "prefix");

		List<Identifier> ids = manager.listTemplates()
			.filter(id -> id.getNamespace().equals(prefix.getNamespace()) && id.getPath().startsWith(prefix.getPath()))
			.sorted((a, b) -> natural(a.getPath(), b.getPath()))
			.toList();
		if (ids.isEmpty()) {
			source.sendFailure(Component.literal("No structure templates match " + prefix));
			return 0;
		}

		List<Entry> entries = new ArrayList<>();
		int unloadable = 0;
		for (Identifier id : ids) {
			Optional<StructureTemplate> template = manager.get(id);
			if (template.isEmpty()) {
				Cairn.LOGGER.warn("structuregrid: could not load template {}", id);
				unloadable++;
				continue;
			}
			String path = id.getPath();
			int slash = path.lastIndexOf('/');
			entries.add(new Entry(id, template.get(), slash < 0 ? "" : path.substring(0, slash)));
		}
		if (entries.isEmpty()) {
			source.sendFailure(Component.literal("None of the matching templates could be loaded; see the log."));
			return 0;
		}

		int maxHeight = entries.stream().mapToInt(e -> e.size().getY()).max().orElse(1);
		BlockPos here = BlockPos.containing(source.getPosition());
		int baseY = here.getY() - 1;
		if (baseY < level.getMinY() || baseY + STRUCTURE_OFFSET.getY() + maxHeight - 1 > level.getMaxY()) {
			source.sendFailure(Component.literal("Not enough vertical room here for the tallest structure ("
				+ maxHeight + " blocks). Move to a more reasonable height."));
			return 0;
		}

		Map<String, Integer> totalMissing = new TreeMap<>();
		StringBuilder report = new StringBuilder();
		report.append("Lamplight structure grid report\n")
			.append("prefix: ").append(prefix).append("\n")
			.append("origin (north-west corner, structure block level): ")
			.append(here.getX()).append(' ').append(baseY).append(' ').append(here.getZ()).append("\n")
			.append("Coordinates below are relative to each structure's own min corner.\n")
			.append("Blocks listed here were missing from this game, so they loaded as air and were replaced")
			.append(" by magenta concrete in the world.\n\n");

		int x = 0;
		int z = 0;
		int rowDepth = 0;
		String lastGroup = null;
		int placed = 0;
		int structuresWithMissing = 0;

		for (Entry entry : entries) {
			Vec3i size = entry.size();
			if (lastGroup != null && !entry.group().equals(lastGroup)) {
				z += rowDepth + GAP * 2;
				x = 0;
				rowDepth = 0;
			} else if (x > 0 && x + size.getX() > rowWidth) {
				z += rowDepth + GAP;
				x = 0;
				rowDepth = 0;
			}
			lastGroup = entry.group();

			BlockPos blockPos = new BlockPos(here.getX() + x, baseY, here.getZ() + z);
			Map<String, List<BlockPos>> missing = placeEntry(level, entry, blockPos, platform);
			placed++;

			report.append(entry.id()).append("  @ ")
				.append(blockPos.getX()).append(' ').append(blockPos.getY()).append(' ').append(blockPos.getZ())
				.append("  size ").append(size.getX()).append('x').append(size.getY()).append('x').append(size.getZ())
				.append('\n');
			if (!missing.isEmpty()) {
				structuresWithMissing++;
				missing.forEach((name, positions) -> {
					totalMissing.merge(name, positions.size(), Integer::sum);
					report.append("    ").append(name).append(" x").append(positions.size()).append("  at");
					for (int i = 0; i < Math.min(MAX_POSITIONS_LISTED, positions.size()); i++) {
						BlockPos p = positions.get(i);
						report.append(" (").append(p.getX()).append(',').append(p.getY()).append(',').append(p.getZ()).append(')');
					}
					if (positions.size() > MAX_POSITIONS_LISTED) {
						report.append(" ...");
					}
					report.append('\n');
				});
			}

			x += size.getX() + GAP;
			rowDepth = Math.max(rowDepth, size.getZ());
		}

		report.append("\nMissing block totals:\n");
		totalMissing.forEach((name, count) -> report.append("  ").append(name).append(" x").append(count).append('\n'));

		Path reportPath = FabricLoader.getInstance().getGameDir().resolve(REPORT_FILE);
		boolean wrote = false;
		try {
			Files.writeString(reportPath, report.toString());
			wrote = true;
		} catch (IOException e) {
			Cairn.LOGGER.warn("structuregrid: could not write report to {}", reportPath, e);
		}
		Cairn.LOGGER.info("structuregrid: placed {} structures, {} with missing blocks ({} block types)",
			placed, structuresWithMissing, totalMissing.size());
		totalMissing.forEach((name, count) -> Cairn.LOGGER.info("structuregrid: missing {} x{}", name, count));

		String summary = "Placed " + placed + " structures with structure blocks. "
			+ structuresWithMissing + " had blocks missing from this game (" + totalMissing.size()
			+ " block types, shown as magenta concrete)."
			+ (unloadable > 0 ? " " + unloadable + " could not be loaded." : "")
			+ (wrote ? " Report: " + REPORT_FILE : "");
		source.sendSuccess(() -> Component.literal(summary), true);
		return placed;
	}

	private static Map<String, List<BlockPos>> placeEntry(
		ServerLevel level, Entry entry, BlockPos blockPos, boolean platform) {
		Vec3i size = entry.size();
		BlockPos structurePos = blockPos.offset(STRUCTURE_OFFSET);

		clearArea(level, structurePos, size);
		if (platform) {
			BlockState floor = Blocks.SMOOTH_STONE.defaultBlockState();
			for (int dx = 0; dx < size.getX(); dx++) {
				for (int dz = 0; dz < size.getZ(); dz++) {
					level.setBlock(blockPos.offset(dx, 0, dz), floor, QUIET_FLAGS);
				}
			}
		}

		StructurePlaceSettings settings = new StructurePlaceSettings().setIgnoreEntities(false);
		entry.template().placeInWorld(level, structurePos, structurePos, settings,
			StructureBlockEntity.createRandom(0L), Block.UPDATE_CLIENTS);

		CompoundTag raw = readRaw(level.getServer(), entry.id());
		Map<String, List<BlockPos>> missing = findLostBlocks(level, raw, structurePos);
		BlockState placeholder = Blocks.CONCRETE.pick(DyeColor.MAGENTA).defaultBlockState();
		for (List<BlockPos> positions : missing.values()) {
			for (BlockPos rel : positions) {
				level.setBlock(structurePos.offset(rel), placeholder, QUIET_FLAGS);
			}
		}

		boolean hasEntities = raw != null && !raw.getListOrEmpty("entities").isEmpty();
		placeStructureBlock(level, entry, blockPos, hasEntities);
		return missing;
	}

	private static void clearArea(ServerLevel level, BlockPos origin, Vec3i size) {
		BlockState air = Blocks.AIR.defaultBlockState();
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int dx = 0; dx < size.getX(); dx++) {
			for (int dy = 0; dy < size.getY(); dy++) {
				for (int dz = 0; dz < size.getZ(); dz++) {
					p.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					BlockEntity be = level.getBlockEntity(p);
					if (be != null) {
						level.removeBlockEntity(p);
					}
					level.setBlock(p, air, QUIET_FLAGS);
				}
			}
		}
		AABB box = new AABB(origin.getX(), origin.getY(), origin.getZ(),
			origin.getX() + size.getX(), origin.getY() + size.getY(), origin.getZ() + size.getZ());
		for (Entity e : level.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof Player))) {
			e.discard();
		}
	}

	private static void placeStructureBlock(ServerLevel level, Entry entry, BlockPos blockPos, boolean hasEntities) {
		BlockState state = Blocks.STRUCTURE_BLOCK.defaultBlockState().setValue(StructureBlock.MODE, StructureMode.SAVE);
		level.setBlock(blockPos, state, Block.UPDATE_CLIENTS);
		if (level.getBlockEntity(blockPos) instanceof StructureBlockEntity be) {
			be.setStructureName(entry.id());
			be.setStructurePos(STRUCTURE_OFFSET);
			be.setStructureSize(entry.size());
			be.setIgnoreEntities(!hasEntities);
			be.setShowBoundingBox(true);
			be.setChanged();
			level.sendBlockUpdated(blockPos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	private static Map<String, List<BlockPos>> findLostBlocks(ServerLevel level, CompoundTag raw, BlockPos structurePos) {
		Map<String, List<BlockPos>> lost = new LinkedHashMap<>();
		if (raw == null) {
			return lost;
		}
		ListTag palette = raw.getListOrEmpty("palette");
		if (palette.isEmpty()) {
			ListTag palettes = raw.getListOrEmpty("palettes");
			if (!palettes.isEmpty()) {
				palette = palettes.getListOrEmpty(0);
			}
		}
		ListTag blocks = raw.getListOrEmpty("blocks");
		for (int i = 0; i < blocks.size(); i++) {
			CompoundTag block = blocks.getCompoundOrEmpty(i);
			int stateIndex = block.getIntOr("state", -1);
			if (stateIndex < 0 || stateIndex >= palette.size()) {
				continue;
			}
			String name = palette.getCompoundOrEmpty(stateIndex).getStringOr("Name", "minecraft:air");
			if (AIR_NAMES.contains(name)) {
				continue;
			}
			ListTag pos = block.getListOrEmpty("pos");
			BlockPos rel = new BlockPos(pos.getIntOr(0, 0), pos.getIntOr(1, 0), pos.getIntOr(2, 0));
			if (level.getBlockState(structurePos.offset(rel)).isAir()) {
				lost.computeIfAbsent(name, k -> new ArrayList<>()).add(rel);
			}
		}
		return lost;
	}

	private static CompoundTag readRaw(MinecraftServer server, Identifier id) {
		Path saved = server.getWorldPath(LevelResource.GENERATED_DIR)
			.resolve(id.getNamespace()).resolve("structure").resolve(id.getPath() + ".nbt");
		try {
			if (Files.isRegularFile(saved)) {
				return NbtIo.readCompressed(saved, NbtAccounter.unlimitedHeap());
			}
			Identifier file = Identifier.fromNamespaceAndPath(id.getNamespace(), "structure/" + id.getPath() + ".nbt");
			Optional<Resource> resource = server.getResourceManager().getResource(file);
			if (resource.isPresent()) {
				try (InputStream in = resource.get().open()) {
					return NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
				}
			}
		} catch (IOException e) {
			Cairn.LOGGER.warn("structuregrid: could not read raw NBT for {}", id, e);
		}
		return null;
	}

	private static int natural(String a, String b) {
		int i = 0;
		int j = 0;
		while (i < a.length() && j < b.length()) {
			char ca = a.charAt(i);
			char cb = b.charAt(j);
			if (Character.isDigit(ca) && Character.isDigit(cb)) {
				int si = i;
				int sj = j;
				while (i < a.length() && Character.isDigit(a.charAt(i))) i++;
				while (j < b.length() && Character.isDigit(b.charAt(j))) j++;
				String na = a.substring(si, i).replaceFirst("^0+(?=.)", "");
				String nb = b.substring(sj, j).replaceFirst("^0+(?=.)", "");
				if (na.length() != nb.length()) return na.length() - nb.length();
				int c = na.compareTo(nb);
				if (c != 0) return c;
			} else {
				if (ca != cb) return ca - cb;
				i++;
				j++;
			}
		}
		return (a.length() - i) - (b.length() - j);
	}
}
