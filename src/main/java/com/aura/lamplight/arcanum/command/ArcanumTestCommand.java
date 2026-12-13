package com.aura.lamplight.arcanum.command;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.enchantment.RemovedEnchantments;
import com.aura.lamplight.arcanum.synergy.Synergies;
import com.aura.lamplight.arcanum.synergy.Synergy;
import com.aura.lamplight.arcanum.synergy.Synergy.Part;
import com.aura.lamplight.armory.ModItems;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ArcanumTestCommand {
    private static final int CHEST_SIZE = 27;
    private static final int GRID_COLUMNS = 4;

    private ArcanumTestCommand() {}

    private record Candidate(Item item, String category) {}

    private record TestStack(ItemStack stack, String category) {}

    private record TestChest(Component label, List<ItemStack> items) {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("arcanumtest")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(ArcanumTestCommand::run)));
    }

    private static int run(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        HolderLookup.RegistryLookup<Enchantment> enchants =
                level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        List<Candidate> candidates = candidates();

        Map<String, List<ItemStack>> byCategory = new LinkedHashMap<>();
        for (Candidate candidate : candidates) {
            byCategory.putIfAbsent(candidate.category(), new ArrayList<>());
        }

        List<String> skipped = new ArrayList<>();
        List<Holder.Reference<Enchantment>> sorted = enchants.listElements()
                .filter(holder -> !RemovedEnchantments.isRemoved(holder))
                .sorted(Comparator.comparing(holder -> holder.key().identifier().toString()))
                .toList();

        for (Holder.Reference<Enchantment> holder : sorted) {
            int enchantLevel = holder.value().getMaxLevel();
            TestStack test = makeEnchanted(holder, null, enchantLevel, candidates);
            if (test == null) {
                skipped.add(holder.key().identifier().toString());
                continue;
            }
            byCategory.get(test.category()).add(test.stack());
        }

        List<TestChest> chests = new ArrayList<>();
        for (Map.Entry<String, List<ItemStack>> entry : byCategory.entrySet()) {
            addPagedChests(chests, "Arcanum Test - " + entry.getKey(), entry.getValue());
        }

        for (Synergy synergy : Synergies.ALL) {
            List<ItemStack> items = synergyItems(synergy, enchants, candidates);
            if (items.isEmpty()) {
                skipped.add("synergy:" + synergy.id());
                continue;
            }
            Component label = Component.literal("Arcanum Synergy - ")
                    .append(Component.translatable("synergy.lamplight." + synergy.id()));
            chests.add(new TestChest(label, List.copyOf(items)));
        }

        if (chests.isEmpty()) {
            source.sendFailure(Component.literal("No Arcanum test items could be built."));
            return 0;
        }

        Direction forward = facing(source);
        BlockPos origin = BlockPos.containing(source.getPosition()).relative(forward, 3);
        Direction right = forward.getClockWise();
        int placedItems = 0;

        for (int i = 0; i < chests.size(); i++) {
            int column = i % GRID_COLUMNS;
            int row = i / GRID_COLUMNS;
            BlockPos pos = origin.offset(
                    right.getStepX() * column * 2 + forward.getStepX() * row * 2,
                    0,
                    right.getStepZ() * column * 2 + forward.getStepZ() * row * 2);
            pos = findAir(level, pos);

            TestChest chest = chests.get(i);
            placeChest(level, pos, chest, forward);
            placedItems += chest.items().size();
        }

        int chestCount = chests.size();
        int itemCount = placedItems;
        BlockPos messagePos = origin;
        source.sendSuccess(() -> Component.literal("Spawned " + chestCount + " labelled Arcanum test chests ("
                + itemCount + " items) at " + messagePos.getX() + ", " + messagePos.getY() + ", "
                + messagePos.getZ() + ". Synergy chests are last."), false);

        if (!skipped.isEmpty()) {
            String list = String.join(", ", skipped);
            source.sendSuccess(() -> Component.literal("No test item for: " + list), false);
        }
        return chestCount;
    }

    private static Direction facing(CommandSourceStack source) {
        return Direction.fromYRot(source.getRotation().y);
    }

    private static void addPagedChests(List<TestChest> chests, String baseLabel, List<ItemStack> items) {
        if (items.isEmpty()) return;
        int pages = (items.size() + CHEST_SIZE - 1) / CHEST_SIZE;
        for (int page = 0; page < pages; page++) {
            int from = page * CHEST_SIZE;
            int to = Math.min(from + CHEST_SIZE, items.size());
            String label = pages == 1 ? baseLabel : baseLabel + " (" + (page + 1) + "/" + pages + ")";
            chests.add(new TestChest(Component.literal(label), List.copyOf(items.subList(from, to))));
        }
    }

    private static @Nullable TestStack makeEnchanted(
            Holder<Enchantment> holder,
            @Nullable EquipmentSlot requiredSlot,
            int level,
            List<Candidate> candidates) {
        for (Candidate candidate : candidates) {
            ItemStack stack = new ItemStack(candidate.item());
            if (requiredSlot != null && !equipsInSlot(stack, requiredSlot)) continue;
            if (!ArcanumEnchantmentHelper.canApplyEnchantment(stack, holder, level)) continue;
            stack.enchant(holder, level);
            return new TestStack(stack, candidate.category());
        }
        return null;
    }

    private static boolean equipsInSlot(ItemStack stack, EquipmentSlot slot) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) {
            return equippable == null;
        }
        return equippable != null && equippable.slot() == slot;
    }

    private static List<ItemStack> synergyItems(
            Synergy synergy,
            HolderLookup.RegistryLookup<Enchantment> enchants,
            List<Candidate> candidates) {
        List<Part> parts = new ArrayList<>();
        collectParts(synergy, parts);

        boolean oneSlot = parts.stream().allMatch(part -> part.slot() == null)
                || (parts.getFirst().slot() != null
                        && parts.stream().allMatch(part -> part.slot() == parts.getFirst().slot()));
        if (oneSlot) {
            ItemStack combined = combinedItem(parts, enchants, candidates);
            if (combined != null) return List.of(combined);
        }

        List<ItemStack> items = new ArrayList<>();
        for (Part part : parts) {
            Holder.Reference<Enchantment> holder = enchants.getOrThrow(part.enchant());
            TestStack test = makeEnchanted(holder, part.slot(), holder.value().getMaxLevel(), candidates);
            if (test != null && !items.contains(test.stack())) {
                items.add(test.stack());
            }
        }
        return items;
    }

    private static void collectParts(Synergy synergy, List<Part> parts) {
        if (synergy.requires() != null) {
            collectParts(synergy.requires(), parts);
        }
        for (Part part : synergy.parts()) {
            if (!parts.contains(part)) parts.add(part);
        }
    }

    private static @Nullable ItemStack combinedItem(
            List<Part> parts,
            HolderLookup.RegistryLookup<Enchantment> enchants,
            List<Candidate> candidates) {
        outer:
        for (Candidate candidate : candidates) {
            ItemStack stack = new ItemStack(candidate.item());
            for (Part part : parts) {
                Holder.Reference<Enchantment> holder = enchants.getOrThrow(part.enchant());
                int level = holder.value().getMaxLevel();
                if (!ArcanumEnchantmentHelper.canApplyEnchantment(stack, holder, level)) continue outer;
                stack.enchant(holder, level);
            }
            return stack;
        }
        return null;
    }

    private static void placeChest(ServerLevel level, BlockPos pos, TestChest chest, Direction facing) {
        BlockState state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing.getOpposite());
        if (!level.setBlockAndUpdate(pos, state)) return;
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity container) {
            container.applyComponents(
                    DataComponentMap.builder()
                            .set(DataComponents.CUSTOM_NAME, chest.label())
                            .build(),
                    DataComponentPatch.EMPTY);
            container.clearContent();
            for (int i = 0; i < chest.items().size(); i++) {
                container.setItem(i, chest.items().get(i));
            }
            container.setChanged();
        }
    }

    private static BlockPos findAir(ServerLevel level, BlockPos pos) {
        for (int i = 0; i < 4 && !level.isEmptyBlock(pos); i++) {
            pos = pos.above();
        }
        return pos;
    }

    private static List<Candidate> candidates() {
        return List.of(
                new Candidate(Items.NETHERITE_HELMET, "Helmets"),
                new Candidate(Items.NETHERITE_CHESTPLATE, "Chestplates"),
                new Candidate(Items.NETHERITE_LEGGINGS, "Leggings"),
                new Candidate(Items.NETHERITE_BOOTS, "Boots"),
                new Candidate(Items.NETHERITE_PICKAXE, "Pickaxes"),
                new Candidate(Items.NETHERITE_SHOVEL, "Shovels"),
                new Candidate(Items.NETHERITE_HOE, "Hoes"),
                new Candidate(Items.SHEARS, "Shears"),
                new Candidate(Items.FISHING_ROD, "Fishing Rods"),
                new Candidate(Items.NETHERITE_SWORD, "Swords"),
                new Candidate(Items.NETHERITE_AXE, "Axes"),
                new Candidate(ModItems.NETHERITE_GREATSWORD, "Greatswords"),
                new Candidate(ModItems.NETHERITE_DAGGER, "Daggers"),
                new Candidate(ModItems.NETHERITE_RAPIER, "Rapiers"),
                new Candidate(ModItems.NETHERITE_SCYTHE, "Scythes"),
                new Candidate(Items.NETHERITE_SPEAR, "Spears"),
                new Candidate(ModItems.NETHERITE_CHAKRAM, "Chakrams"),
                new Candidate(Items.MACE, "Maces"),
                new Candidate(Items.TRIDENT, "Tridents"),
                new Candidate(Items.BOW, "Bows"),
                new Candidate(Items.CROSSBOW, "Crossbows"),
                new Candidate(Items.SHIELD, "Shields")
        );
    }
}
