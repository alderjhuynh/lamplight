package com.aura.lamplight.client.mixin.patchwork.mousetweak;

import com.aura.lamplight.patchwork.mousetweak.Handler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Inject(method = "mouseClicked", at = @At("HEAD"))
    private void patchwork$mouseTweakClicked(MouseButtonEvent event, boolean bl, CallbackInfoReturnable<Boolean> cir) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        Handler.onMouseClicked(screen, event.x(), event.y(), event.button());
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"))
    private void patchwork$mouseTweakDragged(MouseButtonEvent event, double d, double e, CallbackInfoReturnable<Boolean> cir) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        Handler.onMouseDragged(screen, event.x(), event.y(), event.button());
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"))
    private void patchwork$mouseTweakReleased(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        Handler.onMouseReleased(screen, event.x(), event.y(), event.button());
    }
}