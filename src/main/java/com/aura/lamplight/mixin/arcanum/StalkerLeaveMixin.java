package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.StalkerNames;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerGamePacketListenerImpl.class)
public class StalkerLeaveMixin {

    @WrapMethod(method = "removePlayerFromWorld")
    private void lamplight$stalkerLeave(Operation<Void> original) {
        StalkerNames.enter();
        try {
            original.call();
        } finally {
            StalkerNames.exit();
        }
    }
}
