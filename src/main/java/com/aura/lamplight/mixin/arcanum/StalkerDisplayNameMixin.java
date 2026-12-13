package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.StalkerNames;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public class StalkerDisplayNameMixin {

    @ModifyReturnValue(method = "getDisplayName", at = @At("RETURN"))
    private Component lamplight$stalkerAlias(Component original) {
        if (StalkerNames.scopeActive() && StalkerNames.wearsStalker((Player) (Object) this)) {
            return StalkerNames.alias();
        }
        return original;
    }
}
