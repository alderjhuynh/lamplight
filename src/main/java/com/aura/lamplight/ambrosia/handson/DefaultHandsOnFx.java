package com.aura.lamplight.ambrosia.handson;

import com.aura.lamplight.ambrosia.AmbrosiaSounds;
import com.aura.lamplight.ambrosia.block.CampfireCookingPotBlock;
import com.aura.lamplight.ambrosia.block.PotParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class DefaultHandsOnFx implements HandsOnFx {
    private static final int BAR = 8;

    @Override
    public void panLoaded(ServerLevel level, ServerPlayer cook, BlockPos fire, ItemStack food) {
        level.playSound(null, fire, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 1.3F);
        cook.sendOverlayMessage(Component.translatable("handson.lamplight.pan.loaded", food.getHoverName()));
    }

    @Override
    public void panFrying(ServerLevel level, ServerPlayer cook, BlockPos fire, float down, float up, int batch) {
        Vec3 at = Vec3.atBottomCenterOf(fire);
        level.sendParticles(ParticleTypes.SMOKE, at.x, at.y + 0.9, at.z, 2, 0.15, 0.1, 0.15, 0.01);
        if (level.getRandom().nextInt(3) == 0) {
            level.playSound(null, fire, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F,
                    1.1F + level.getRandom().nextFloat() * 0.3F);
        }
        cook.sendOverlayMessage(Component.translatable("handson.lamplight.pan.status", bar(down), bar(up)));
    }

    @Override
    public void panSideDone(ServerLevel level, ServerPlayer cook, BlockPos fire) {
        level.playSound(null, fire, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 1.6F);
        cook.sendOverlayMessage(Component.translatable("handson.lamplight.pan.toss_now"));
    }

    @Override
    public void panTossed(ServerLevel level, ServerPlayer cook) {
        level.playSound(null, cook, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.PLAYERS, 0.7F, 1.5F);
        Vec3 look = cook.getLookAngle();
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cook.getX() + look.x, cook.getY() + 1.2, cook.getZ() + look.z,
                3, 0.1, 0.1, 0.1, 0.02);
    }

    @Override
    public void panServed(ServerLevel level, ServerPlayer cook, ItemStack result) {
        level.playSound(null, cook, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.PLAYERS, 0.8F, 1.0F);
        level.playSound(null, cook.blockPosition(), SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 1.2F);
        Vec3 look = cook.getLookAngle();
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cook.getX() + look.x, cook.getY() + 1.2, cook.getZ() + look.z,
                6, 0.1, 0.1, 0.1, 0.03);
        cook.sendOverlayMessage(Component.translatable("handson.lamplight.pan.served", result.getHoverName()));
    }

    @Override
    public void panEmptied(ServerLevel level, ServerPlayer cook) {
        level.playSound(null, cook, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.0F);
    }

    @Override
    public void potStirred(ServerLevel level, ServerPlayer cook, BlockPos pos, BlockState state, float progress) {
        int color = state.getValue(CampfireCookingPotBlock.FLUID).color();
        level.sendParticles(ColorParticleOption.create(PotParticles.COOKING_POT_BUBBLE, color),
                pos.getX() + 0.5, pos.getY() + 0.875, pos.getZ() + 0.5, 4, 0.2, 0.0, 0.2, 0.005);
        level.playSound(null, pos, AmbrosiaSounds.COOKING_POT_INSERT, SoundSource.BLOCKS, 0.5F, 1.3F + level.getRandom().nextFloat() * 0.2F);
        cook.sendOverlayMessage(Component.translatable("handson.lamplight.pot.stirring", Math.round(progress * 100.0F)));
    }

    @Override
    public void potNotCooking(ServerLevel level, ServerPlayer cook, BlockPos pos) {
        cook.sendOverlayMessage(Component.translatable("handson.lamplight.pot.not_cooking"));
    }

    private static String bar(float done) {
        int filled = Math.round(Math.min(1.0F, Math.max(0.0F, done)) * BAR);
        return "\u25AE".repeat(filled) + "\u25AF".repeat(BAR - filled);
    }
}
