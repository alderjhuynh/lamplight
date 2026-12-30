package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerActionAnimations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BucketItem.class)
public abstract class BucketAnimationMixin {
    @Unique private static boolean puppeteer$wasEmpty;

    @Inject(method = "use", at = @At("HEAD"))
    private void puppeteer$rememberBucket(final Level level, final Player player, final InteractionHand hand,
            final CallbackInfoReturnable<InteractionResult> cir) {
        puppeteer$wasEmpty = player.getItemInHand(hand).is(Items.BUCKET);
    }

    @Inject(method = "use", at = @At("RETURN"))
    private void puppeteer$animateBucket(final Level level, final Player player, final InteractionHand hand,
            final CallbackInfoReturnable<InteractionResult> cir) {
        if (player instanceof ServerPlayer serverPlayer && cir.getReturnValue().consumesAction()) {
            PlayerActionAnimations.play(serverPlayer,
                    puppeteer$wasEmpty ? "bucket_empty_filling_up_one_handed" : "bucket_full_one_handed_action", hand);
        }
    }
}
