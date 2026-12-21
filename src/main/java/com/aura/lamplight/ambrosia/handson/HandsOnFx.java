package com.aura.lamplight.ambrosia.handson;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public interface HandsOnFx {
    void panLoaded(ServerLevel level, ServerPlayer cook, BlockPos fire, ItemStack food);

    void panFrying(ServerLevel level, ServerPlayer cook, BlockPos fire, float down, float up, int batch);

    void panSideDone(ServerLevel level, ServerPlayer cook, BlockPos fire);

    void panTossed(ServerLevel level, ServerPlayer cook);

    void panServed(ServerLevel level, ServerPlayer cook, ItemStack result);

    void panEmptied(ServerLevel level, ServerPlayer cook);

    void potStirred(ServerLevel level, ServerPlayer cook, BlockPos pos, BlockState state, float progress);
    
    void potNotCooking(ServerLevel level, ServerPlayer cook, BlockPos pos);
}
