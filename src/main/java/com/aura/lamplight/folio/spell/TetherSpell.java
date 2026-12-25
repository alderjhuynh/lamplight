package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.aura.lamplight.folio.effect.FolioDamageTypes;
import com.aura.lamplight.folio.server.BloodBonds;
import com.aura.lamplight.folio.server.SpellKit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class TetherSpell extends Spell {
    private static final int DURATION_TICKS = 20 * 20;
    private static final int THREAD_REFRESH_TICKS = 4;
    private static final int HEARTBEAT_TICKS = 30;
    private static final double STRAIN_FRACTION = 0.8D;

    private record Bond(ServerLevel level, LivingEntity caster, LivingEntity target, float share, double range, long expires) {}

    private static final Map<UUID, Bond> BONDS = new HashMap<>();

    TetherSpell() {
        super(Folio.id("tether"), Component.translatable("spell.lamplight.tether"),
            SpellSchool.BLOOD, 22, 0, 20 * 30, true);
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.CLENCH; }
    @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(range(level)); }
    static float share(final int level) { return (float) tierD(level, 0.20, 0.30, 0.40, 0.50, 0.65); }
    static double range(final int level) { return tierD(level, 8.0, 10.0, 12.0, 16.0, 20.0); }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        int spellLevel = levelOf(sourceItem);
        LivingEntity target = SpellTargeting.resolve(level, caster, targeting(spellLevel));
        if (target == null || MarionetteSpell.isDoll(target)) {
            SpellKit.fail(caster, "tether.no_target");
            return;
        }
        Bond old = BONDS.remove(caster.getUUID());
        if (old != null) {
            snap(old);
        }
        Bond bond = new Bond(level, caster, target, share(spellLevel), range(spellLevel),
            level.getGameTime() + DURATION_TICKS);
        BONDS.put(caster.getUUID(), bond);

        BloodBondFx.thread(level, caster, target, BloodBondFx.TAUT);
        BloodBondFx.mark(level, caster);
        BloodBondFx.mark(level, target);
        BloodBondFx.splash(level, target, 14);
        SpellKit.sound(level, caster, SoundEvents.LEAD_TIED, 1.2F, 0.6F);
        SpellKit.sound(level, target, SoundEvents.TRIPWIRE_ATTACH, 1.2F, 0.5F);
        SpellKit.sound(level, target, SoundEvents.WARDEN_HEARTBEAT, 1.2F, 0.9F);
        if (target instanceof ServerPlayer linked) {
            linked.sendSystemMessage(Component.translatable("message.lamplight.spell.tether.linked", caster.getDisplayName())
                .withStyle(ChatFormatting.DARK_RED), true);
        }

        int[] age = {0};
        SpellKit.every(0, () -> {
            if (BONDS.get(caster.getUUID()) != bond) {
                return false;
            }
            double distance = caster.distanceTo(target);
            if (!holds(bond) || distance > bond.range()) {
                BONDS.remove(caster.getUUID(), bond);
                snap(bond);
                return false;
            }
            int tick = ++age[0];
            if (tick % THREAD_REFRESH_TICKS == 0) {
                BloodBondFx.thread(level, caster, target, distance > bond.range() * STRAIN_FRACTION
                    ? BloodBondFx.STRAINED : BloodBondFx.TAUT);
            }
            if (tick % HEARTBEAT_TICKS == 0) {
                SpellKit.sound(level, caster, SoundEvents.WARDEN_HEARTBEAT, 0.35F, 1.1F);
                SpellKit.sound(level, target, SoundEvents.WARDEN_HEARTBEAT, 0.35F, 1.3F);
            }
            return true;
        });
    }

    private static boolean holds(final Bond bond) {
        return bond.level().getGameTime() < bond.expires()
            && present(bond.level(), bond.caster())
            && present(bond.level(), bond.target());
    }

    private static boolean present(final ServerLevel level, final LivingEntity entity) {
        return entity.isAlive() && !entity.isRemoved() && entity.level() == level;
    }

    private static void snap(final Bond bond) {
        ServerLevel level = bond.level();
        BloodBondFx.snapThread(level, bond.caster(), bond.target());
        BloodBondFx.splash(level, bond.caster(), 6);
        BloodBondFx.splash(level, bond.target(), 6);
        SpellKit.sound(level, bond.caster(), SoundEvents.LEAD_BREAK, 1.0F, 0.7F);
        SpellKit.sound(level, bond.target(), SoundEvents.TRIPWIRE_DETACH, 1.0F, 0.6F);
    }

    private static void onHealthLost(final ServerLevel level, final LivingEntity hurt, final DamageSource source, final float lost) {
        Bond bond = BONDS.get(hurt.getUUID());
        if (bond == null || bond.caster() != hurt || bond.level() != level || !BloodBonds.canCarry(source)
            || !present(level, bond.target()) || hurt.distanceTo(bond.target()) > bond.range()) {
            return;
        }
        BloodBonds.transfer(level, bond.caster(), bond.target(), FolioDamageTypes.TETHER, lost * bond.share());
        BloodBondFx.thread(level, hurt, bond.target(), BloodBondFx.PULSE);
        BloodBondFx.splash(level, bond.target(), 8);
        SpellKit.sound(level, hurt, SoundEvents.TRIPWIRE_CLICK_ON, 0.9F, 0.6F);
        SpellKit.sound(level, bond.target(), SoundEvents.TRIDENT_HIT, 0.5F, 1.6F);
    }

    static void registerHooks() {
        DamageEffectHooks.registerHealthLoss(TetherSpell::onHealthLost);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> BONDS.remove(handler.getPlayer().getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BONDS.clear());
    }
}
