package com.aura.lamplight.client.mixin.patchwork.armorrenderertweak;

import com.aura.lamplight.patchwork.armorrenderertweak.*;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudMixin {

    @Inject(method = "extractHotbarAndDecorations", at = @At("RETURN"))
    private void zephyr$armorRenderer(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Handler.render(graphics, Minecraft.getInstance().player);
    }
}