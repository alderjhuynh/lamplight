package com.aura.lamplight.folio.effect;

import com.aura.lamplight.folio.server.ShieldHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;

public final class ProjectileBlockers {
    private ProjectileBlockers() {}

    @FunctionalInterface
    public interface Blocker {
        boolean tryBlock(Projectile projectile);
    }

    @FunctionalInterface
    public interface HitBlocker {
        boolean tryBlock(Projectile projectile, HitResult hit);
    }

    private static final List<Blocker> BLOCKERS = new ArrayList<>();
    private static final List<HitBlocker> HIT_BLOCKERS = new ArrayList<>();

    public static void register(final Blocker blocker) {
        BLOCKERS.add(blocker);
    }

    public static void registerHit(final HitBlocker blocker) {
        HIT_BLOCKERS.add(blocker);
    }

    public static boolean tryBlock(final Projectile projectile) {
        if (ShieldHandler.tryBlock(projectile)) {
            return true;
        }
        for (Blocker blocker : BLOCKERS) {
            if (blocker.tryBlock(projectile)) {
                return true;
            }
        }
        return false;
    }

    public static boolean tryBlock(final Projectile projectile, final HitResult hit) {
        if (tryBlock(projectile)) {
            return true;
        }
        for (HitBlocker blocker : HIT_BLOCKERS) {
            if (blocker.tryBlock(projectile, hit)) {
                return true;
            }
        }
        return false;
    }
}
