package com.aura.lamplight.picturesque;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class HeldLight {
    private HeldLight() {}

    private record Glow(ResourceKey<Level> dimension, BlockPos pos) {}

    private static final Map<UUID, Glow> ACTIVE = new HashMap<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                update(player);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> remove(server, handler.getPlayer().getUUID()));
        ServerLifecycleEvents.SERVER_STOPPING.register(HeldLight::removeAll);
    }

    public static int emission(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) return 0;
        return Math.max(0, Math.min(15, blockItem.getBlock().defaultBlockState().getLightEmission()));
    }

    public static int heldLevel(ServerPlayer player) {
        return Math.max(emission(player.getMainHandItem()), emission(player.getOffhandItem()));
    }

    public static void update(ServerPlayer player) {
        UUID id = player.getUUID();
        Glow current = ACTIVE.get(id);
        int light = player.isAlive() && !player.isSpectator() && player.level() instanceof ServerLevel
                ? heldLevel(player) : 0;
        if (light <= 0) {
            if (current != null) {
                ACTIVE.remove(id);
                remove(player.level() instanceof ServerLevel l ? l.getServer() : null, current);
            }
            return;
        }

        ServerLevel level = (ServerLevel) player.level();
        BlockPos target = chooseTarget(level, player, current);
        if (target == null) {
            if (current != null) {
                ACTIVE.remove(id);
                remove(level.getServer(), current);
            }
            return;
        }

        if (current != null && current.dimension().equals(level.dimension()) && current.pos().equals(target)) {
            BlockState state = level.getBlockState(target);
            if (!state.is(Blocks.LIGHT) || state.getValue(LightBlock.LEVEL) != light) place(level, target, light);
            return;
        }

        if (current != null) remove(level.getServer(), current);
        place(level, target, light);
        ACTIVE.put(id, new Glow(level.dimension(), target));
    }

    public static void remove(MinecraftServer server, UUID id) {
        Glow glow = ACTIVE.remove(id);
        if (glow != null) remove(server, glow);
    }

    public static void removeAll(MinecraftServer server) {
        Iterator<Glow> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            remove(server, it.next());
            it.remove();
        }
    }

    private static BlockPos chooseTarget(ServerLevel level, ServerPlayer player, Glow current) {
        BlockPos eye = BlockPos.containing(player.getEyePosition());
        BlockPos feet = player.blockPosition();
        for (BlockPos candidate : new BlockPos[] {eye, feet}) {
            if (!level.hasChunkAt(candidate)) continue;
            if (isOwn(current, level, candidate) || canHost(level.getBlockState(candidate))) return candidate;
        }
        return null;
    }

    private static boolean isOwn(Glow current, ServerLevel level, BlockPos pos) {
        return current != null && current.dimension().equals(level.dimension()) && current.pos().equals(pos);
    }

    private static boolean canHost(BlockState state) {
        return state.isAir() || (state.is(Blocks.WATER) && state.getFluidState().isSource());
    }

    private static void place(ServerLevel level, BlockPos pos, int light) {
        BlockState existing = level.getBlockState(pos);
        boolean water = !existing.isAir() && existing.getFluidState().isSource();
        if (!existing.isAir() && !water && !existing.is(Blocks.LIGHT)) return;
        if (existing.is(Blocks.LIGHT)) water = existing.getValue(LightBlock.WATERLOGGED);
        level.setBlock(pos, Blocks.LIGHT.defaultBlockState()
                .setValue(LightBlock.LEVEL, light)
                .setValue(LightBlock.WATERLOGGED, water), Block.UPDATE_CLIENTS);
    }

    private static void remove(MinecraftServer server, Glow glow) {
        if (server == null) return;
        ServerLevel level = server.getLevel(glow.dimension());
        if (level == null || !level.hasChunkAt(glow.pos())) return;
        BlockState state = level.getBlockState(glow.pos());
        if (state.is(Blocks.LIGHT)) {
            level.setBlock(glow.pos(), state.getFluidState().createLegacyBlock(), Block.UPDATE_CLIENTS);
        }
    }
}
