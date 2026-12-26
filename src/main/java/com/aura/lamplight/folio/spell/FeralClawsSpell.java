package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.server.FeralClawsHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class FeralClawsSpell extends Spell {

    public static final Identifier ID = Folio.id("feral_claws");

    public FeralClawsSpell() {
        super(ID, Component.translatable("spell.lamplight.feral_claws"), SpellSchool.NATURE, 25, 14, 20 * 45, true);
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.CLENCH; }

    public static int durationTicks(final int level) {
        return tier(level, 20 * 15, 20 * 18, 20 * 21, 20 * 25, 20 * 30);
    }

    public static double damage(final int level) {
        return tierD(level, 6.0, 6.5, 7.0, 7.5, 8.0);
    }

    public static double attackSpeed(final int level) {
        return tierD(level, 1.8, 1.85, 1.9, 1.95, 2.0);
    }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        if (caster instanceof ServerPlayer player) {
            FeralClawsHandler.activate(level, player, this, levelOf(sourceItem));
        }
    }
}
