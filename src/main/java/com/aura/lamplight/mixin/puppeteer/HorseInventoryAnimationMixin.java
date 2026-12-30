package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerActionAnimations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class HorseInventoryAnimationMixin {
    @Inject(method = "openHorseInventory", at = @At("TAIL"))
    private void puppeteer$animateHorseInventory(final AbstractHorse horse, final Container container, final CallbackInfo ci) {
        PlayerActionAnimations.play((ServerPlayer) (Object) this, "interact_open", InteractionHand.MAIN_HAND);
    }
}
