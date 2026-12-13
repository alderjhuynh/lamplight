package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.StalkerNames;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AdvancementType.class)
public class StalkerAdvancementMixin {

    @WrapMethod(method = "createAnnouncement")
    private MutableComponent lamplight$stalkerAnnouncement(AdvancementHolder holder, ServerPlayer player,
                                                           Operation<MutableComponent> original) {
        StalkerNames.enter();
        try {
            return original.call(holder, player);
        } finally {
            StalkerNames.exit();
        }
    }
}
