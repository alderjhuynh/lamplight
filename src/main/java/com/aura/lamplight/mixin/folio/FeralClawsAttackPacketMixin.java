package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.FeralClaws;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class FeralClawsAttackPacketMixin {
    @Shadow
    public ServerPlayer player;

    @ModifyExpressionValue(method = "handleAttack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack lamplight$clawsOverHeld(final ItemStack original) {
        return FeralClaws.active(this.player) ? ItemStack.EMPTY : original;
    }
}
