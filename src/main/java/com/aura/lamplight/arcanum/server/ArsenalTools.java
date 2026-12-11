package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import com.mojang.math.Transformation;
import org.joml.Vector3f;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@SuppressWarnings("all")
public final class ArsenalTools {
    private ArsenalTools() {}

    private static final String TAG_ORE_SENSE = "lamplight_ore_sense";
    private static final ThreadLocal<Boolean> BREAKING = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<Boolean> VEIN_MINING = ThreadLocal.withInitial(() -> false);

    public static boolean veinMining() {
        return VEIN_MINING.get();
    }

    private record GlowMark(ResourceKey<Level> dim, UUID entity, long until) {}

    private static final Set<UUID> WAS_SNEAKING = new HashSet<>();
    private static final List<GlowMark> GLOWS = new ArrayList<>();
    private static final Set<UUID> ACTIVE_GLOW_IDS = new HashSet<>();

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Display.BlockDisplay && entity.entityTags().contains(TAG_ORE_SENSE)
                    && !ACTIVE_GLOW_IDS.contains(entity.getUUID())) {
                entity.discard();
            }
        });
    }

    public static void clearPlayer(UUID id) {
        WAS_SNEAKING.remove(id);
    }

    static int lvl(ItemStack stack, ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        return RebuildHandler.lvl(stack, key);
    }

    public static int rodLevel(Player player, ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        int best = 0;
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.is(Items.FISHING_ROD)) {
                best = Math.max(best, lvl(stack, key));
            }
        }
        return best;
    }

    public static ItemStack consumeChum(Player player) {
        ItemStack rod = player.getMainHandItem();
        ItemStack bait = player.getOffhandItem();
        if (!rod.is(Items.FISHING_ROD) || lvl(rod, ArcanumEnchantments.CHUM) <= 0 || bait.isEmpty() || !isOrganic(bait)) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = bait.copyWithCount(1);
        if (!player.getAbilities().instabuild) {
            bait.shrink(1);
        }
        return taken;
    }

    public static void returnBait(Player player, ItemStack bait) {
        if (bait.isEmpty() || player.getAbilities().instabuild) {
            return;
        }
        ItemStack back = bait.copy();
        if (!player.getInventory().add(back) && !back.isEmpty()) {
            player.drop(back, false);
        }
    }

    private static boolean isOrganic(ItemStack stack) {
        return stack.has(net.minecraft.core.component.DataComponents.FOOD)
                || stack.is(Items.BONE_MEAL) || stack.is(Items.BONE) || stack.is(Items.ROTTEN_FLESH)
                || stack.is(Items.SPIDER_EYE) || stack.is(Items.WHEAT_SEEDS) || stack.is(Items.BEETROOT_SEEDS)
                || stack.is(Items.MELON_SEEDS) || stack.is(Items.PUMPKIN_SEEDS) || stack.is(Items.TORCHFLOWER_SEEDS)
                || stack.is(Items.KELP) || stack.is(Items.SEAGRASS);
    }

    public static void onBlockBroken(Level level, Player player, BlockPos pos, BlockState state, BlockEntity be) {
        if (BREAKING.get() || !(level instanceof ServerLevel server) || !(player instanceof ServerPlayer sp)) {
            return;
        }
        ItemStack tool = sp.getMainHandItem();
        if (tool.isEmpty()) {
            return;
        }
        int lode = lvl(tool, ArcanumEnchantments.LODE);
        int tunneler = lvl(tool, ArcanumEnchantments.TUNNELER);
        int sifter = lvl(tool, ArcanumEnchantments.SIFTER);
        if (lode + tunneler + sifter == 0) {
            return;
        }
        BREAKING.set(true);
        try {
            if (sifter > 0) {
                sift(server, pos, state, sifter);
            }
            if (lode > 0 && oreFamily(state) != null) {
                vein(server, sp, pos, state, lode);
            } else if (tunneler > 0 && !sp.isShiftKeyDown()) {
                tunnel(server, sp, pos, state, tunneler);
            }
        } finally {
            BREAKING.set(false);
        }
    }

    private static String oreFamily(BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (path.endsWith("_ore") || path.equals("ancient_debris")) {
            return path.replace("deepslate_", "");
        }
        return null;
    }

    private static void vein(ServerLevel level, ServerPlayer player, BlockPos origin, BlockState state, int lvl) {
        String family = oreFamily(state);
        int limit = 8 + 24 * lvl;
        int broken = 0;
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(origin);
        seen.add(origin);
        VEIN_MINING.set(true);
        try {
            while (!queue.isEmpty() && broken < limit) {
                BlockPos p = queue.poll();
                for (int dx = -1; dx <= 1 && broken < limit; dx++) {
                    for (int dy = -1; dy <= 1 && broken < limit; dy++) {
                        for (int dz = -1; dz <= 1 && broken < limit; dz++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            BlockPos n = p.offset(dx, dy, dz);
                            if (!seen.add(n) || !level.hasChunkAt(n)) continue;
                            BlockState ns = level.getBlockState(n);
                            if (!family.equals(oreFamily(ns)) || !player.hasCorrectToolForDrops(ns)) continue;
                            if (player.getMainHandItem().isEmpty()) return;
                            if (player.gameMode.destroyBlock(n)) {
                                broken++;
                                queue.add(n);
                            }
                        }
                    }
                }
            }
        } finally {
            VEIN_MINING.set(false);
        }
    }

    private static void tunnel(ServerLevel level, ServerPlayer player, BlockPos origin, BlockState state, int lvl) {
        Vec3 look = player.getLookAngle();
        Direction.Axis axis = Direction.getApproximateNearest(look.x, look.y, look.z).getAxis();
        List<BlockPos> extra = new ArrayList<>();
        if (lvl <= 1) {
            extra.add(axis == Direction.Axis.Y ? origin.relative(player.getDirection()) : origin.above());
        } else {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) continue;
                    extra.add(switch (axis) {
                        case X -> origin.offset(0, a, b);
                        case Y -> origin.offset(a, 0, b);
                        case Z -> origin.offset(a, b, 0);
                    });
                }
            }
        }
        float baseHardness = state.getDestroySpeed(level, origin);
        for (BlockPos p : extra) {
            if (!level.hasChunkAt(p)) continue;
            BlockState s = level.getBlockState(p);
            float hardness = s.getDestroySpeed(level, p);
            if (s.isAir() || hardness < 0.0F || hardness > baseHardness + 2.5F || !player.hasCorrectToolForDrops(s)) continue;
            if (player.getMainHandItem().isEmpty()) return;
            player.gameMode.destroyBlock(p);
        }
    }

    private static void sift(ServerLevel level, BlockPos pos, BlockState state, int lvl) {
        boolean diggable = state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY) || state.is(Blocks.SOUL_SAND) || state.is(Blocks.MUD);
        if (!diggable || level.getRandom().nextFloat() >= 0.07F * lvl) {
            return;
        }
        int roll = level.getRandom().nextInt(100);
        ItemStack find;
        if (roll < 30) find = new ItemStack(Items.FLINT);
        else if (roll < 52) find = new ItemStack(Items.BONE);
        else if (roll < 78) find = new ItemStack(Items.CLAY_BALL, 1 + level.getRandom().nextInt(2));
        else if (roll < 92) find = new ItemStack(Items.STICK, 1 + level.getRandom().nextInt(2));
        else find = new ItemStack(Items.GOLD_NUGGET);
        Block.popResource(level, pos, find);
    }

    public static void tickPlayer(ServerLevel level, ServerPlayer player, long now) {
        UUID id = player.getUUID();
        boolean sneaking = player.isShiftKeyDown();
        boolean was = sneaking ? !WAS_SNEAKING.add(id) : WAS_SNEAKING.remove(id);
        if (!sneaking || was) {
            return;
        }
        int lvl = lvl(player.getMainHandItem(), ArcanumEnchantments.ORE_SENSE);
        if (lvl <= 0) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (player.getCooldowns().isOnCooldown(held)) {
            return;
        }
        player.getCooldowns().addCooldown(held, 360 - 80 * lvl);
        pulse(level, player, lvl, now);
    }

    private static void pulse(ServerLevel level, ServerPlayer player, int lvl, long now) {
        int radius = 6 + 3 * lvl;
        BlockPos center = player.blockPosition();
        int found = 0;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (found >= 48) break;
            BlockState s = level.getBlockState(p);
            if (oreFamily(s) == null) continue;
            Display.BlockDisplay marker = EntityTypes.BLOCK_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
            if (marker == null) continue;
            marker.setBlockState(s);
            marker.setTransformation(new Transformation(new Vector3f(0.04F, 0.04F, 0.04F), null, new Vector3f(0.92F, 0.92F, 0.92F), null));
            marker.setPos(p.getX(), p.getY(), p.getZ());
            marker.setGlowingTag(true);
            marker.setGlowColorOverride(glowColor(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath()));
            marker.setNoGravity(true);
            marker.setInvulnerable(true);
            marker.addTag(TAG_ORE_SENSE);
            ACTIVE_GLOW_IDS.add(marker.getUUID());
            level.addFreshEntity(marker);
            GLOWS.add(new GlowMark(level.dimension(), marker.getUUID(), now + 80L + 20L * lvl));
            found++;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.PLAYERS, 1.0F, found > 0 ? 1.4F : 0.7F);
    }

    private static int glowColor(String path) {
        if (path.contains("diamond")) return 0x4AEDD9;
        if (path.contains("emerald")) return 0x17DD62;
        if (path.contains("lapis")) return 0x345EC3;
        if (path.contains("redstone")) return 0xFF2A2A;
        if (path.contains("gold")) return 0xFCEE4B;
        if (path.contains("copper")) return 0xE77C56;
        if (path.contains("iron")) return 0xD8AF93;
        if (path.contains("coal")) return 0x8A8A8A;
        if (path.contains("quartz")) return 0xEEEEEE;
        if (path.contains("debris")) return 0xB5714A;
        return 0xFFFFFF;
    }

    public static void tickGlobal(MinecraftServer server) {
        if (GLOWS.isEmpty()) {
            return;
        }
        Iterator<GlowMark> it = GLOWS.iterator();
        while (it.hasNext()) {
            GlowMark g = it.next();
            ServerLevel level = server.getLevel(g.dim());
            Entity entity = level == null ? null : level.getEntity(g.entity());
            if (entity == null || entity.isRemoved()) {
                ACTIVE_GLOW_IDS.remove(g.entity());
                it.remove();
            } else if (level.getGameTime() >= g.until()) {
                entity.discard();
                ACTIVE_GLOW_IDS.remove(g.entity());
                it.remove();
            }
        }
    }

    public static void removeAllGlows(MinecraftServer server) {
        for (GlowMark g : GLOWS) {
            ServerLevel level = server.getLevel(g.dim());
            Entity entity = level == null ? null : level.getEntity(g.entity());
            if (entity != null) {
                entity.discard();
            }
        }
        GLOWS.clear();
        ACTIVE_GLOW_IDS.clear();
    }
}
