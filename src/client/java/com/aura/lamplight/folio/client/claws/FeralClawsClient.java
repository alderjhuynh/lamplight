package com.aura.lamplight.folio.client.claws;

import com.aura.lamplight.folio.FeralClaws;
import com.aura.lamplight.folio.client.fx.EntityFxClient;
import com.aura.lamplight.folio.fx.EntityFx;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

public final class FeralClawsClient {
    private FeralClawsClient() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void init() {
        ClawRenderTypes.init();
        ClawSlashes.init();
        FeralClaws.setClientLevel(player -> EntityFxClient.argbOf(player.getId(), EntityFx.Kind.CLAWS) & 0xFF);
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) {
                helper.register(new ClawThirdPersonLayer((AvatarRenderer) avatar));
            }
        });
    }
}
