package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.GalefistPayload;
import com.aura.lamplight.folio.server.GalefistHandler;
import com.aura.lamplight.folio.sound.FolioSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;


// HEAVILY WIP, DON'T TOUCH
public final class GalefistSpell extends ChargeSpell {

    public static final Identifier ID = Folio.id("galefist");

    private static final int CHARGE_TICKS = 20;

    public GalefistSpell() {
        super(ID, Component.translatable("spell.lamplight.galefist"), SpellSchool.WIND, 15, 100, false);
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
    public int maxChargeTicks() {
        return CHARGE_TICKS;
    }

    @Override
    public void chargeStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin) {
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
            FolioSounds.GALEFIST_INITIAL_CAST, SoundSource.PLAYERS, 0.8F, 1.0F);
        GalefistHandler.broadcast(caster, GalefistHandler.signal(caster, GalefistPayload.CHARGE, 0.0F));
    }

    @Override
    public boolean chargeTick(
        final ServerLevel level,
        final Player caster,
        final ItemStack source,
        final CastOrigin origin,
        final int heldTicks
    ) {
        if (heldTicks == CHARGE_TICKS) {
            level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.BREEZE_CHARGE, SoundSource.PLAYERS, 0.7F, 1.4F);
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
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
            FolioSounds.GALEFIST_RELEASE, SoundSource.PLAYERS, 1.0F, 1.0F);
        float power = Math.min(1.0F, heldTicks / (float) CHARGE_TICKS);
        GalefistHandler.fire(level, caster, levelOf(source), power);
    }

    @Override
    public void chargeCancel(final ServerLevel level, final Player caster, final CastOrigin origin) {
        GalefistHandler.broadcast(caster, GalefistHandler.signal(caster, GalefistPayload.CANCEL, 0.0F));
    }
}
