package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.server.DragonbladeHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class DragonbladeSpell extends Spell {

    public static final Identifier ID = Folio.id("dragonblade");

    private static final int[] GRACE_TICKS = {120, 160, 200, 240, 280};
    private static final int[] RESET_TICKS = {24, 32, 40, 48, 56};
    private static final double[] RANGE = {18.0D, 24.0D, 30.0D, 36.0D, 42.0D};

    public DragonbladeSpell() {
        super(ID, Component.translatable("spell.lamplight.dragonblade"), SpellSchool.ARCANE, 30, 20, 240, true);
    }

    @Override
    public int maxLevel() {
        return 5;
    }

    @Override
    public int defaultLevel() {
        return 3;
    }

    public static int graceTicks(final int level) {
        return tier(level, GRACE_TICKS);
    }

    public static int resetTicks(final int level) {
        return tier(level, RESET_TICKS);
    }

    public static double range(final int level) {
        return tierD(level, RANGE);
    }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack scrollItem) {
        if (caster instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            DragonbladeHandler.activate(serverPlayer, levelOf(scrollItem));
        }

        level.playSound(
            null,
            caster.getX(),
            caster.getY(),
            caster.getZ(),
            SoundEvents.EVOKER_CAST_SPELL,
            SoundSource.PLAYERS,
            1.0F,
            0.6F
        );
    }
}
