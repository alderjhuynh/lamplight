package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerActionAnimations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.WindChargeItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({
    ThrowablePotionItem.class,
    ExperienceBottleItem.class,
    WindChargeItem.class,
    SnowballItem.class,
    EggItem.class,
    EnderpearlItem.class,
    EnderEyeItem.class
})
public abstract class ThrowAnimationMixin {
    @Inject(method = "use", at = @At("RETURN"))
    private void puppeteer$animateThrow(final Level level, final Player player, final InteractionHand hand,
                                        final CallbackInfoReturnable<InteractionResult> cir) {
        if (!(player instanceof ServerPlayer serverPlayer) || !cir.getReturnValue().consumesAction()) {
            return;
        }
        Object item = this;
        if (item instanceof EnderEyeItem && cir.getReturnValue() != InteractionResult.SUCCESS_SERVER) {
            return;
        }
        @SuppressWarnings("unused")
        String clip = switch (item) {
            case SplashPotionItem splash -> "throw_potion";
            case LingeringPotionItem lingering -> "throw_lingering";
            case ExperienceBottleItem bottle -> "throw_xp_bottle";
            case WindChargeItem wind -> "throw_wind_charge";
            default -> "throw_generic";
        };
        PlayerActionAnimations.play(serverPlayer, clip, hand);
    }
}
