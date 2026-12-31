package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.spell.CastPose;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import com.aura.lamplight.puppeteer.animation.AnimationDefinitions;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.HumanoidArm;
import org.jspecify.annotations.Nullable;

public final class CastAnimations {
    private static final Set<String> SELF_ANIMATED = Set.of("windborne", "meteor_fist", "crimson_step");
    private static final Map<UUID, Identifier> HELD = new ConcurrentHashMap<>();

    private CastAnimations() {}

    public static void begin(final ServerPlayer player, final Spell spell) {
        end(player);
        Identifier id = resolve(player, spell, "_hold", 0);
        if (id != null) {
            HELD.put(player.getUUID(), id);
            PlayerAnimationTracker.hold(player, id);
        }
    }

    public static void finish(final ServerPlayer player, final Spell spell, final int stage) {
        boolean wasHeld = end(player);
        Identifier id = resolve(player, spell, wasHeld ? "_release" : "", stage);
        if (id != null) {
            PlayerAnimationTracker.playOnce(player, id);
        }
    }

    public static boolean end(final ServerPlayer player) {
        Identifier id = HELD.remove(player.getUUID());
        if (id == null) {
            return false;
        }
        PlayerAnimationTracker.release(player, id);
        return true;
    }

    private static @Nullable Identifier resolve(
        final ServerPlayer player, final Spell spell, final String suffix, final int stage
    ) {
        String name = spell.id().getPath();
        if (SELF_ANIMATED.contains(name) || spell.pose() == CastPose.NONE) {
            return null;
        }
        String pose = spell.pose() == CastPose.HOLD ? "charge" : spell.pose().name().toLowerCase(Locale.ROOT);
        boolean mirrored = (player.getMainArm() == HumanoidArm.LEFT) ^ ((stage & 1) == 1);
        for (String base : new String[] {name, pose}) {
            Identifier id = Puppeteer.id("cast_" + base + suffix);
            if (AnimationDefinitions.byId(id) == null) {
                continue;
            }
            Identifier flipped = Puppeteer.id("cast_" + base + suffix + "_mirrored");
            return mirrored && AnimationDefinitions.byId(flipped) != null ? flipped : id;
        }
        return null;
    }
}
