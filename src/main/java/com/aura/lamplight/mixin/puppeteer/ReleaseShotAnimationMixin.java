package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerActionAnimations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BowItem.class)
public abstract class ReleaseShotAnimationMixin {
    @Inject(method = "releaseUsing", at = @At("RETURN"))
    private void puppeteer$animateRelease(final ItemStack itemStack, final Level level, final LivingEntity entity,
            final int remainingTime, final CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof ServerPlayer player && cir.getReturnValue()) {
            PlayerActionAnimations.playWithHead(player, "bow_shoot", "bow_shoot_head_movement", player.getUsedItemHand());
        }
    }
}
