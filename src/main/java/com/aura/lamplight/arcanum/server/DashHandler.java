package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.Identifier;

public final class DashHandler {
    private DashHandler() {}

    @SuppressWarnings("all")
    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ArcanumPackets.DashPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    var player = context.player();
                    if (!MovementVerifier.verifyDash(player)) return;

                    CapstoneHandler.onDash(player);
                    DefenseHandler.onMobility(player);
                    com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(player, com.aura.lamplight.puppeteer.Puppeteer.id(payload.backwards() ? "dash_back" : "dash"));

                    ServerLevel level = (ServerLevel) player.level();
                    var random = player.getRandom();
                    for (int i = 0; i < 10; i++) {
                        level.sendParticles(
                                ParticleTypes.CLOUD,
                                player.getX(),
                                player.getY(),
                                player.getZ(),
                                1,
                                0, 0, 0,
                                0.05
                        );
                    }
                    level.playSound(
                            null,
                            player.blockPosition(),
                            SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("lamplight", "dash")),
                            SoundSource.PLAYERS,
                            1.0F,
                            1.0F
                    );
                }));
    }
}
