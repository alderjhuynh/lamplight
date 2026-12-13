package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.StalkerNames;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PlayerList.class)
public class StalkerJoinMixin {

    @WrapMethod(method = "placeNewPlayer")
    private void lamplight$stalkerJoin(Connection connection, ServerPlayer player, CommonListenerCookie cookie,
                                       Operation<Void> original) {
        StalkerNames.enter();
        try {
            original.call(connection, player, cookie);
        } finally {
            StalkerNames.exit();
        }
    }
}
