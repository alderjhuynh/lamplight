package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerInteractionAnimations;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class BlockUseAnimationMixin {
    @Unique private BlockState puppeteer$before;
    @Unique private ItemStack puppeteer$held;
    @Unique private AbstractContainerMenu puppeteer$menu;

    @Inject(method = "useItemOn", at = @At("HEAD"))
    private void puppeteer$rememberUse(final ServerPlayer player, final Level level, final ItemStack itemStack,
            final InteractionHand hand, final BlockHitResult hitResult, final CallbackInfoReturnable<InteractionResult> cir) {
        this.puppeteer$before = level.getBlockState(hitResult.getBlockPos());
        this.puppeteer$held = itemStack.copy();
        this.puppeteer$menu = player.containerMenu;
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void puppeteer$animateUse(final ServerPlayer player, final Level level, final ItemStack itemStack,
            final InteractionHand hand, final BlockHitResult hitResult, final CallbackInfoReturnable<InteractionResult> cir) {
        if (player.isSpectator() || !cir.getReturnValue().consumesAction() || this.puppeteer$before == null) {
            return;
        }
        BlockPos pos = hitResult.getBlockPos();
        PlayerInteractionAnimations.blockUsed(player, hand, this.puppeteer$held, this.puppeteer$before,
                level.getBlockState(pos), player.containerMenu != this.puppeteer$menu);
    }
}
