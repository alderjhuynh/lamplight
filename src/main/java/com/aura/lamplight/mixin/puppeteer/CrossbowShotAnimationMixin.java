package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerActionAnimations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CrossbowItem.class)
public abstract class CrossbowShotAnimationMixin {
    @Inject(method = "performShooting", at = @At("TAIL"))
    private void puppeteer$animateShot(final Level level, final LivingEntity shooter, final InteractionHand hand,
            final ItemStack weapon, final float power, final float uncertainty,
            final @Nullable LivingEntity targetOverride, final CallbackInfo ci) {
        if (shooter instanceof ServerPlayer player) {
            PlayerActionAnimations.play(player, "crossbow_shoot", hand);
        }
    }
}
