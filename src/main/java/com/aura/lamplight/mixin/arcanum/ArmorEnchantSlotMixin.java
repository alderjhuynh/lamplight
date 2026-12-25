package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.ArmorEnchantGuard;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ArmorSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ArmorSlot.class)
public class ArmorEnchantSlotMixin {

    @Shadow
    @Final
    private LivingEntity owner;

    @Shadow
    @Final
    private EquipmentSlot slot;

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void lamplight$blockDuplicateEnchant(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (ArmorEnchantGuard.isBlocked(this.owner, this.slot, stack)) {
            cir.setReturnValue(false);
        }
    }
}
