package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.server.AstralHandler;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.SpellKit;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class AstralProjectionSpell extends Spell {

    public static final Identifier ID = Folio.id("astral_projection");

    private static final int RECAST_GUARD_TICKS = 12;

    private static final int[] DURATION = {400, 520, 640, 800, 1000};
    private static final int[] RANGE = {24, 32, 40, 52, 64};
    private static final int[] COOLDOWN = {1200, 1040, 900, 760, 600};
    private static final double[] CRUISE_SPEED = {0.050D, 0.055D, 0.060D, 0.068D, 0.075D};
    private static final double[] SIGHT = {16.0D, 20.0D, 24.0D, 28.0D, 32.0D};
    private static final int[] BRUSH_STACKS = {1, 1, 1, 2, 2};

    public AstralProjectionSpell() {
        super(ID, Component.translatable("spell.lamplight.astral_projection"), SpellSchool.ARCANE, 40, 0, COOLDOWN[2], true);
    }

    @Override
    public int maxLevel() {
        return 5;
    }

    @Override
    public int defaultLevel() {
        return 3;
    }

    @Override
    public CastPose pose() {
        return CastPose.RAISE;
    }

    @Override
    public int cooldownTicks(final int level) {
        return cooldown(level);
    }

    @Override
    public int cooldownTicks(final int level, final int activeTicks) {
        return RECAST_GUARD_TICKS;
    }

    public static int duration(final int level) {
        return tier(level, DURATION);
    }

    public static int range(final int level) {
        return tier(level, RANGE);
    }

    public static int cooldown(final int level) {
        return tier(level, COOLDOWN);
    }

    public static float cruiseSpeed(final int level) {
        return (float) tierD(level, CRUISE_SPEED);
    }

    public static double sightRadius(final int level) {
        return tierD(level, SIGHT);
    }

    public static int brushStacks(final int level) {
        return tier(level, BRUSH_STACKS);
    }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack scrollItem) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        if (AstralHandler.isProjecting(player)) {
            FolioCastHandler.markFizzled(player);
            AstralHandler.recall(player);
            return;
        }
        String problem = AstralHandler.cannotStart(player);
        if (problem != null) {
            SpellKit.fail(player, problem);
            return;
        }
        AstralHandler.begin(level, player, this, levelOf(scrollItem));
    }
}
