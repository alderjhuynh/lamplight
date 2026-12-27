package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.wind.GaleWheelClient;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmedEntityRenderState.class)
public abstract class GaleWheelHeldItemMixin {

    @Inject(method = "extractArmedEntityRenderState", at = @At("TAIL"))
    private static void folio$hideSpunItem(
        final LivingEntity entity, final ArmedEntityRenderState state, final ItemModelResolver resolver,
        final float partialTicks, final CallbackInfo ci
    ) {
        if (!GaleWheelClient.isSpinning(entity.getId())) {
            return;
        }
        if (state.mainArm == HumanoidArm.RIGHT) {
            state.rightHandItemState.clear();
            state.rightHandItemStack = ItemStack.EMPTY;
        } else {
            state.leftHandItemState.clear();
            state.leftHandItemStack = ItemStack.EMPTY;
        }
    }
}
