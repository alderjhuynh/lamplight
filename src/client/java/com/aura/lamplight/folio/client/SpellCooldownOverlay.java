package com.aura.lamplight.folio.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public final class SpellCooldownOverlay {
    private SpellCooldownOverlay() {}

    public static void draw(final GuiGraphicsExtractor g, final Identifier spellId, final int x, final int y, final int size) {
        float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        float cooldown = SpellbookClientState.cooldownFraction(spellId, partialTick);
        if (cooldown <= 0.0F) {
            return;
        }
        int top = y + Mth.floor(size * (1.0F - cooldown));
        int bottom = top + Mth.ceil(size * cooldown);
        g.fill(RenderPipelines.GUI, x, top, x + size, bottom, Integer.MAX_VALUE);
    }
}
