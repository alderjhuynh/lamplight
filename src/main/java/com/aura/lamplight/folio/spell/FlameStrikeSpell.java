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

    public FlameStrikeSpell() {
        super(ID, Component.translatable("spell.lamplight.flame_strike"), SpellSchool.FLAME,
            20, 0, FlameStrikeHandler.WINDOW_TICKS, true);
    }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        if (caster instanceof ServerPlayer player) {
            FlameStrikeHandler.begin(level, player);
        }
    }
}
