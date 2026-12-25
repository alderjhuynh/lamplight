package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.ArmorEnchantGuard;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Equippable.class)
public class ArmorEnchantSwapMixin {

    @Inject(method = "swapWithEquipmentSlot", at = @At("HEAD"), cancellable = true)
    private void lamplight$blockDuplicateEnchant(ItemStack inHand, Player player,
                                                 CallbackInfoReturnable<InteractionResult> cir) {
        Equippable self = (Equippable) (Object) this;
        if (ArmorEnchantGuard.isBlocked(player, self.slot(), inHand)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
