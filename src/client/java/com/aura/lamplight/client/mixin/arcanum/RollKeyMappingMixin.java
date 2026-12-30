package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.ability.DodgeRoll;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyMapping.class)
public abstract class RollKeyMappingMixin {

    @Shadow
    private int clickCount;

    @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollNotHeld(final CallbackInfoReturnable<Boolean> cir) {
        if (lamplight$rollSilenced()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "consumeClick", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollNotClicked(final CallbackInfoReturnable<Boolean> cir) {
        if (lamplight$rollSilenced()) {
            this.clickCount = 0;
            cir.setReturnValue(false);
        }
    }

    /** Chat, the player list, screenshots and the like stay usable. */
    private boolean lamplight$rollSilenced() {
        if (!DodgeRoll.locksInput()) {
            return false;
        }
        KeyMapping.Category category = ((KeyMapping) (Object) this).getCategory();
        return category != KeyMapping.Category.MISC
                && category != KeyMapping.Category.MULTIPLAYER
                && category != KeyMapping.Category.DEBUG;
    }
}
