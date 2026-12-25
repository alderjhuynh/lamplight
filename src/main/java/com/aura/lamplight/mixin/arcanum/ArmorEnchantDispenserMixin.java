package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.ArmorEnchantGuard;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class ArmorEnchantDispenserMixin {

    @Inject(method = "canEquipWithDispenser", at = @At("HEAD"), cancellable = true)
    private void lamplight$blockDuplicateEnchant(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayer)) {
            return;
        }
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null && ArmorEnchantGuard.isBlocked(self, equippable.slot(), stack)) {
            cir.setReturnValue(false);
        }
    }
}
