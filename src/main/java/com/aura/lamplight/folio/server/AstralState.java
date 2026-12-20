package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.Folio;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Whether a player's spirit is currently out of their body (Astral Projection). Synced to everyone nearby so that the
 * collision mixin runs identically on client and server (the server replays the client's movement through the same code
 * and rubber-bands on a mismatch), and so clients know whom to draw the astral eye behind. Not persistent, so a crash
 * can never leave anyone permanently intangible.
 */
public final class AstralState {
    private AstralState() {}

    public static final AttachmentType<Boolean> ASTRAL = AttachmentRegistry.<Boolean>builder()
        .syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all())
        .buildAndRegister(Folio.id("astral_projection_active"));

    public static void init() {
    }

    public static boolean isAstral(final Entity entity) {
        return entity instanceof Player && Boolean.TRUE.equals(entity.getAttached(ASTRAL));
    }

    public static void set(final Entity entity, final boolean astral) {
        if (astral) {
            entity.setAttached(ASTRAL, Boolean.TRUE);
        } else {
            entity.removeAttached(ASTRAL);
        }
    }
}
