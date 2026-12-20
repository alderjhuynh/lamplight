package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.Folio;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Whether a player is currently phasing through walls. Synced to the owning client (and trackers) because the
 * collision mixin must run identically on both sides: the server replays the client's movement through the same code
 * and rubber-bands on any mismatch. Not persistent, so a crash can never leave anyone permanently intangible.
 */
public final class PhasewalkState {
    private PhasewalkState() {}

    public static final AttachmentType<Boolean> PHASING = AttachmentRegistry.<Boolean>builder()
        .syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
        .buildAndRegister(Folio.id("phasewalk_active"));

    public static void init() {
    }

    public static boolean isPhasing(final Entity entity) {
        return entity instanceof Player
            && (Boolean.TRUE.equals(entity.getAttached(PHASING)) || AstralState.isAstral(entity));
    }

    public static void set(final Entity entity, final boolean phasing) {
        if (phasing) {
            entity.setAttached(PHASING, Boolean.TRUE);
        } else {
            entity.removeAttached(PHASING);
        }
    }

    /** Blocks that can never be phased through (bedrock, barriers, ...): unbreakable and physically solid. */
    public static boolean isImpassable(final Level level, final BlockPos pos, final BlockState state) {
        return state.getDestroySpeed(level, pos) < 0.0F && !state.getCollisionShape(level, pos).isEmpty();
    }

    public static boolean touchesImpassable(final Level level, final AABB box) {
        AABB shrunk = box.deflate(1.0E-4D);
        for (BlockPos pos : BlockPos.betweenClosed(shrunk)) {
            if (isImpassable(level, pos, level.getBlockState(pos))) {
                return true;
            }
        }
        return false;
    }

    /** Largest hardness of any solid block overlapping the box; 0 when in open air. */
    public static float maxHardness(final Level level, final AABB box) {
        AABB shrunk = box.deflate(1.0E-4D);
        float max = 0.0F;
        for (BlockPos pos : BlockPos.betweenClosed(shrunk)) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getCollisionShape(level, pos).isEmpty()) {
                continue;
            }
            max = Math.max(max, state.getDestroySpeed(level, pos));
        }
        return max;
    }
}
