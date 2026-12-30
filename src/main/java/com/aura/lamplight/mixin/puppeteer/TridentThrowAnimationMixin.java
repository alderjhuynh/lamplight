package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerActionAnimations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TridentItem.class)
public abstract class TridentThrowAnimationMixin {
    @Inject(method = "releaseUsing", at = @At("RETURN"))
    private void puppeteer$animateThrow(final ItemStack itemStack, final Level level, final LivingEntity entity,
            final int remainingTime, final CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof ServerPlayer player && cir.getReturnValue() && !player.isAutoSpinAttack()) {
            PlayerActionAnimations.playWithHead(player, "trident_throw", "trident_throw_head", player.getUsedItemHand());
        }
    }
}
