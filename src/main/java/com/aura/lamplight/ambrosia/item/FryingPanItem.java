package com.aura.lamplight.ambrosia.item;

import com.aura.lamplight.ambrosia.food.PanFriedFoods;
import com.aura.lamplight.ambrosia.handson.PanFrying;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class FryingPanItem extends Item {
    public FryingPanItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        return handle(context.getLevel(), player, context.getItemInHand(), context.getClickedPos());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        return handle(level, player, player.getItemInHand(hand), null);
    }

    private InteractionResult handle(Level level, Player player, ItemStack pan, @Nullable BlockPos clicked) {
        if (PanFrying.isLoaded(pan)) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer cook) {
                if (player.isSecondaryUseActive()) {
                    PanFrying.take(pan, cook, server);
                } else {
                    PanFrying.toss(pan, cook, server);
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (clicked == null || !isLitCampfire(level, clicked)) {
            return InteractionResult.PASS;
        }
        if (!PanFriedFoods.isUncookedFood(level, player.getOffhandItem())) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer cook) {
            PanFrying.load(pan, cook, server, clicked);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack pan, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        super.inventoryTick(pan, level, owner, slot);
        if (slot == EquipmentSlot.MAINHAND && owner instanceof ServerPlayer player) {
            PanFrying.tick(pan, player, level);
        }
    }

    public static boolean isLitCampfire(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CampfireBlock)) {
            return false;
        }
        return CampfireBlock.isLitCampfire(state);
    }
}
