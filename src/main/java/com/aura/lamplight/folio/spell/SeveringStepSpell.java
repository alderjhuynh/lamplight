package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.server.SeveringStepHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class SeveringStepSpell extends Spell {

    private static final double[] BLINK_RANGE = {10.0D, 12.0D, 14.0D, 16.0D, 18.0D};
    private static final double[] LOCK_RANGE = {16.0D, 19.0D, 22.0D, 25.0D, 28.0D};
    private static final double[] WEAPON_SCALE = {1.25D, 1.4D, 1.55D, 1.7D, 2.0D};
    private static final double[] ARCANE_BONUS = {6.0D, 7.0D, 8.0D, 9.0D, 10.0D};

    public SeveringStepSpell() {
        super(Folio.id("severing_step"), Component.translatable("spell.lamplight.severing_step"),
            SpellSchool.ARCANE, 22, 0, 20 * 10, true);
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.SLASH; }
    @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(tierD(level, LOCK_RANGE)); }

    public static double blinkRange(final int level) { return tierD(level, BLINK_RANGE); }
    public static float weaponScale(final int level) { return (float) tierD(level, WEAPON_SCALE); }
    public static float arcaneBonus(final int level) { return (float) tierD(level, ARCANE_BONUS); }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        SeveringStepHandler.cast(level, player, this, levelOf(sourceItem));
    }
}
