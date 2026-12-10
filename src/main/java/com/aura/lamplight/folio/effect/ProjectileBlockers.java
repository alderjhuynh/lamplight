package com.aura.lamplight.folio.effect;

import com.aura.lamplight.folio.server.ShieldHandler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.projectile.Projectile;

public final class ProjectileBlockers {
    private ProjectileBlockers() {}

    @FunctionalInterface
    public interface Blocker {
        boolean tryBlock(Projectile projectile);
    }

    private static final List<Blocker> BLOCKERS = new ArrayList<>();

    public static void register(final Blocker blocker) {
        BLOCKERS.add(blocker);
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
}
