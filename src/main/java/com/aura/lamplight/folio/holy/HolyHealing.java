package com.aura.lamplight.folio.holy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;

public final class HolyHealing {
    private HolyHealing() {}

    private record Entry(long tick, float amount) {}

    private static final Map<UUID, List<Entry>> DONE = new HashMap<>();

    public static float heal(final LivingEntity healer, final LivingEntity target, final float amount) {
        if (amount <= 0.0F || !target.isAlive()) {
            return 0.0F;
        }
        float before = target.getHealth();
        float overflow = Math.max(0.0F, amount - (target.getMaxHealth() - before));
        target.heal(amount);
        float restored = Math.max(0.0F, target.getHealth() - before);
        com.aura.lamplight.folio.warlock.Passives.healed(healer, target, restored, overflow);
        if (restored > 0.0F) {
            com.aura.lamplight.folio.warlock.Devotion.healed(healer, target, restored);
            DONE.computeIfAbsent(healer.getUUID(), id -> new ArrayList<>())
                .add(new Entry(healer.level().getGameTime(), restored));
        }
        return restored;
    }

    public static float recent(final LivingEntity healer, final int window) {
        List<Entry> list = DONE.get(healer.getUUID());
        if (list == null) {
            return 0.0F;
        }
        long now = healer.level().getGameTime();
        list.removeIf(e -> now - e.tick() > 20 * 30);
        float total = 0.0F;
        for (Entry e : list) {
            if (now - e.tick() <= window) {
                total += e.amount();
            }
        }
        return total;
    }

    public static void clearRecent(final LivingEntity healer) {
        DONE.remove(healer.getUUID());
    }

    public static void forget(final UUID id) {
        DONE.remove(id);
    }

    public static void onHealed(final LivingEntity entity, final float amount) {
        if (amount > 1.0F && !entity.level().isClientSide()) {
            ReprieveWards.erase(entity);
        }
    }
}
