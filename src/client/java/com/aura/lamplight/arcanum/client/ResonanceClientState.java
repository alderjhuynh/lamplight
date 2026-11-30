package com.aura.lamplight.arcanum.client;

import com.aura.lamplight.arcanum.network.ArcanumPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

public final class ResonanceClientState {
    private static ArcanumPackets.ResonanceSyncPayload latest;
    private static final RandomSource RANDOM = RandomSource.create();

    private ResonanceClientState() {}

    public static void accept(ArcanumPackets.ResonanceSyncPayload payload) {
        latest = payload;
    }

    public static ArcanumPackets.ResonanceSyncPayload forMenu(int containerId, int enchantSeed) {
        ArcanumPackets.ResonanceSyncPayload p = latest;
        return p != null && p.containerId() == containerId && p.enchantSeed() == enchantSeed ? p : null;
    }

    public static void tick(Minecraft mc) {
        if (!(mc.gui.screen() instanceof EnchantmentScreen screen) || mc.level == null) return;
        ArcanumPackets.ResonanceSyncPayload p = forMenu(screen.getMenu().containerId, screen.getMenu().getEnchantmentSeed());
        if (p == null) return;
        int active = p.disciplineShelves() + p.capstoneShelves();
        for (ArcanumPackets.ResonanceSyncPayload.OptionMeta m : p.options()) if (m.kind() != 0) active++;
        if (active <= 0) return;
        double chance = Math.min(0.5, 0.06 * active);
        if (RANDOM.nextDouble() >= chance) return;
        BlockPos t = p.tablePos();
        mc.level.addParticle(ParticleTypes.ENCHANT, t.getX() + 0.5, t.getY() + 2.0, t.getZ() + 0.5,
                RANDOM.nextFloat() * 4.0 - 2.0, -RANDOM.nextFloat() - 1.0, RANDOM.nextFloat() * 4.0 - 2.0);
    }
}
