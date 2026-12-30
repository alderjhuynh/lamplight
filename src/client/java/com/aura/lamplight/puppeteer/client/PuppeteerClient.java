package com.aura.lamplight.puppeteer.client;

import com.aura.lamplight.puppeteer.network.HowlSoundPayload;
import com.aura.lamplight.puppeteer.particle.EmoteParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Entity;

public class PuppeteerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AnimationClientState.initialize();
        LocalActionDetector.initialize();
        EmoteClient.initialize();
        registerEmoteParticles();
        ClientPlayNetworking.registerGlobalReceiver(HowlSoundPayload.TYPE, (payload, context) ->
            context.client().execute(() -> {
                Entity entity = context.client().level == null
                    ? null : context.client().level.getEntity(payload.entityId());
                if (entity != null) {
                    context.client().getSoundManager().play(new HowlSound(entity));
                }
            }));
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
                helper.register(new AnimationPropLayer(avatarRenderer));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register(
            (handler, client) -> AnimationPropLayer.clearParticleMemory());
    }

    private static void registerEmoteParticles() {
        var registry = ParticleProviderRegistry.getInstance();
        registry.register(EmoteParticles.COIN_INDICATOR,
            sprites -> new EmoteParticle.Provider(sprites, 0.32F, 60, 0.008F, 0.97F));
        registry.register(EmoteParticles.SWEAT_DROP,
            sprites -> new EmoteParticle.Provider(sprites, 0.06F, 20, 0.02F, 0.98F));
        registry.register(EmoteParticles.BLUSH,
            sprites -> new EmoteParticle.Provider(sprites, 0.18F, 24, 0.0F, 1.0F));
        registry.register(EmoteParticles.EMOTE_HEART,
            sprites -> new EmoteParticle.Provider(sprites, 0.16F, 80, -0.004F, 0.99F));
        registry.register(EmoteParticles.POPPING_HEART,
            sprites -> new EmoteParticle.Provider(sprites, 0.13F, 34, -0.01F, 0.98F));
        registry.register(EmoteParticles.GROUND_DUST,
            sprites -> new EmoteParticle.Provider(sprites, 0.16F, 12, -0.002F, 0.9F));
    }
}
