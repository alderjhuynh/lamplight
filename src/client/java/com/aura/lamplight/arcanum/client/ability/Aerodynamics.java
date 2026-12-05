package com.aura.lamplight.arcanum.client.ability;

import com.aura.lamplight.arcanum.MovementTuning;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class Aerodynamics {
    private static boolean lastBoosted = false;

    private Aerodynamics() {}

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            lastBoosted = false;
            return;
        }

        boolean boosted = ArcanumEnchantmentHelper.hasAerodynamics(player) && WaveDash.isBoosted();
        applyLocalDrag(player, boosted && ArcanumEnchantmentHelper.hasWavedashPrereqs(player));
        if (boosted) {
            send(boosted);
        } else if (lastBoosted) {
            send(false);
        }
        lastBoosted = boosted;
    }

    private static void applyLocalDrag(LocalPlayer player, boolean boosted) {
        AttributeInstance drag = player.getAttribute(Attributes.AIR_DRAG_MODIFIER);
        if (drag == null) return;
        AttributeModifier existing = drag.getModifier(MovementTuning.BOOST_DRAG_ID);
        if (boosted) {
            boolean applied = existing != null
                    && existing.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    && existing.amount() == -MovementTuning.BOOST_DRAG_REDUCTION;
            if (!applied) {
                drag.addOrUpdateTransientModifier(new AttributeModifier(
                        MovementTuning.BOOST_DRAG_ID,
                        -MovementTuning.BOOST_DRAG_REDUCTION,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        } else if (existing != null) {
            drag.removeModifier(MovementTuning.BOOST_DRAG_ID);
        }
    }

    private static void send(boolean boosted) {
        try {
            ClientPlayNetworking.send(new ArcanumPackets.AerodynamicsPayload(boosted));
        } catch (Exception ignored) {}
    }
}
