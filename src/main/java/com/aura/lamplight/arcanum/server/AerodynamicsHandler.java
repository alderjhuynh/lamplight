package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.MovementTuning;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class AerodynamicsHandler {
    private AerodynamicsHandler() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ArcanumPackets.AerodynamicsPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    boolean boosted = MovementVerifier.verifyBoostClaim(player, payload.boosted());
                    setBoostModifier(player, boosted);
                }));
    }

    public static void setBoostModifier(ServerPlayer player, boolean boosted) {
        AttributeInstance drag = player.getAttribute(Attributes.AIR_DRAG_MODIFIER);
        if (drag == null) return;

        AttributeModifier existing = drag.getModifier(MovementTuning.BOOST_DRAG_ID);
        if (boosted) {
            boolean alreadyApplied = existing != null
                    && existing.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    && existing.amount() == -MovementTuning.BOOST_DRAG_REDUCTION;
            if (!alreadyApplied) {
                drag.addOrUpdateTransientModifier(new AttributeModifier(
                        MovementTuning.BOOST_DRAG_ID,
                        -MovementTuning.BOOST_DRAG_REDUCTION,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                ));
            }
        } else if (existing != null) {
            drag.removeModifier(MovementTuning.BOOST_DRAG_ID);
        }
    }
}
