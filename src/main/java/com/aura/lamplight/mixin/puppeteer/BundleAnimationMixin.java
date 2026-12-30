package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerActionAnimations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BundleItem.class)
public abstract class BundleAnimationMixin {
    @Inject(method = "dropContent(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Z",
            at = @At("RETURN"))
    private void puppeteer$animateEmpty(final ItemStack bundle, final Player player, final CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof ServerPlayer serverPlayer && cir.getReturnValue()) {
            PlayerActionAnimations.play(serverPlayer, "bundle_empty", serverPlayer.getUsedItemHand());
        }
    }
}
