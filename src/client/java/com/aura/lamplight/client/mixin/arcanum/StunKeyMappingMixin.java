package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.StunClient;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyMapping.class)
public abstract class StunKeyMappingMixin {

    @Shadow
    private int clickCount;

    @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
    private void lamplight$stunNotHeld(final CallbackInfoReturnable<Boolean> cir) {
        if (lamplight$silenced()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "consumeClick", at = @At("HEAD"), cancellable = true)
    private void lamplight$stunNotClicked(final CallbackInfoReturnable<Boolean> cir) {
        if (lamplight$silenced()) {
            this.clickCount = 0;
            cir.setReturnValue(false);
        }
    }

    private boolean lamplight$silenced() {
        if (!StunClient.active()) {
            return false;
        }
        KeyMapping.Category category = ((KeyMapping) (Object) this).getCategory();
        return category != KeyMapping.Category.MISC
                && category != KeyMapping.Category.MULTIPLAYER
                && category != KeyMapping.Category.DEBUG;
    }
}
