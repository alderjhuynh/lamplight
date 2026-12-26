package com.aura.lamplight.folio.client.claws;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.client.fx.EntityFxClient;
import com.aura.lamplight.folio.fx.EntityFx;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;

public record ClawVisual(boolean slim, float grow) {

    public static final RenderStateDataKey<ClawVisual> KEY =
        RenderStateDataKey.create(() -> Folio.id("feral_claws").toString());

    private static final float GROW_TICKS = 12.0F;

    public static ClawVisual of(final AbstractClientPlayer player, final float partialTick) {
        float age = EntityFxClient.ageOf(player.getId(), EntityFx.Kind.CLAWS, partialTick);
        if (age < 0.0F) {
            return null;
        }
        return new ClawVisual(player.getSkin().model() == PlayerModelType.SLIM, Mth.clamp(age / GROW_TICKS, 0.0F, 1.0F));
    }
}
