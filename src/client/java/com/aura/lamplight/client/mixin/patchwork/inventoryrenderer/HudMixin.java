package com.aura.lamplight.client.mixin.patchwork.inventoryrenderer;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.aura.lamplight.patchwork.inventoryrenderertweak.*;

@Mixin(Hud.class)
public class HudMixin {
    @Inject(method = "extractHotbarAndDecorations", at = @At("RETURN"))
    private void zephyr$inventoryRenderer(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Handler.render(graphics, Minecraft.getInstance().player);
    }
}