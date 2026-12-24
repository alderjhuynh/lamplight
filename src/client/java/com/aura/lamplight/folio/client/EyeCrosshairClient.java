package com.aura.lamplight.folio.client;

import com.aura.lamplight.arcanum.client.ability.FlowGlide;
import com.aura.lamplight.arcanum.client.ability.WaveDash;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.server.AstralState;
import com.aura.lamplight.folio.server.BloodveilState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class EyeCrosshairClient {
    private EyeCrosshairClient() {}

    public static final Identifier SPRITE = Folio.id("hud/crosshair_eye");
    public static final int SIZE = 13;

    public static final Identifier FLOW_GLIDE_SPRITE = Folio.id("crosshair/crosshair-flow-glide");
    public static final Identifier WAVEDASH_SPRITE = Folio.id("crosshair/crosshair-wavedash");

    public static boolean active() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null && minecraft.player != null && eyeActive(minecraft.player);
    }

    private static boolean eyeActive(final LocalPlayer player) {
        return BloodveilState.isVeiled(player)
            || AstralState.isAstral(player)
            || BloodhoundClient.active();
    }

    public static @Nullable Identifier replacementSprite() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.player == null) {
            return null;
        }
        LocalPlayer player = minecraft.player;
        if (eyeActive(player)) {
            return SPRITE;
        }
        if (FlowGlide.isGliding && ArcanumEnchantmentHelper.hasFlowGlidePrereqs(player)) {
            return FLOW_GLIDE_SPRITE;
        }
        if (WaveDash.isBoosted() && ArcanumEnchantmentHelper.hasWavedashPrereqs(player)) {
            return WAVEDASH_SPRITE;
        }
        return null;
    }

    public static boolean replacementActive() {
        return replacementSprite() != null;
    }
}
