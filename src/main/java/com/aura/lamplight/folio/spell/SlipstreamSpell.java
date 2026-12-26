package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.folio.server.TimedBuffs;
import com.aura.lamplight.folio.slipstream.SlipstreamEventPayload;
import com.aura.lamplight.folio.slipstream.SlipstreamHandler;
import com.aura.lamplight.folio.slipstream.SlipstreamStatePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class SlipstreamSpell extends Spell {

    public static final boolean FASTER_ARROWS_HIT_HARDER = true;

    public SlipstreamSpell() {
        super(Folio.id("slipstream"), Component.translatable("spell.lamplight.slipstream"),
            SpellSchool.WIND, 18, 0, 20 * 38, true);
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.NOVA; }

    public static int durationTicks(final int level) {
        return 20 * tier(level, 20, 25, 30, 40, 50);
    }

    public static float speedMultiplier(final int level) {
        return (float) tierD(level, 1.3, 1.4, 1.5, 1.65, 1.8);
    }

    @Override
    public int cooldownTicks(final int level) {
        return durationTicks(level) + 20 * 8;
    }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        int spellLevel = levelOf(sourceItem);
        TimedBuffs.start(player, this, spellLevel, durationTicks(spellLevel), true, new TimedBuffs.Listener() {
            @Override
            public void onTick(final ServerPlayer p, final TimedBuffs.Buff buff) {
                if ((p.level().getGameTime() - buff.startTick) % 20 == 0) {
                    SlipstreamHandler.sync(p);
                }
            }

            @Override
            public void onEnd(final ServerPlayer p, final TimedBuffs.Buff buff, final boolean expired) {
                SlipstreamHandler.stopDrawing(p);
                SlipstreamHandler.broadcast(p, new SlipstreamStatePayload(p.getId(), 0, -1));
                if (expired) {
                    SpellKit.sound(p.level(), p, SoundEvents.BREEZE_SLIDE, 0.7F, 1.3F);
                }
            }
        });
        SlipstreamHandler.sync(player);
        SlipstreamHandler.broadcast(player, new SlipstreamEventPayload(player.getId(), SlipstreamEventPayload.CAST));
        SpellKit.sound(level, player, SoundEvents.BREEZE_WHIRL, 0.9F, 1.3F);
        SpellKit.sound(level, player, SoundEvents.BREEZE_JUMP, 0.8F, 1.1F);
        SpellKit.sound(level, player, SoundEvents.WIND_CHARGE_BURST.value(), 0.8F, 1.4F);
    }
}
