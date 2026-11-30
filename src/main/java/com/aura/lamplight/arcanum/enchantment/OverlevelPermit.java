package com.aura.lamplight.arcanum.enchantment;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;

public final class OverlevelPermit {
    private record Permit(Holder<Enchantment> holder, int level) {}

    private static final ThreadLocal<Permit> CURRENT = new ThreadLocal<>();

    private OverlevelPermit() {}

    public static void grant(Holder<Enchantment> holder, int level) {
        CURRENT.set(new Permit(holder, level));
    }

    public static void clear() {
        CURRENT.remove();
    }

    public static int ceilingFor(Holder<Enchantment> holder) {
        int max = holder.value().getMaxLevel();
        Permit p = CURRENT.get();
        return p != null && p.holder().equals(holder) ? Math.max(max, p.level()) : max;
    }
}
