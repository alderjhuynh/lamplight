package com.aura.lamplight.ambrosia.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class AmbrosiaCropBlock extends CropBlock {
    public static final IntegerProperty AGE_6 = IntegerProperty.create("age", 0, 6);

    private VoxelShape[] shapes;

    protected AmbrosiaCropBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape[] local = this.shapes;
        if (local == null) {
            int maxAge = this.getMaxAge();
            local = Block.boxes(maxAge, age -> Block.column(16.0, 0.0, 2.0 + 14.0 * age / maxAge));
            this.shapes = local;
        }
        return local[this.getAge(state)];
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(this.getAgeProperty());
    }
}
