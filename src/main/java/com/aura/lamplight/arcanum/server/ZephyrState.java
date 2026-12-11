package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.Arcanum;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;

public final class ZephyrState {

    public static final int DODGE_TICKS = 10;

    public static final AttachmentType<Long> UNTIL = AttachmentRegistry.<Long>builder()
            .syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())
            .initializer(() -> 0L)
            .buildAndRegister(Arcanum.id("zephyr_until"));

    private ZephyrState() {
    }

    public static void init() {
    }

    public static void start(Entity entity) {
        entity.setAttached(UNTIL, entity.level().getGameTime() + DODGE_TICKS);
    }

    public static boolean isActive(Entity entity) {
        Long until = entity.getAttached(UNTIL);
        return until != null && until > 0L && entity.level().getGameTime() < until;
    }
}
