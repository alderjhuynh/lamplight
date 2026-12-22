package com.aura.lamplight.picturesque.tpcam.api.client.world.phys;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

public interface BlockCollisionPredicate {
   boolean hasNoCollision(BlockState var1, BlockGetter var2, BlockPos var3);
}
