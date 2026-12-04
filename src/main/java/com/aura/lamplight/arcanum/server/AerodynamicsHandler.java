package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.Arcanum;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.server.level.ServerPlayer;

public final class AerodynamicsHandler {
    private static final Identifier BOOST_DRAG_ID = Arcanum.id("enchantment.aerodynamics.boost");
    private static final double BOOST_DRAG_REDUCTION = 0.25D;

    private AerodynamicsHandler() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ArcanumPackets.AerodynamicsPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    AttributeInstance drag = player.getAttribute(Attributes.AIR_DRAG_MODIFIER);
                    if (drag == null) return;

                    boolean boosted = payload.boosted()
                            && ArcanumEnchantmentHelper.hasWavedashPrereqs(player);
                    AttributeModifier existing = drag.getModifier(BOOST_DRAG_ID);
                    if (boosted) {
                        boolean alreadyApplied = existing != null
                                && existing.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                                && existing.amount() == -BOOST_DRAG_REDUCTION;
                        if (!alreadyApplied) {
                            drag.addOrUpdateTransientModifier(new AttributeModifier(
                                    BOOST_DRAG_ID,
                                    -BOOST_DRAG_REDUCTION,
                                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                            ));
                        }
                    } else if (existing != null) {
                        drag.removeModifier(BOOST_DRAG_ID);
                    }
                }));
    }
}
