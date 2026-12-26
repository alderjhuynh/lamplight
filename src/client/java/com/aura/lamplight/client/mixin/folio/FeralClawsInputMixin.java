package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.FeralClaws;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class FeralClawsInputMixin {
    @Shadow
    public LocalPlayer player;

    @ModifyExpressionValue(method = "startAttack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/player/LocalPlayer;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack lamplight$clawsOverHeld(final ItemStack original) {
        return FeralClaws.active(this.player) ? ItemStack.EMPTY : original;
    }
}
