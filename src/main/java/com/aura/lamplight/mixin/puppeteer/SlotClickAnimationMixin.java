package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerInteractionAnimations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class SlotClickAnimationMixin {
    @Inject(method = "clicked", at = @At("HEAD"))
    private void puppeteer$animateSlotClick(final int slotIndex, final int buttonNum, final ContainerInput containerInput,
            final Player player, final CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer) {
            AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
            PlayerInteractionAnimations.slotClicked(serverPlayer, slotIndex, containerInput, !self.getCarried().isEmpty());
        }
    }
}
