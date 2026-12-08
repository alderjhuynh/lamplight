package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.server.FlameStrikeHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class FlameStrikeSpell extends Spell {

    public static final Identifier ID = Folio.id("flame_strike");

    private static final int[] WINDOW_TICKS = {20 * 40, 20 * 50, 20 * 60, 20 * 70, 20 * 80};
    private static final int[] STRIKES = {3, 5, 7, 9, 11};
    private static final int[] ATTACKS_PER_STRIKE = {5, 4, 3, 3, 2};

    public FlameStrikeSpell() {
        super(ID, Component.translatable("spell.lamplight.flame_strike"), SpellSchool.FLAME,
            20, 0, windowTicks(3), true);
    }

    @Override
    public int maxLevel() {
        return 5;
    }

    @Override
    public int defaultLevel() {
        return 3;
    }

    public static int windowTicks(final int level) {
        return tier(level, WINDOW_TICKS);
    }

    public static int strikes(final int level) {
        return tier(level, STRIKES);
    }

    public static int attacksPerStrike(final int level) {
        return tier(level, ATTACKS_PER_STRIKE);
    }

    @Override
    public int cooldownTicks(final int level) {
        return windowTicks(level);
    }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        if (caster instanceof ServerPlayer player) {
            FlameStrikeHandler.begin(level, player, levelOf(sourceItem));
        }
    }
}
