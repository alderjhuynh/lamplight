package com.aura.lamplight.arcanum.client;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.arcanum.server.RebuildHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class FirstBloodClient {

    private static final double RANGE_SQ = 8.0D * 8.0D;
    private static final Set<UUID> HIT = new HashSet<>();

    private FirstBloodClient() {
    }

    public static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && player == Minecraft.getInstance().player) {
                if (HIT.size() > 256) {
                    HIT.clear();
                }
                HIT.add(entity.getUUID());
            }
            return InteractionResult.PASS;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> HIT.clear());
    }

    public static boolean shouldGlow(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        Player self = minecraft.player;
        if (self == null || entity == self || !(entity instanceof LivingEntity living) || entity instanceof ArmorStand
                || !living.isAlive() || entity.level() != self.level()) {
            return false;
        }
        if (RebuildHandler.lvl(self.getMainHandItem(), ArcanumEnchantments.FIRST_BLOOD) <= 0) {
            return false;
        }
        return !HIT.contains(entity.getUUID()) && entity.distanceToSqr(self) <= RANGE_SQ;
    }
}
