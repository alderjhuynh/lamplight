package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.ability.DodgeRoll;
import com.aura.lamplight.client.mixin.patchwork.guimovetweak.ClientInputAccessor;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyboardInput.class, priority = 500)
public class RollInputMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void lamplight$rollInput(CallbackInfo ci) {
        if (DodgeRoll.locksInput()) {
            ClientInputAccessor accessor = (ClientInputAccessor) this;
            accessor.patchwork$setKeyPresses(new Input(false, false, false, false, false, false, false));
            accessor.patchwork$setMoveVector(Vec2.ZERO);
            ci.cancel();
        }
    }
}
