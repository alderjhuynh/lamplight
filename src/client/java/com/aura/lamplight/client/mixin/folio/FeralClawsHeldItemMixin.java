package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.claws.ClawVisual;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class FeralClawsHeldItemMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void lamplight$hideUnderClaws(final ArmedEntityRenderState state, final ItemStackRenderState item,
                                          final ItemStack itemStack, final HumanoidArm arm, final PoseStack poseStack,
                                          final SubmitNodeCollector collector, final int lightCoords, final CallbackInfo ci) {
        if (((FabricRenderState) state).getData(ClawVisual.KEY) != null && state.ticksUsingItem(arm) == 0.0F) {
            ci.cancel();
        }
    }
}
