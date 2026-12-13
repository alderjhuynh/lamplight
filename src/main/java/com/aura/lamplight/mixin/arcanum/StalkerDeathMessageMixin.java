package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.StalkerNames;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.CombatTracker;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(CombatTracker.class)
public class StalkerDeathMessageMixin {

    @WrapMethod(method = "getDeathMessage")
    private Component lamplight$stalkerDeath(Operation<Component> original) {
        StalkerNames.enter();
        try {
            return original.call();
        } finally {
            StalkerNames.exit();
        }
    }
}
