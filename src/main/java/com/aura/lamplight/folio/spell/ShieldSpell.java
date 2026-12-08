package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.folio.server.ShieldHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class ShieldSpell extends ChargeSpell {

    public static final Identifier ID = Folio.id("shield");

    public static final double MANA_PER_TICK = 0.1D;

    private static final int DEFAULT_LEVEL = 4;
    private static final int[] ACTIVE_TICKS = {20 * 12, 20 * 18, 20 * 24, 20 * 30, 20 * 36};
    private static final double[] MANA_PER_PROJECTILE = {4.0D, 3.0D, 2.5D, 2.0D, 1.5D};
    private static final double[] MANA_PER_DAMAGE = {1.0D, 0.75D, 0.6D, 0.5D, 0.4D};

    public ShieldSpell() {
        super(ID, Component.translatable("spell.lamplight.shield"), SpellSchool.HOLY, 12, 100, false);
    }

    @Override
    public int maxLevel() {
        return 5;
    }

    @Override
    public int defaultLevel() {
        return DEFAULT_LEVEL;
    }

    public static int maxActiveTicks(final int level) {
        return tier(level, ACTIVE_TICKS);
    }

    public static double manaPerProjectile(final int level) {
        return tierD(level, MANA_PER_PROJECTILE);
    }

    public static double manaPerDamage(final int level) {
        return tierD(level, MANA_PER_DAMAGE);
    }

    @Override
    public int maxChargeTicks() {
        return maxActiveTicks(DEFAULT_LEVEL);
    }

    @Override
    public int maxHoldTicks() {
        return maxActiveTicks(DEFAULT_LEVEL);
    }

    @Override
    public int maxHoldTicks(final int level) {
        return maxActiveTicks(level);
    }

    @Override
    public float chargeProgress(final Player caster, final int heldTicks) {
        return chargeProgress(caster, heldTicks, DEFAULT_LEVEL);
    }

    @Override
    public float chargeProgress(final Player caster, final int heldTicks, final int level) {
        return Math.max(0.0F, 1.0F - heldTicks / (float) maxActiveTicks(level));
    }

    @Override
    public void chargeStart(
        final ServerLevel level,
        final Player caster,
        final ItemStack source,
        final CastOrigin origin
    ) {
        ShieldHandler.begin(level, caster, origin, levelOf(source));
    }

    @Override
    public boolean chargeTick(
        final ServerLevel level,
        final Player caster,
        final ItemStack source,
        final CastOrigin origin,
        final int heldTicks
    ) {
        if (origin == CastOrigin.SPELLBOOK
            && (ShieldHandler.isBroken(caster) || !FolioManaHandler.spend(caster, MANA_PER_TICK))) {
            if (caster instanceof ServerPlayer player) {
                player.sendSystemMessage(
                    Component.translatable("message.lamplight.spellbook.no_mana").withStyle(ChatFormatting.RED), true);
            }
            return false;
        }
        return true;
    }

    @Override
    public void chargeRelease(
        final ServerLevel level,
        final Player caster,
        final ItemStack source,
        final CastOrigin origin,
        final int heldTicks
    ) {
        ShieldHandler.end(caster);
    }

    @Override
    public void chargeCancel(final ServerLevel level, final Player caster, final CastOrigin origin) {
        ShieldHandler.end(caster);
    }
}
