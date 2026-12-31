package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.server.Corruption;
import com.aura.lamplight.folio.server.SpellKit;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class CorruptionCatalystSpell extends Spell {
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    public CorruptionCatalystSpell() {
        super(Folio.id("corruption_catalyst"), Component.translatable("spell.lamplight.corruption_catalyst"),
            SpellSchool.BLOOD, 0, 40, 20, true);
    }

    @Override
    public CastPose pose() {
        return CastPose.CLENCH;
    }

    private static @Nullable String blockerKey(final Player caster) {
        if (Corruption.active(caster)) {
            return "corruption_catalyst.active";
        }
        return caster.hasEffect(MobEffects.BAD_OMEN) ? null : "corruption_catalyst.no_omen";
    }

    @Override
    public @Nullable Component castBlocker(final Player caster) {
        String key = blockerKey(caster);
        return key == null ? null : Component.translatable("message.lamplight.spell." + key);
    }

    @Override
    public void castStarted(final ServerLevel level, final Player caster) {
        Fx.on(level).glyph(FxSprite.RING_RUNIC, caster.position().add(0.0D, 0.06D, 0.0D), UP,
            Fx.Palette.BLOOD.deep(), 2.2F, castTime());
        SpellKit.sound(level, caster, SoundEvents.WARDEN_HEARTBEAT, 1.2F, 0.7F);
    }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        // Re-checked here: the omen can be lost mid-cast, and scrolls skip castBlocker.
        String key = blockerKey(caster);
        MobEffectInstance omen = caster.getEffect(MobEffects.BAD_OMEN);
        if (key != null || omen == null || !(caster instanceof ServerPlayer player)) {
            SpellKit.fail(caster, key != null ? key : "corruption_catalyst.no_omen");
            return;
        }
        int omenLevel = Mth.clamp(omen.getAmplifier() + 1, 1, 5);
        caster.removeEffect(MobEffects.BAD_OMEN);
        Corruption.begin(player, omenLevel);

        Fx fx = Fx.on(level);
        Vec3 center = caster.getBoundingBox().getCenter();
        fx.flash(center, Fx.Palette.BLOOD.highlight(), 3.0F, 6);
        fx.ring(FxSprite.RING_RUNIC, caster.position().add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.BLOOD.primary(), 3.0F, 14);
        for (int i = 0; i < 24; i++) {
            Vec3 direction = Fx.randomDirection(level.getRandom());
            fx.sprite(FxSprite.DROP, center.add(direction.scale(0.3D)), Fx.Palette.BLOOD.primary(), 0.24F, 18,
                direction.scale(0.16D), 0.0F);
        }
        SpellKit.sound(level, caster, SoundEvents.SCULK_CATALYST_BLOOM, 1.4F, 0.6F);
        SpellKit.sound(level, caster, SoundEvents.WARDEN_HEARTBEAT, 1.6F, 0.5F);
    }
}
