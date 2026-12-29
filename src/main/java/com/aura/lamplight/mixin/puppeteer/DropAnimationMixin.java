package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerActionAnimations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerPlayer.class)
public abstract class DropAnimationMixin {
    @ModifyArg(
        method = "drop(Z)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;"
        ),
        index = 0
    )
    private ItemStack puppeteer$animateDrop(final ItemStack removed) {
        if (!removed.isEmpty()) {
            PlayerActionAnimations.play((ServerPlayer) (Object) this, "drop_item", InteractionHand.MAIN_HAND);
        }
        return removed;
    }
}
