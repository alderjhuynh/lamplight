package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.Arcanum;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class ZephyrState {

    public static final int ROLL_TICKS = 14;
    public static final int COOLDOWN_TICKS = 40;

    public static final AttachmentType<Long> UNTIL = AttachmentRegistry.<Long>builder()
            .syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
            .initializer(() -> 0L)
            .buildAndRegister(Arcanum.id("zephyr_until"));

    public static final AttachmentType<Float> YAW = AttachmentRegistry.<Float>builder()
            .syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.all())
            .initializer(() -> 0.0F)
            .buildAndRegister(Arcanum.id("zephyr_yaw"));

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private ZephyrState() {
    }

    public static void init() {
    }

    public static void start(Entity entity, float yaw) {
        entity.setAttached(YAW, yaw);
        entity.setAttached(UNTIL, entity.level().getGameTime() + ROLL_TICKS);
    }

    public static boolean isActive(Entity entity) {
        Long until = entity.getAttached(UNTIL);
        return until != null && until > 0L && entity.level().getGameTime() < until;
    }

    public static boolean isCoolingDown(Entity entity, int toleranceTicks) {
        Long until = entity.getAttached(UNTIL);
        if (until == null || until <= 0L) return false;
        long sinceStart = entity.level().getGameTime() - (until - ROLL_TICKS);
        return sinceStart < COOLDOWN_TICKS - toleranceTicks;
    }

    public static ItemStack wornPiece(LivingEntity entity) {
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (ArcanumEnchantmentHelper.hasEnchantmentOnStack(stack, ArcanumEnchantments.ZEPHYR)) return stack;
        }
        return ItemStack.EMPTY;
    }

    public static float yaw(Entity entity) {
        Float yaw = entity.getAttached(YAW);
        return yaw == null ? 0.0F : yaw;
    }
}
